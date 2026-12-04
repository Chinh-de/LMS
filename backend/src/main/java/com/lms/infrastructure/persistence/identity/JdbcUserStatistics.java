package com.lms.infrastructure.persistence.identity;

import com.lms.application.api.identity.UserStatistics;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.LinkedHashMap;

@Repository
class JdbcUserStatistics implements UserStatistics {

    private final JdbcTemplate jdbc;

    JdbcUserStatistics(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Counts count() {
        var byRole = new LinkedHashMap<String, Long>();
        jdbc.query("select role, count(*) as total from identity.users group by role order by role",
                row -> {
                    byRole.put(row.getString("role"), row.getLong("total"));
                });
        long locked = jdbc.queryForObject("select count(*) from identity.users where status = 'LOCKED'", Long.class);
        return new Counts(byRole, locked);
    }
}
