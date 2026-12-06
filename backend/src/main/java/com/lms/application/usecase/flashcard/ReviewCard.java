package com.lms.application.usecase.flashcard;

import java.time.Instant;
import java.util.UUID;

/** Ghi kết quả ôn một thẻ đến hạn của người đang học hoặc thành viên khóa. */
public interface ReviewCard {

    record Result(int box, Instant dueAt) {}

    Result execute(UUID actorId, UUID cardId, boolean remembered);
}
