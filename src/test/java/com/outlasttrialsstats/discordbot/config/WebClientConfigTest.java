package com.outlasttrialsstats.discordbot.config;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import org.junit.jupiter.api.Test;

class WebClientConfigTest {

    @Test
    void aMissingKeyStopsTheStartAndNamesWhereToGetOne() {
        assertThatThrownBy(() -> new WebClientConfig().statsWebClient("http://localhost", " ", Duration.ofSeconds(1),
                Duration.ofSeconds(1)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("TOTSTATS_API_KEY")
                .hasMessageContaining("https://outlasttrialsstats.com/settings?tab=api");
    }
}
