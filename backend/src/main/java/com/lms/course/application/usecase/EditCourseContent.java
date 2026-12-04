package com.lms.course.application.usecase;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Soạn nội dung khóa. */
public interface EditCourseContent {

    record AttachmentInput(UUID assetId, String name) {}

    UUID addSection(UUID actorId, UUID courseId, String title);

    void renameSection(UUID actorId, UUID courseId, UUID sectionId, String title);

    void removeSection(UUID actorId, UUID courseId, UUID sectionId);

    UUID addLesson(UUID actorId, UUID courseId, UUID sectionId, String title, String type,
                   Map<String, String> data);

    void updateLesson(UUID actorId, UUID courseId, UUID lessonId, String title, Map<String, String> data);

    void removeLesson(UUID actorId, UUID courseId, UUID lessonId);

    void reorderSections(UUID actorId, UUID courseId, List<UUID> orderedIds);

    void reorderLessons(UUID actorId, UUID courseId, UUID sectionId, List<UUID> orderedIds);

    void configureLesson(UUID actorId, UUID courseId, UUID lessonId, Instant availableFrom,
                         List<AttachmentInput> attachments);
}
