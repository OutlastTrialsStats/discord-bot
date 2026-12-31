package com.outlasttrialsstats.discordbot.shared;

import com.outlasttrialsstats.backend.api.model.ApiError;
import com.outlasttrialsstats.backend.api.model.CommunityEvent;
import com.outlasttrialsstats.backend.api.model.CommunityEventList;
import com.outlasttrialsstats.backend.api.model.DiscordUser;
import com.outlasttrialsstats.backend.api.model.DiscordUserBatch;
import com.outlasttrialsstats.backend.api.model.DiscordUserList;
import com.outlasttrialsstats.backend.api.model.Leaderboard;
import com.outlasttrialsstats.backend.api.model.StatisticType;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Mono;
import reactor.util.retry.Retry;

@Service
@Slf4j
public class TOTStatsApiClient {

    public static final int MAX_BATCH_SIZE = 50;

    private static final String PLAYER_NOT_FOUND = "PLAYER_NOT_FOUND";

    private static final int RETRIES = 3;

    private final WebClient statsWebClient;
    private final Duration retryDelay;

    public TOTStatsApiClient(WebClient statsWebClient,
                             @Value("${totstats.api.retry-delay:10s}") Duration retryDelay) {
        this.statsWebClient = statsWebClient;
        this.retryDelay = retryDelay;
    }

    public Optional<Leaderboard> getLeaderboard(StatisticType category, int page) {
        return blockOrEmpty(statsWebClient
                .get()
                .uri("/leaderboards/{category}?page={page}", category.getValue(), page)
                .retrieve()
                .bodyToMono(Leaderboard.class), "leaderboard for category " + category);
    }

    public ProfileLookup getProfile(String discordUserId) {
        try {
            return statsWebClient
                    .get()
                    .uri("/discord/users/{discordUserId}", discordUserId)
                    .retrieve()
                    .bodyToMono(DiscordUser.class)
                    .<ProfileLookup>map(user -> new ProfileLookup.Found(LinkedProfile.of(user)))
                    .onErrorResume(WebClientResponseException.NotFound.class, e -> isPlayerNotFound(e)
                            ? Mono.just(new ProfileLookup.NotLinked()) : Mono.error(e))
                    .blockOptional()
                    .orElseGet(() -> {
                        log.warn("Empty profile response for Discord user {}", discordUserId);
                        return new ProfileLookup.Failed("empty response body");
                    });
        } catch (Exception e) {
            log.warn("Failed to fetch profile for Discord user {}: {}", discordUserId, describe(e));
            return new ProfileLookup.Failed(describe(e));
        }
    }

    public Optional<Map<String, LinkedProfile>> getProfiles(List<String> discordUserIds) {
        return blockOrEmpty(statsWebClient
                .post()
                .uri("/discord/users/batch")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(new DiscordUserBatch().discordUserIds(discordUserIds))
                .retrieve()
                .bodyToMono(DiscordUserList.class)
                .mapNotNull(DiscordUserList::getUsers)
                .map(TOTStatsApiClient::profilesByDiscordUserId)
                .retryWhen(Retry.backoff(RETRIES, retryDelay)
                        .filter(TOTStatsApiClient::isTemporary)
                        .onRetryExhaustedThrow((_, signal) -> signal.failure())), "profiles");
    }

    public Optional<List<CommunityEvent>> getCommunityEvents() {
        return blockOrEmpty(statsWebClient
                .get()
                .uri("/community-events")
                .retrieve()
                .bodyToMono(CommunityEventList.class)
                .mapNotNull(CommunityEventList::getEvents), "community events");
    }

    private <T> Optional<T> blockOrEmpty(Mono<T> request, String what) {
        try {
            return request.blockOptional();
        } catch (Exception e) {
            log.warn("Failed to fetch {}: {}", what, describe(e));
            return Optional.empty();
        }
    }

    private static Map<String, LinkedProfile> profilesByDiscordUserId(List<DiscordUser> users) {
        return users.stream()
                .filter(user -> user != null && user.getDiscordUserId() != null)
                .collect(Collectors.toMap(DiscordUser::getDiscordUserId, LinkedProfile::of, (first, _) -> first));
    }

    private static boolean isTemporary(Throwable error) {
        return error instanceof WebClientRequestException
                || error instanceof WebClientResponseException response && response.getStatusCode().is5xxServerError();
    }

    private static boolean isPlayerNotFound(WebClientResponseException e) {
        return PLAYER_NOT_FOUND.equals(errorCode(e));
    }

    private static String describe(Exception e) {
        String code = e instanceof WebClientResponseException response ? errorCode(response) : null;
        return code == null ? String.valueOf(e.getMessage()) : code + ", " + e.getMessage();
    }

    private static String errorCode(WebClientResponseException e) {
        try {
            ApiError error = e.getResponseBodyAs(ApiError.class);
            return error == null ? null : error.getError();
        } catch (RuntimeException _) {
            return null;
        }
    }
}
