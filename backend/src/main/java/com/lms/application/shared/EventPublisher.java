package com.lms.application.shared;

import com.lms.kernel.IntegrationEvent;

import java.util.Collection;

/** Phát integration event. Chỉ được gọi bên trong {@link UnitOfWork}. */
public interface EventPublisher {

    void publish(Collection<? extends IntegrationEvent> events);
}
