package com.lms.shared.infrastructure.ai;

import com.lms.shared.kernel.TooManyRequestsException;

import java.time.Clock;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Chặn một người gọi AI quá nhiều, vì mỗi lần gọi đều tốn tiền. */
final class HourlyQuota {

    private record Usage(long hour, int count) {}

    private final int limit;
    private final Clock clock;
    // shortcut: đếm trong bộ nhớ của từng tiến trình api; chạy nhiều bản api thì chuyển sang Redis
    private final Map<UUID, Usage> usage = new ConcurrentHashMap<>();

    HourlyQuota(int limit, Clock clock) {
        this.limit = limit;
        this.clock = clock;
    }

    void take(UUID userId) {
        long hour = clock.instant().truncatedTo(ChronoUnit.HOURS).getEpochSecond();
        var current = usage.merge(userId, new Usage(hour, 1),
                (old, fresh) -> old.hour() == hour ? new Usage(hour, old.count() + 1) : fresh);
        if (current.count() > limit) {
            throw new TooManyRequestsException("ai_quota", "Bạn đã dùng hết lượt AI trong giờ này");
        }
    }
}
