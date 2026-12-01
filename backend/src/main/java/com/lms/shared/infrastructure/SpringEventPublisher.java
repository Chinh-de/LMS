package com.lms.shared.infrastructure;

import com.lms.shared.application.EventPublisher;
import com.lms.shared.kernel.IntegrationEvent;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.Collection;

@Component
class SpringEventPublisher implements EventPublisher {

    private final ApplicationEventPublisher delegate;

    SpringEventPublisher(ApplicationEventPublisher delegate) {
        this.delegate = delegate;
    }

    @Override
    public void publish(Collection<? extends IntegrationEvent> events) {
        // Ngoài transaction thì listener giao dịch không chạy và event bị mất âm thầm
        if (!TransactionSynchronizationManager.isActualTransactionActive()) {
            throw new IllegalStateException("Events must be published inside a unit of work");
        }
        events.forEach(delegate::publishEvent);
    }
}
