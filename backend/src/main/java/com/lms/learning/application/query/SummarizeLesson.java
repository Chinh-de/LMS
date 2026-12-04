package com.lms.learning.application.query;

import java.util.UUID;

/** Tóm tắt một bài đọc đang mở với học viên. */
public interface SummarizeLesson {

    String summarize(UUID studentId, UUID courseId, UUID lessonId);
}
