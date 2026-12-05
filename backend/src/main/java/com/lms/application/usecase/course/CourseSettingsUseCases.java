package com.lms.application.usecase.course;

import com.lms.application.port.course.CategoryStore;
import com.lms.application.port.course.CourseRepository;
import com.lms.domain.course.Course;
import com.lms.application.shared.UnitOfWork;
import com.lms.kernel.NotFoundException;
import com.lms.kernel.DomainException;
import com.lms.application.api.media.MediaAssetQuery;

import java.security.SecureRandom;
import java.util.UUID;
import java.util.function.Consumer;

/** Danh mục, mã lớp và nhân bản khóa. */
public class CourseSettingsUseCases implements ConfigureCourse {

    // Bỏ các ký tự dễ nhầm khi đọc cho lớp: 0, O, 1, I, L
    private static final String CODE_ALPHABET = "ABCDEFGHJKMNPQRSTUVWXYZ23456789";
    private static final int CODE_LENGTH = 8;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final CourseRepository courses;
    private final CategoryStore categories;
    private final UnitOfWork unitOfWork;
    private final MediaAssetQuery assets;

    public CourseSettingsUseCases(CourseRepository courses, CategoryStore categories, UnitOfWork unitOfWork,
                                  MediaAssetQuery assets) {
        this.assets = assets;
        this.courses = courses;
        this.categories = categories;
        this.unitOfWork = unitOfWork;
    }

    @Override
    public void rename(UUID actorId, UUID courseId, String title) {
        // Trang học và danh mục đọc tên khóa lúc hiển thị, nên không cần phát event
        change(actorId, courseId, course -> course.rename(title));
    }

    @Override
    public void categorize(UUID actorId, UUID courseId, UUID categoryId, String subject) {
        change(actorId, courseId, course -> {
            if (categoryId != null && !categories.exists(categoryId)) {
                throw new NotFoundException("category_not_found", "Không tìm thấy danh mục");
            }
            course.categorize(categoryId);
            if (subject != null) {
                course.assignSubject(subject);
            }
        });
    }

    @Override
    public void describe(UUID actorId, UUID courseId, String summary, String description) {
        change(actorId, courseId, course -> course.describe(summary.strip(), description.strip()));
    }

    @Override
    public void useCover(UUID actorId, UUID courseId, UUID assetId) {
        change(actorId, courseId, course -> {
            // Ảnh bìa công khai nên chỉ nhận ảnh của chính khóa này
            boolean acceptable = assetId == null || assets.find(assetId)
                    .filter(a -> a.image() && a.usable() && a.courseId().equals(courseId))
                    .isPresent();
            if (!acceptable) {
                throw new DomainException("cover_not_usable", "Ảnh bìa phải là ảnh đã tải lên cho khóa này");
            }
            course.useCover(assetId);
        });
    }

    @Override
    public String generateEnrollmentCode(UUID actorId, UUID courseId) {
        var code = newCode();
        change(actorId, courseId, course -> course.requireEnrollmentCode(code));
        return code;
    }

    @Override
    public void removeEnrollmentCode(UUID actorId, UUID courseId) {
        change(actorId, courseId, Course::openEnrollment);
    }

    @Override
    public UUID copy(UUID actorId, UUID courseId) {
        return unitOfWork.execute(() -> {
            var copy = Courses.loadForInstructor(courses, courseId, actorId)
                    .copy(UUID.randomUUID(), actorId);
            courses.save(copy);
            return copy.id();
        });
    }

    private void change(UUID actorId, UUID courseId, Consumer<Course> modification) {
        unitOfWork.execute(() -> {
            var course = Courses.loadForInstructor(courses, courseId, actorId);
            modification.accept(course);
            courses.save(course);
            return null;
        });
    }

    private static String newCode() {
        var code = new StringBuilder(CODE_LENGTH);
        for (int i = 0; i < CODE_LENGTH; i++) {
            code.append(CODE_ALPHABET.charAt(RANDOM.nextInt(CODE_ALPHABET.length())));
        }
        return code.toString();
    }
}
