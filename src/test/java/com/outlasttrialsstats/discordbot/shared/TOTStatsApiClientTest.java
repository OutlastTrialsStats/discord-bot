package com.outlasttrialsstats.discordbot.shared;

import static org.assertj.core.api.Assertions.assertThat;

import com.outlasttrialsstats.backend.api.model.ActiveReagentSkillType;
import com.outlasttrialsstats.backend.api.model.InvasionRanking;
import com.outlasttrialsstats.backend.api.model.PlatformType;
import com.outlasttrialsstats.backend.api.model.StatisticType;
import com.outlasttrialsstats.discordbot.config.WebClientConfig;
import io.netty.handler.codec.http.HttpResponseStatus;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.netty.DisposableServer;
import reactor.netty.http.server.HttpServer;
import reactor.netty.http.server.HttpServerResponse;

/**
 * Runs the real WebClient (codecs, timeouts) against an in-process reactor-netty server.
 */
class TOTStatsApiClientTest {

    private static final String API_KEY = "test-key";
    private static final Duration RESPONSE_TIMEOUT = Duration.ofMillis(300);

    private final AtomicReference<Responder> responder = new AtomicReference<>();
    private final AtomicReference<String> lastRequest = new AtomicReference<>();
    private DisposableServer server;
    private TOTStatsApiClient client;

    @FunctionalInterface
    private interface Responder {
        Mono<Void> respond(HttpServerResponse response);
    }

    @BeforeEach
    void setUp() {
        server = HttpServer.create()
                .host("127.0.0.1")
                .port(0)
                .handle((request, response) -> {
                    lastRequest.set(request.method() + " " + request.uri() + " "
                            + request.requestHeaders().get("X-API-Key"));
                    return responder.get().respond(response);
                })
                .bindNow();
        var webClient = WebClientConfig.createStatsWebClient(
                "http://127.0.0.1:" + server.port(), API_KEY, Duration.ofSeconds(1), RESPONSE_TIMEOUT);
        client = new TOTStatsApiClient(webClient, Duration.ofMillis(10));
    }

    @AfterEach
    void tearDown() {
        server.disposeNow();
    }

    @Test
    void getProfile_200_returnsFound() {
        respondJson(HttpResponseStatus.OK, """
                {"discordUserId":"user-1","player":{"displayName":"Player","prestigeLevel":12,"platform":"STEAM"},
                 "stats":{"rig":"DOOR_BLOCKER","invasion":{"points":1234,"ranking":"GOLD_1","matchesPlayed":96}}}
                """);

        var result = client.getProfile("user-1");

        assertThat(result).isInstanceOf(ProfileLookup.Found.class);
        var profile = ((ProfileLookup.Found) result).profile();
        assertThat(profile.displayName()).isEqualTo("Player");
        assertThat(profile.prestigeLevel()).isEqualTo(12);
        assertThat(profile.platform()).isEqualTo(PlatformType.STEAM);
        assertThat(profile.rig()).isEqualTo(ActiveReagentSkillType.DOOR_BLOCKER);
        assertThat(profile.invasionRanking()).isEqualTo(InvasionRanking.GOLD_1);
        assertThat(profile.invasionMatchesPlayed()).isEqualTo(96);
        assertThat(profile.invasionPoints()).isEqualTo(1234);
        assertThat(lastRequest.get()).isEqualTo("GET /discord/users/user-1 " + API_KEY);
    }

    @Test
    void getProfile_unknownFieldAndEnumValue_returnsFoundWithNullEnum() {
        respondJson(HttpResponseStatus.OK, """
                {"player":{"displayName":"Player","prestigeLevel":3,"platform":"NINTENDO_SWITCH","brandNewField":{"x":1}}}
                """);

        var result = client.getProfile("user-1");

        assertThat(result).isInstanceOf(ProfileLookup.Found.class);
        var profile = ((ProfileLookup.Found) result).profile();
        assertThat(profile.prestigeLevel()).isEqualTo(3);
        assertThat(profile.platform()).isNull();
    }

