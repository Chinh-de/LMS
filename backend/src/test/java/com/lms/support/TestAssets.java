package com.lms.support;

import org.springframework.jdbc.core.JdbcTemplate;

import java.util.UUID;

/** Chèn sẵn một file đã sẵn sàng, cho test không quan tâm đến việc upload. */
public final class TestAssets {

    private TestAssets() {
    }

    public static String readyDocument(JdbcTemplate jdbc, String courseId) {
        var id = UUID.randomUUID();
        jdbc.update("""
                insert into media.assets (id, course_id, owner_id, file_name, kind, size_bytes, status, version)
                values (?, ?, ?, 'a.pdf', 'PDF', 10, 'READY', 0)""",
                id, UUID.fromString(courseId), UUID.randomUUID());
        return id.toString();
    }
}
