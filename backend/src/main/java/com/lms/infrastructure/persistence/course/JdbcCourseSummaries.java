package com.lms.infrastructure.persistence.course;

import com.lms.application.api.course.CourseSummaryQuery;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** Tên và trạng thái khóa theo lô, một câu truy vấn, không nạp cả aggregate. */
@Repository
class JdbcCourseSummaries implements CourseSummaryQuery {

    private final JdbcTemplate jdbc;

    JdbcCourseSummaries(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<CourseSummary> summaries(Collection<UUID> courseIds) {
        var ids = courseIds.stream().distinct().toList();
        if (ids.isEmpty()) {
            return List.of();
        }
        var found = new HashMap<UUID, CourseSummary>();
        jdbc.query("select id, title, status = 'PUBLISHED' as published from courses where id = any (?)",
                row -> {
                    var id = row.getObject("id", UUID.class);
                    found.put(id, new CourseSummary(id, row.getString("title"), row.getBoolean("published")));
                }, (Object) ids.toArray(UUID[]::new));
        // Giữ thứ tự người gọi đưa vào
        return ids.stream().map(found::get).filter(Objects::nonNull).toList();
    }
}