    @Test
    void getProfile_404_returnsNotLinked() {
        respondJson(HttpResponseStatus.NOT_FOUND, """
                {"error":"PLAYER_NOT_FOUND","message":"Player not found"}
                """);

        assertThat(client.getProfile("user-1")).isInstanceOf(ProfileLookup.NotLinked.class);
    }

    @Test
    void getProfile_404ForTheEndpoint_returnsFailed() {
        respondJson(HttpResponseStatus.NOT_FOUND, """
                {"error":"NOT_FOUND","message":"Not found"}
                """);
        assertThat(client.getProfile("user-1")).isInstanceOf(ProfileLookup.Failed.class);

        respondJson(HttpResponseStatus.NOT_FOUND, "<html></html>");
        assertThat(client.getProfile("user-1")).isInstanceOf(ProfileLookup.Failed.class);
    }

    @Test
    void getProfile_invalidKey_returnsFailedWithTheReason() {
        respondJson(HttpResponseStatus.UNAUTHORIZED, """
                {"error":"INVALID_API_KEY","message":"Invalid API key"}
                """);

        assertThat(client.getProfile("user-1")).isInstanceOfSatisfying(ProfileLookup.Failed.class,
                failed -> assertThat(failed.reason()).startsWith("INVALID_API_KEY").doesNotContain(API_KEY));
    }

    @Test
    void getProfile_503_returnsFailed() {
        respondJson(HttpResponseStatus.SERVICE_UNAVAILABLE, "{}");

        assertThat(client.getProfile("user-1")).isInstanceOf(ProfileLookup.Failed.class);
    }

    @Test
    void getProfile_429_returnsFailed() {
        respondJson(HttpResponseStatus.TOO_MANY_REQUESTS, "{}");

        assertThat(client.getProfile("user-1")).isInstanceOf(ProfileLookup.Failed.class);
    }

    @Test
    void getProfile_otherClientError_returnsFailed() {
        respondJson(HttpResponseStatus.BAD_REQUEST, "{}");

        assertThat(client.getProfile("user-1")).isInstanceOf(ProfileLookup.Failed.class);
    }

    @Test
    void getProfile_malformedBody_returnsFailed() {
        respondJson(HttpResponseStatus.OK, "{not json");

        assertThat(client.getProfile("user-1")).isInstanceOf(ProfileLookup.Failed.class);
    }

    @Test
    void getProfile_timeout_returnsFailed() {
        responder.set(response -> Mono.delay(RESPONSE_TIMEOUT.multipliedBy(5))
                .then(response.status(HttpResponseStatus.OK)
                        .header("Content-Type", "application/json")
                        .sendString(Mono.just("{\"displayName\":\"late\"}"))
                        .then()));

        assertThat(client.getProfile("user-1")).isInstanceOf(ProfileLookup.Failed.class);
    }

    @Test
    void getProfile_connectionRefused_returnsFailed() {
        int port = server.port();
        server.disposeNow();
        var unreachable = new TOTStatsApiClient(WebClientConfig.createStatsWebClient(
                "http://127.0.0.1:" + port, API_KEY, Duration.ofSeconds(1), RESPONSE_TIMEOUT), Duration.ofMillis(10));

        assertThat(unreachable.getProfile("user-1")).isInstanceOf(ProfileLookup.Failed.class);

        // restart so tearDown has something to dispose
        server = HttpServer.create().host("127.0.0.1").port(0)
                .handle((_, response) -> response.send()).bindNow();
    }

    @Test
    void getProfiles_serverError_returnsEmpty() {
        respondJson(HttpResponseStatus.INTERNAL_SERVER_ERROR, "{}");

        assertThat(client.getProfiles(List.of("user-1"))).isEmpty();
    }

    @Test
    void getProfiles_clientError_returnsEmptyInsteadOfDecodingErrorBody() {
        respondJson(HttpResponseStatus.BAD_REQUEST, """
                {"users":[]}
                """);

        assertThat(client.getProfiles(List.of("user-1"))).isEmpty();
    }

