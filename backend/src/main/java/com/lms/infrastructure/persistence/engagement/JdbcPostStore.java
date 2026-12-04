package com.lms.infrastructure.persistence.engagement;

import java.util.ArrayList;
import com.lms.application.port.engagement.PostStore;
import com.lms.domain.engagement.Post;
import com.lms.kernel.PageQuery;
import com.lms.kernel.PageResult;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Repository
class JdbcPostStore implements PostStore {

    private static final RowMapper<Post> ROW = (row, index) -> new Post(
            row.getObject("id", UUID.class), row.getObject("course_id", UUID.class),
            row.getObject("lesson_id", UUID.class), row.getObject("parent_id", UUID.class),
            row.getObject("author_id", UUID.class), row.getString("body"),
            row.getTimestamp("created_at").toInstant(), row.getBoolean("deleted"));

    private final JdbcTemplate jdbc;

    JdbcPostStore(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void add(Post p) {
        jdbc.update("""
                insert into posts
                (id, course_id, lesson_id, parent_id, author_id, body, created_at, deleted)
                values (?, ?, ?, ?, ?, ?, ?, ?)""",
                p.id(), p.courseId(), p.lessonId(), p.parentId(), p.authorId(), p.body(),
                Timestamp.from(p.createdAt()), p.deleted());
    }

    @Override
    public Optional<Post> findById(UUID id) {
        return jdbc.query("select * from posts where id = ?", ROW, id).stream().findFirst();
    }

    @Override
    public void markDeleted(UUID id) {
        jdbc.update("update posts set deleted = true where id = ?", id);
    }

    @Override
    public PageResult<Post> questions(UUID courseId, UUID lessonId, PageQuery page) {
        var where = " from posts where course_id = ? and lesson_id = ? and parent_id is null";
        long total = jdbc.queryForObject("select count(*)" + where, Long.class, courseId, lessonId);
        var items = jdbc.query("select *" + where + " order by created_at desc, id limit ? offset ?",
                ROW, courseId, lessonId, page.size(), (long) page.page() * page.size());
        return new PageResult<>(items, page.page(), page.size(), total);
    }

    @Override
    public PageResult<Post> questionsForStaff(UUID staffId, UUID courseId, UUID lessonId, boolean unanswered,
                                              PageQuery page) {
        var where = new StringBuilder(" from posts p"
                + " join course_members m on m.course_id = p.course_id and m.user_id = ?"
                + " where p.parent_id is null and not p.deleted");
        var args = new ArrayList<Object>(List.of(staffId));
        if (courseId != null) {
            where.append(" and p.course_id = ?");
            args.add(courseId);
        }
        if (lessonId != null) {
            where.append(" and p.lesson_id = ?");
            args.add(lessonId);
        }
        if (unanswered) {
            where.append(" and not exists (select 1 from posts r where r.parent_id = p.id"
                    + " and not r.deleted and r.author_id <> p.author_id)");
        }
        long total = jdbc.queryForObject("select count(*)" + where, Long.class, args.toArray());
        args.add(page.size());
        args.add((long) page.page() * page.size());
        var items = jdbc.query("select p.*" + where + " order by p.created_at desc, p.id limit ? offset ?",
                ROW, args.toArray());
        return new PageResult<>(items, page.page(), page.size(), total);
    }

    @Override
    public Set<UUID> writtenByStaff(Collection<UUID> postIds) {
        if (postIds.isEmpty()) {
            return Set.of();
        }
        var marks = String.join(",", Collections.nCopies(postIds.size(), "?"));
        return Set.copyOf(jdbc.queryForList("select p.id from posts p"
                + " join course_members m on m.course_id = p.course_id and m.user_id = p.author_id"
                + " where p.id in (" + marks + ")", UUID.class, postIds.toArray()));
    }

    @Override
    public List<Post> replies(Collection<UUID> questionIds) {
        if (questionIds.isEmpty()) {
            return List.of();
        }
        var marks = String.join(",", Collections.nCopies(questionIds.size(), "?"));
        return jdbc.query("select * from posts where parent_id in (" + marks
                + ") order by created_at, id", ROW, questionIds.toArray());
    }
}
