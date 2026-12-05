package com.lms.application.usecase.course;

import com.lms.application.port.course.CourseRepository;
import com.lms.application.api.course.QuizCatalog;
import com.lms.domain.course.Attachment;
import com.lms.domain.course.Course;
import com.lms.domain.course.MemberRole;
import com.lms.application.api.media.MediaReadiness;
import com.lms.domain.course.content.AssetReference;
import com.lms.domain.course.content.LessonContent;
import com.lms.domain.course.content.LessonTypes;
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
    private final LessonTypes lessonTypes;
    private final MediaReadiness readiness;

    public LessonAssets(CourseRepository courses, MediaAssetQuery assets, QuizCatalog quizzes,
                        LessonTypes lessonTypes, MediaReadiness readiness) {
        this.readiness = readiness;
        this.quizzes = quizzes;
        this.lessonTypes = lessonTypes;
        this.courses = courses;
        this.assets = assets;
    }

    void requireUsable(UUID actorId, Course course, LessonContent content) {
        lessonTypes.assetOf(content).ifPresent(asset -> {
            require(actorId, course, asset.assetId(), asset.video());
            requireReadyIfPublished(course, asset);
        });
        lessonTypes.quizOf(content).ifPresent(quizId -> requireUsableQuiz(actorId, course, quizId));
    }

    /**
     * Khóa đã công khai thì học viên thấy bài ngay, nên video phải chuyển mã xong. Khóa nháp vẫn nhận video
     * đang chuyển mã; chuỗi điều kiện lúc công khai sẽ kiểm tra lại.
     */
    private void requireReadyIfPublished(Course course, AssetReference asset) {
        if (course.isPublished() && asset.video() && !readiness.isReady(asset.assetId())) {
            throw new DomainException("video_not_ready", "Video đang chuyển mã hoặc chuyển mã lỗi, hãy đợi rồi lưu lại");
        }
    }

    private void requireUsableQuiz(UUID actorId, Course course, UUID quizId) {
        boolean usable = quizzes.courseOfQuiz(quizId)
                .filter(owner -> mayUseFrom(actorId, course, owner))
                .isPresent();
        if (!usable) {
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
