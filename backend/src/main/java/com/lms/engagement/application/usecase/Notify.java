package com.lms.engagement.application.usecase;

import java.util.Collection;
import java.util.UUID;

/** Gửi một thông báo đến nhiều người. */
public interface Notify {

    record Command(UUID eventId, Collection<UUID> recipients, UUID courseId, String title, String body) {}

    void execute(Command command);
}
