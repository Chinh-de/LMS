package com.lms.application.usecase.course;

import com.lms.application.port.course.CourseRepository;
import com.lms.application.api.course.QuizCatalog;
import com.lms.domain.course.Attachment;
import com.lms.domain.course.Course;
import com.lms.domain.course.MemberRole;
import com.lms.domain.course.content.LessonContent;
import com.lms.application.api.media.MediaAssetQuery;
import com.lms.kernel.DomainException;

import java.util.List;
import java.util.UUID;

/**
 * Gắn file hay bài kiểm tra vào bài học cấp quyền cho người học, nên người gắn phải làm giảng viên
 * của khóa đang sở hữu nó. Nếu không, ai biết mã cũng lấy được nội dung của người khác.
 */
public class LessonAssets {

    private final CourseRepository courses;
    private final MediaAssetQuery assets;

    private final QuizCatalog quizzes;

    public LessonAssets(CourseRepository courses, MediaAssetQuery assets, QuizCatalog quizzes) {
        this.quizzes = quizzes;
        this.courses = courses;
        this.assets = assets;
    }

    void requireUsable(UUID actorId, Course course, LessonContent content) {
        var assetId = content.data().get("assetId");
        if (assetId != null) {
            require(actorId, course, UUID.fromString(assetId), content.type().equals("VIDEO"));
        }
        var quizId = content.data().get("quizId");
        if (quizId != null && quizzes.courseOfQuiz(UUID.fromString(quizId))
                .filter(owner -> mayUseFrom(actorId, course, owner))
                .isEmpty()) {
            throw new DomainException("quiz_not_usable", "Không dùng được bài kiểm tra này cho bài học");
        }
    }

    void requireUsable(UUID actorId, Course course, List<Attachment> attachments) {
        attachments.forEach(attachment -> require(actorId, course, attachment.assetId(), false));
    }

    private void require(UUID actorId, Course course, UUID assetId, boolean video) {
        var usable = assets.find(assetId)
                .filter(asset -> asset.usable() && asset.video() == video)
                .filter(asset -> mayUseFrom(actorId, course, asset.courseId()))
                .isPresent();
        if (!usable) {
            // Cùng một lỗi cho "không có" và "không có quyền", để không dò được mã file
            throw new DomainException("asset_not_usable", "Không dùng được file này cho bài học");
        }
    }

    private boolean mayUseFrom(UUID actorId, Course course, UUID ownerCourseId) {
        return ownerCourseId.equals(course.id())
                || courses.findById(ownerCourseId)
                .flatMap(owner -> owner.roleOf(actorId))
                .filter(role -> role == MemberRole.INSTRUCTOR)
                .isPresent();
    }
}
