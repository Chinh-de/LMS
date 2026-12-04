package com.lms.learning.application.query;

import com.lms.shared.application.TextGenerator;
import com.lms.shared.kernel.DomainException;

import java.util.UUID;

/** Tóm tắt bài đọc đang mở với học viên; quyền xem đi qua đúng đường của trang học. */
public class LessonSummaryQuery implements SummarizeLesson {

    private static final String INSTRUCTIONS = "Tóm tắt bài học thành tối đa 5 gạch đầu dòng bằng tiếng "
            + "Việt, chỉ dùng thông tin có trong bài. Chỉ trả về các gạch đầu dòng.";
    private static final int MAX_SOURCE = 20_000;

    private final ViewLearning learning;
    private final TextGenerator ai;

    public LessonSummaryQuery(ViewLearning learning, TextGenerator ai) {
        this.learning = learning;
        this.ai = ai;
    }

    @Override
    public String summarize(UUID studentId, UUID courseId, UUID lessonId) {
        var lesson = learning.lesson(studentId, courseId, lessonId);
        var markdown = lesson.data().get("markdown");
        if (markdown == null || markdown.isBlank()) {
            throw new DomainException("nothing_to_summarize", "Chỉ tóm tắt được bài đọc");
        }
        if (markdown.length() > MAX_SOURCE) {
            throw new DomainException("lesson_too_long", "Bài quá dài để tóm tắt");
        }
        return ai.generate(new TextGenerator.Request(studentId, INSTRUCTIONS, markdown));
    }
}
