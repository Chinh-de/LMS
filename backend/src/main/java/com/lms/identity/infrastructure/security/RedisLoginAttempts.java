package com.lms.identity.infrastructure.security;

import com.lms.identity.application.port.LoginAttempts;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;

@Component
class RedisLoginAttempts implements LoginAttempts {

    private static final Duration WINDOW = Duration.ofMinutes(15);
    private static final String PREFIX = "lms:login-attempts:";

    // Tăng và đặt hạn trong một script, để key không bao giờ bị bỏ lại mà không có hạn
    private static final RedisScript<Long> INCREMENT = new DefaultRedisScript<>("""
            local count = redis.call('incr', KEYS[1])
            if count == 1 then redis.call('expire', KEYS[1], ARGV[1]) end
            return count""", Long.class);

    private final StringRedisTemplate redis;

    RedisLoginAttempts(StringRedisTemplate redis) {
        this.redis = redis;
    }

    @Override
    public long register(String key) {
        return redis.execute(INCREMENT, List.of(PREFIX + key), String.valueOf(WINDOW.toSeconds()));
    }

    @Override
    public void reset(String key) {
        redis.delete(PREFIX + key);
    }
}
