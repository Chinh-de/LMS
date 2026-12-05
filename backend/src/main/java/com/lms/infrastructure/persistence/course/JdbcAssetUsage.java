package com.lms.infrastructure.persistence.course;

import com.lms.application.port.course.AssetUsage;
import com.lms.application.api.course.CourseAssetUsageQuery.LessonUsage;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Repository
class JdbcAssetUsage implements AssetUsage {

    // Mã file nằm trong JSON của nội dung hoặc đính kèm; UUID không chứa ký tự đại diện của LIKE
    private static final String USES_ASSET = """
            not l.deleted and (l.content like ? or l.attachments like ?)""";

    private final JdbcTemplate jdbc;

    JdbcAssetUsage(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Set<LessonUsage> publishedLessonsUsing(UUID assetId) {
        var pattern = "%" + assetId + "%";
        return new HashSet<>(jdbc.query("""
                select c.id, l.lesson_id from courses c
                join lessons l on l.course_id = c.id
                where c.status = 'PUBLISHED' and\s""" + USES_ASSET,
                (row, index) -> new LessonUsage(row.getObject(1, UUID.class), row.getObject(2, UUID.class)),
                pattern, pattern));
    }

    @Override
    public boolean isStaffOfACourseUsing(UUID userId, UUID assetId) {
        var pattern = "%" + assetId + "%";
        return jdbc.queryForObject("""
                select exists (select 1 from course_members m
                join lessons l on l.course_id = m.course_id
                where m.user_id = ? and\s""" + USES_ASSET + ")", Boolean.class, userId, pattern, pattern);
    }

    @Override
    public boolean isInAnyLessonContent(UUID id) {
        return jdbc.queryForObject("select exists (select 1 from lessons l where not l.deleted and l.content like ?)",
                Boolean.class, "%" + id + "%");
    }
}
