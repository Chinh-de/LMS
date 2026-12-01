package com.lms.shared.kernel;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AggregateRootTest {

    private record Renamed() implements DomainEvent {}

    private static final class Sample extends AggregateRoot {
        void rename() {
            registerEvent(new Renamed());
        }
    }

    @Test
    void pullEventsReturnsOnceThenEmpty() {
        var sample = new Sample();
        sample.rename();

        assertThat(sample.pullEvents()).containsExactly(new Renamed());
        assertThat(sample.pullEvents()).isEmpty();
    }
}
