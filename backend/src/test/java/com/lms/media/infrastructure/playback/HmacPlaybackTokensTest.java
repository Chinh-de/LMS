package com.lms.media.infrastructure.playback;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class HmacPlaybackTokensTest {

    private final HmacPlaybackTokens tokens = new HmacPlaybackTokens("0123456789-0123456789-0123456789-ab");
    private final UUID asset = UUID.randomUUID();
    private final Instant expiry = Instant.parse("2027-01-01T00:00:00Z");

    @Test
    void roundTrips() {
        assertThat(tokens.verify(tokens.issue(asset, expiry))).hasValueSatisfying(grant -> {
            assertThat(grant.assetId()).isEqualTo(asset);
            assertThat(grant.expiresAt()).isEqualTo(expiry);
        });
    }

    @Test
    void anyChangeInvalidatesTheToken() {
        var token = tokens.issue(asset, expiry);
        var parts = token.split("\\.");

        assertThat(tokens.verify(UUID.randomUUID() + "." + parts[1] + "." + parts[2])).isEmpty();
        assertThat(tokens.verify(parts[0] + "." + (expiry.getEpochSecond() + 999) + "." + parts[2])).isEmpty();
        assertThat(tokens.verify(token + "x")).isEmpty();
        assertThat(tokens.verify("a.b.c")).isEmpty();
        assertThat(tokens.verify("")).isEmpty();
        assertThat(new HmacPlaybackTokens("another-secret-0123456789-0123456789").verify(token)).isEmpty();
    }
}
