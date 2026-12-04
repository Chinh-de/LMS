package com.lms.engagement.application.usecase;

import java.util.UUID;

/** Nhờ AI nhận xét số liệu của lớp. */
public interface CommentOnReport {

    String comment(UUID actorId, UUID courseId);
}
