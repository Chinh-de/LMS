package com.lms.course.infrastructure.persistence;

import com.lms.course.application.port.AssetUsage;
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
    public Set<UUID> publishedCoursesUsing(UUID assetId) {
        var pattern = "%" + assetId + "%";
        return new HashSet<>(jdbc.queryForList("""
                select distinct c.id from course.courses c
                join course.lessons l on l.course_id = c.id
                where c.status = 'PUBLISHED' and\s""" + USES_ASSET, UUID.class, pattern, pattern));
    }

    @Override
    public boolean isStaffOfACourseUsing(UUID userId, UUID assetId) {
        var pattern = "%" + assetId + "%";
        return jdbc.queryForObject("""
                select exists (select 1 from course.course_members m
                join course.lessons l on l.course_id = m.course_id
                where m.user_id = ? and\s""" + USES_ASSET + ")", Boolean.class, userId, pattern, pattern);
    }
}
