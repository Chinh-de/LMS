package com.lms.course.application.usecase;

import com.lms.course.application.port.CourseRepository;
import com.lms.course.domain.Attachment;
import com.lms.course.domain.Course;
import com.lms.course.domain.content.LessonTypes;
import com.lms.shared.application.UnitOfWork;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/** Soạn nội dung khóa. Mỗi phương thức là một use case, chung khung: tải, kiểm tra quyền, sửa, lưu. */
public class CourseContentUseCases {

    private final CourseRepository courses;
    private final UnitOfWork unitOfWork;
    private final LessonTypes lessonTypes;
    private final OutlineChanges changes;
    private final LessonAssets assets;

    public CourseContentUseCases(CourseRepository courses, UnitOfWork unitOfWork, LessonTypes lessonTypes,
                                 OutlineChanges changes, LessonAssets assets) {
        this.assets = assets;
        this.changes = changes;
        this.courses = courses;
        this.unitOfWork = unitOfWork;
        this.lessonTypes = lessonTypes;
    }

    public UUID addSection(UUID actorId, UUID courseId, String title) {
        var sectionId = UUID.randomUUID();
        change(actorId, courseId, course -> course.addSection(sectionId, title.strip()));
        return sectionId;
    }

    public void renameSection(UUID actorId, UUID courseId, UUID sectionId, String title) {
        change(actorId, courseId, course -> course.renameSection(sectionId, title.strip()));
    }

    public void removeSection(UUID actorId, UUID courseId, UUID sectionId) {
        change(actorId, courseId, course -> course.removeSection(sectionId));
    }

    public UUID addLesson(UUID actorId, UUID courseId, UUID sectionId, String title, String type,
                          Map<String, String> data) {
        var lessonId = UUID.randomUUID();
        change(actorId, courseId, course -> {
            var content = lessonTypes.create(type, data);
            assets.requireUsable(actorId, course, content);
            course.addLesson(lessonId, sectionId, title.strip(), content);
            if (course.isPublished()) {
                changes.lessonAdded(courseId, lessonId, title.strip());
            }
        });
        return lessonId;
    }

    public void updateLesson(UUID actorId, UUID courseId, UUID lessonId, String title,
                             Map<String, String> data) {
        change(actorId, courseId, course -> {
            var content = lessonTypes.create(course.lessonType(lessonId), data);
            assets.requireUsable(actorId, course, content);
            course.updateLesson(lessonId, title.strip(), content);
        });
    }

    public void removeLesson(UUID actorId, UUID courseId, UUID lessonId) {
        change(actorId, courseId, course -> course.removeLesson(lessonId));
    }

    public void reorderSections(UUID actorId, UUID courseId, List<UUID> orderedIds) {
        change(actorId, courseId, course -> course.reorderSections(orderedIds));
    }

    public void reorderLessons(UUID actorId, UUID courseId, UUID sectionId, List<UUID> orderedIds) {
        change(actorId, courseId, course -> course.reorderLessons(sectionId, orderedIds));
    }

    public void configureLesson(UUID actorId, UUID courseId, UUID lessonId, Instant availableFrom,
                                List<Attachment> attachments) {
        change(actorId, courseId, course -> {
            assets.requireUsable(actorId, course, attachments);
            course.configureLesson(lessonId, availableFrom, attachments);
        });
    }

    private void change(UUID actorId, UUID courseId, Consumer<Course> modification) {
        unitOfWork.execute(() -> {
            var course = Courses.loadForInstructor(courses, courseId, actorId);
            modification.accept(course);
            courses.save(course);
            // Khóa nháp chưa ai học nên không cần báo
            if (course.isPublished()) {
                changes.announce(courseId);
            }
            return null;
        });
    }
}
