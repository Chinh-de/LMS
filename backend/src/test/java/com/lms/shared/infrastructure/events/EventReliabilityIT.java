package com.lms.shared.infrastructure.events;

import com.lms.TestcontainersConfiguration;
import com.lms.shared.application.EventPublisher;
import com.lms.shared.application.IdempotentConsumer;
import com.lms.shared.application.UnitOfWork;
import com.lms.shared.kernel.IntegrationEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.modulith.events.IncompleteEventPublications;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;

@SpringBootTest
@Import({TestcontainersConfiguration.class, EventReliabilityIT.ProbeConfig.class})
class EventReliabilityIT {

    record ProbeHappened(UUID eventId, Instant occurredAt) implements IntegrationEvent {}

    static class ProbeListener {
        private final AtomicBoolean failing = new AtomicBoolean();
        private final AtomicInteger attempts = new AtomicInteger();
        private final IdempotentConsumer consumer;
        private final JdbcTemplate jdbc;

        ProbeListener(IdempotentConsumer consumer, JdbcTemplate jdbc) {
            this.consumer = consumer;
            this.jdbc = jdbc;
        }

        // Test đọc qua phương thức: bean là proxy nên đọc thẳng field sẽ ra null
        AtomicBoolean failing() {
            return failing;
        }

        AtomicInteger attempts() {
            return attempts;
        }

        @ApplicationModuleListener
        void on(ProbeHappened event) {
            attempts.incrementAndGet();
            consumer.runOnce(event.eventId(), "probe", () -> {
                jdbc.update("insert into event_probe values (?)", event.eventId());
                if (failing.get()) {
                    throw new IllegalStateException("listener failure");
                }
            });
        }
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class ProbeConfig {
        @Bean
        ProbeListener probeListener(IdempotentConsumer consumer, JdbcTemplate jdbc) {
            return new ProbeListener(consumer, jdbc);
        }
    }

    @Autowired UnitOfWork unitOfWork;
    @Autowired EventPublisher publisher;
    @Autowired IdempotentConsumer consumer;
    @Autowired IncompleteEventPublications incompletePublications;
    @Autowired ProbeListener listener;
    @Autowired org.springframework.modulith.events.CompletedEventPublications completedPublications;
    @Autowired JdbcTemplate jdbc;

    @BeforeEach
    void reset() {
        jdbc.execute("create table if not exists event_probe (id uuid)");
        jdbc.execute("create table if not exists producer_probe (id uuid)");
        jdbc.execute("delete from event_probe");
        jdbc.execute("delete from producer_probe");
        jdbc.execute("delete from event_publication");
        listener.failing().set(false);
        listener.attempts().set(0);
    }

    private int count(String sql) {
        return jdbc.queryForObject(sql, Integer.class);
    }

    private int incomplete() {
        return count("select count(*) from event_publication where completion_date is null");
    }

    @Test
    void sameEventRunsActionOnce() {
        var eventId = UUID.randomUUID();
        var runs = new AtomicInteger();

        for (int i = 0; i < 2; i++) {
            unitOfWork.execute(() -> {
                consumer.runOnce(eventId, "a", runs::incrementAndGet);
                return null;
            });
        }

        assertThat(runs).hasValue(1);
    }

    @Test
    void failedActionLeavesNoMarker() {
        var eventId = UUID.randomUUID();
        var runs = new AtomicInteger();

        assertThatThrownBy(() -> unitOfWork.execute(() -> {
            consumer.runOnce(eventId, "a", () -> { throw new IllegalStateException("boom"); });
            return null;
        })).hasMessage("boom");
        unitOfWork.execute(() -> {
            consumer.runOnce(eventId, "a", runs::incrementAndGet);
            return null;
        });

        assertThat(runs).hasValue(1);
    }

    @Test
    void runOnceOutsideTransactionFails() {
        assertThatThrownBy(() -> consumer.runOnce(UUID.randomUUID(), "a", () -> {}))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void failingListenerKeepsProducerDataAndPublication() {
        listener.failing().set(true);

        publishWithProducerData();

        await().untilAsserted(() -> assertThat(listener.attempts()).hasValue(1));
        assertThat(count("select count(*) from producer_probe")).isEqualTo(1);
        await().during(Duration.ofMillis(500)).atMost(Duration.ofSeconds(3))
                .untilAsserted(() -> assertThat(incomplete()).isEqualTo(1));
        assertThat(count("select count(*) from event_probe")).isZero();
    }

    @Test
    void resubmittedPublicationCompletesWithSingleEffect() {
        listener.failing().set(true);
        publishWithProducerData();
        await().untilAsserted(() -> assertThat(count(
                "select count(*) from event_publication where status = 'FAILED'")).isEqualTo(1));

        listener.failing().set(false);
        new IncompletePublicationResubmitter(incompletePublications).resubmitOlderThan(Duration.ZERO);

        await().untilAsserted(() -> assertThat(incomplete()).isZero());
        assertThat(listener.attempts()).hasValue(2);
        assertThat(count("select count(*) from event_probe")).isEqualTo(1);
    }

    @Test
    void publicationThatKeepsFailingStopsBeingResubmitted() {
        listener.failing().set(true);
        publishWithProducerData();
        await().untilAsserted(() -> assertThat(count(
                "select count(*) from event_publication where status = 'FAILED'")).isEqualTo(1));
        jdbc.update("update event_publication set completion_attempts = 10");

        new IncompletePublicationResubmitter(incompletePublications).resubmitOlderThan(Duration.ZERO);

        await().during(Duration.ofSeconds(1)).atMost(Duration.ofSeconds(3))
                .untilAsserted(() -> assertThat(listener.attempts()).hasValue(1));
        assertThat(incomplete()).isEqualTo(1);
    }

    @Test
    void purgeRemovesOnlyOldCompletedPublications() {
        publishWithProducerData();
        publishWithProducerData();
        await().untilAsserted(() -> assertThat(incomplete()).isZero());
        jdbc.update("""
                update event_publication set completion_date = now() - interval '8 days'
                where id = (select id from event_publication limit 1)""");

        new EventResubmissionSchedule(incompletePublications, completedPublications).purgeCompleted();

        assertThat(count("select count(*) from event_publication")).isEqualTo(1);
    }

    private void publishWithProducerData() {
        unitOfWork.execute(() -> {
            jdbc.update("insert into producer_probe values (?)", UUID.randomUUID());
            publisher.publish(List.of(new ProbeHappened(UUID.randomUUID(), Instant.now())));
            return null;
        });
    }
}
