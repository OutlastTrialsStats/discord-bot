package com.outlasttrialsstats.discordbot.config;

import com.outlasttrialsstats.discordbot.shared.SiteLinks;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import io.netty.channel.ChannelOption;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.http.codec.json.Jackson2JsonDecoder;
import org.springframework.http.codec.json.Jackson2JsonEncoder;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.netty.http.client.HttpClient;

@Configuration
public class WebClientConfig {

    private static final String API_KEY_HEADER = "X-API-Key";

    @Bean
    public WebClient statsWebClient(
            @Value("${totstats.api.base-url}") String baseUrl,
            @Value("${totstats.api.key}") String apiKey,
            @Value("${totstats.api.connect-timeout:3s}") Duration connectTimeout,
            @Value("${totstats.api.response-timeout:10s}") Duration responseTimeout) {
        if (apiKey.isBlank()) {
            throw new IllegalStateException("TOTSTATS_API_KEY is missing. Create a key in your account settings: "
                    + SiteLinks.API_KEY_URL);
        }
        return createStatsWebClient(baseUrl, apiKey.strip(), connectTimeout, responseTimeout);
    }

    @SuppressWarnings("removal")
    public static WebClient createStatsWebClient(String baseUrl, String apiKey, Duration connectTimeout,
                                                 Duration responseTimeout) {
        JsonMapper mapper = JsonMapper.builder()
                .addModule(new JavaTimeModule())
                .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                .enable(DeserializationFeature.READ_UNKNOWN_ENUM_VALUES_AS_NULL)
                .build();

        HttpClient httpClient = HttpClient.create()
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, Math.toIntExact(connectTimeout.toMillis()))
                .responseTimeout(responseTimeout);

        return WebClient.builder()
                .baseUrl(baseUrl)
                .defaultHeader(API_KEY_HEADER, apiKey)
                .clientConnector(new ReactorClientHttpConnector(httpClient))
                .codecs(configurer -> {
                    configurer.defaultCodecs().jackson2JsonDecoder(new Jackson2JsonDecoder(mapper));
                    configurer.defaultCodecs().jackson2JsonEncoder(new Jackson2JsonEncoder(mapper));
                })
                .build();
    }
}
