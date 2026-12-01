package com.lms.learning.domain.enrollment;

import com.lms.shared.kernel.DomainException;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;

/** Hợp các đoạn video đã xem, tính bằng giây. Luôn được sắp xếp và không chồng nhau. */
public record WatchedSegments(List<Segment> segments) {

    public record Segment(int from, int to) {

        public Segment {
            if (from < 0 || to <= from) {
                throw new DomainException("invalid_segment", "Đoạn đã xem không hợp lệ");
            }
        }
    }

    public static final WatchedSegments NONE = new WatchedSegments(List.of());

    public WatchedSegments {
        segments = merge(segments);
    }

    public WatchedSegments plus(Collection<Segment> more) {
        var all = new ArrayList<>(segments);
        all.addAll(more);
        return new WatchedSegments(all);
    }

    public int seconds() {
        return segments.stream().mapToInt(s -> s.to() - s.from()).sum();
    }

    private static List<Segment> merge(List<Segment> input) {
        var merged = new ArrayList<Segment>();
        for (var next : input.stream().sorted(Comparator.comparingInt(Segment::from)).toList()) {
            if (!merged.isEmpty() && next.from() <= merged.getLast().to()) {
                var last = merged.removeLast();
                merged.add(new Segment(last.from(), Math.max(last.to(), next.to())));
            } else {
                merged.add(next);
            }
        }
        return List.copyOf(merged);
    }
}
