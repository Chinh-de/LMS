package com.lms.application.api.assessment;

import java.util.UUID;

/**
 * Đảo phụ thuộc: assessment không biết ai đã đăng ký khóa nào (learning phụ thuộc assessment,
 * không được ngược lại), nên khai báo câu hỏi và learning trả lời.
 */
public interface QuizAccessPolicy {

    /** Đúng nếu người này đang học {@code courseId} và có một bài đang mở dùng bài kiểm tra này. */
    boolean canTake(UUID studentId, UUID courseId, UUID quizId);
}
