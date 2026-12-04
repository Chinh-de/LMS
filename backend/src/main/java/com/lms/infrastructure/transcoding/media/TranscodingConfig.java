package com.lms.infrastructure.transcoding.media;

import com.lms.application.port.media.VideoTranscoder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

@Configuration(proxyBeanMethods = false)
class TranscodingConfig {

    @Bean
    VideoTranscoder videoTranscoder(@Value("${lms.media.ffmpeg:ffmpeg}") String executable,
                                    @Value("${lms.media.transcode-timeout:90m}") Duration timeout) {
        return new FfmpegTranscoder(executable, timeout);
    }
}
