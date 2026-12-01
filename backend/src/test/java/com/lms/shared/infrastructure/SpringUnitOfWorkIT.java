package com.lms.shared.infrastructure;

import com.lms.TestcontainersConfiguration;
import com.lms.shared.application.EventPublisher;
import com.lms.shared.application.UnitOfWork;
import com.lms.shared.kernel.IntegrationEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class SpringUnitOfWorkIT {

    private record SampleEvent(UUID eventId, Instant occurredAt) implements IntegrationEvent {}

    @Autowired UnitOfWork unitOfWork;
    @Autowired EventPublisher eventPublisher;
    @Autowired JdbcTemplate jdbc;

    @BeforeEach
    void createTable() {
        jdbc.execute("create table if not exists uow_probe (id int)");
        jdbc.execute("delete from uow_probe");
    }

    private int rows() {
        return jdbc.queryForObject("select count(*) from uow_probe", Integer.class);
    }

    @Test
    void rollsBackWhenWorkThrows() {
        assertThatThrownBy(() -> unitOfWork.execute(() -> {
            jdbc.update("insert into uow_probe values (1)");
            throw new IllegalStateException("boom");
        })).hasMessage("boom");

        assertThat(rows()).isZero();
    }

    @Test
    void commitsAndReturnsResult() {
        var result = unitOfWork.execute(() -> {
            jdbc.update("insert into uow_probe values (1)");
            return "done";
        });

        assertThat(result).isEqualTo("done");
        assertThat(rows()).isEqualTo(1);
    }

    @Test
    void publishOutsideTransactionFails() {
        var events = List.of(new SampleEvent(UUID.randomUUID(), Instant.now()));

        assertThatThrownBy(() -> eventPublisher.publish(events))
                .isInstanceOf(IllegalStateException.class);
    }
}
