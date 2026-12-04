package com.lms.infrastructure.playback.media;

import com.lms.application.port.media.PlaybackTokens;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
class PlaybackConfig {

    @Bean
    PlaybackTokens playbackTokens(@Value("${lms.media.playback-secret:}") String secret) {
        return new HmacPlaybackTokens(secret);
    }
}