    @Test
    void getProfiles_unknownField_isTolerated() {
        respondJson(HttpResponseStatus.OK, """
                {"users":[{"discordUserId":"user-1","player":{"prestigeLevel":5},"somethingNew":true}],"extra":1}
                """);

        var result = client.getProfiles(List.of("user-1"));

        assertThat(result).isPresent();
        assertThat(result.get()).containsOnlyKeys("user-1");
        assertThat(result.get().get("user-1").prestigeLevel()).isEqualTo(5);
    }

    @Test
    void getProfiles_duplicateAndMissingIds_areTolerated() {
        respondJson(HttpResponseStatus.OK, """
                {"users":[{"discordUserId":"user-1","player":{"level":1}},{"player":{"level":3}},
                 {"discordUserId":"user-1","player":{"level":2}},null]}
                """);

        assertThat(client.getProfiles(List.of("user-1"))).hasValueSatisfying(profiles -> {
            assertThat(profiles).containsOnlyKeys("user-1");
            assertThat(profiles.get("user-1").level()).isEqualTo(1);
        });
    }

    @Test
    void getProfiles_shortOutage_isRetried() {
        var requests = new AtomicInteger();
        responder.set(response -> requests.incrementAndGet() < 3
                ? response.status(HttpResponseStatus.BAD_GATEWAY).sendString(Mono.just("down")).then()
                : response.header("Content-Type", "application/json").sendString(Mono.just("{\"users\":[]}")).then());

        assertThat(client.getProfiles(List.of("user-1"))).hasValueSatisfying(users -> assertThat(users).isEmpty());
        assertThat(requests).hasValue(3);
    }

    @Test
    void getProfiles_limitUsedUp_isNotRetried() {
        var requests = new AtomicInteger();
        responder.set(response -> {
            requests.incrementAndGet();
            return response.status(HttpResponseStatus.TOO_MANY_REQUESTS).sendString(Mono.just("{}")).then();
        });

        assertThat(client.getProfiles(List.of("user-1"))).isEmpty();
        assertThat(requests).hasValue(1);
    }

    @Test
    void getProfiles_missingList_returnsEmpty() {
        respondJson(HttpResponseStatus.OK, "{}");

        assertThat(client.getProfiles(List.of("user-1"))).isEmpty();
    }

    @Test
    void getLeaderboard_readsEntries() {
        respondJson(HttpResponseStatus.OK, """
                {"entries":[{"rank":1,"displayName":"Player","value":37,"timeSeconds":5400}],
                 "page":2,"totalPages":10,"totalEntries":250}
                """);

        var result = client.getLeaderboard(StatisticType.ESCALATION_HIGHEST_TRIAL_REACHED_WITH_TIME, 2);

        assertThat(result).isPresent();
        assertThat(result.get().getEntries().getFirst().getValue()).isEqualByComparingTo("37");
        assertThat(result.get().getEntries().getFirst().getTimeSeconds()).isEqualTo(5400);
        assertThat(lastRequest.get()).isEqualTo(
                "GET /leaderboards/ESCALATION_HIGHEST_TRIAL_REACHED_WITH_TIME?page=2 " + API_KEY);
    }

    @Test
    void getCommunityEvents_readsTheList() {
        respondJson(HttpResponseStatus.OK, """
                {"events":[{"id":"escape","name":"Escape","type":"EVENT","active":true,
                 "milestones":[{"amount":1000,"reached":true}],"art":{}}]}
                """);

        assertThat(client.getCommunityEvents()).hasValueSatisfying(events ->
                assertThat(events.getFirst().getMilestones().getFirst().getAmount()).isEqualTo(1000));
    }

    private void respondJson(HttpResponseStatus status, String body) {
        responder.set(response -> response.status(status)
                .header("Content-Type", "application/json")
                .sendString(Mono.just(body))
                .then());
    }
}
