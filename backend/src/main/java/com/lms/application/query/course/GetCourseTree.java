package com.lms.application.query.course;

import com.lms.application.api.course.CourseRole;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Cây khóa đầy đủ cho người soạn. */
public interface GetCourseTree {

    record AttachmentView(UUID assetId, String name) {}

    record LessonView(UUID id, String title, String type, Map<String, String> data,
                      Instant availableFrom, List<AttachmentView> attachments) {}

    record SectionView(UUID id, String title, List<LessonView> lessons) {}

    record CourseTree(UUID id, String title, String status, UUID categoryId,
                      String enrollmentCode, List<SectionView> sections,
                      CourseRole myRole, Set<String> permissions,
                      String summary, String description, UUID coverAssetId, String subject) {}

    CourseTree execute(UUID actorId, UUID courseId);
}
