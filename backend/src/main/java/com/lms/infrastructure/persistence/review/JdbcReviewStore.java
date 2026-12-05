package com.lms.infrastructure.persistence.review;

import com.lms.application.port.review.ReviewStore;
import com.lms.application.usecase.review.ReviewCourse;
import com.lms.domain.review.CourseReview;
import com.lms.domain.review.RatingSummary;
import com.lms.kernel.PageQuery;
import com.lms.kernel.PageResult;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.util.Optional;
import java.util.UUID;

@Repository
class JdbcReviewStore implements ReviewStore {

    private static final RowMapper<CourseReview> ROW = (row, index) -> new CourseReview(
            row.getObject("id", UUID.class),
            row.getObject("course_id", UUID.class),
            row.getObject("user_id", UUID.class),
            row.getInt("rating"),
            row.getString("comment"),
            row.getBoolean("hidden"),
            row.getTimestamp("created_at").toInstant(),
            row.getTimestamp("updated_at").toInstant(),
            row.getLong("version"));

    private static final RowMapper<ReviewCourse.ReviewItem> ITEM_ROW = (row, index) -> new ReviewCourse.ReviewItem(
            row.getObject("id", UUID.class),
            row.getObject("course_id", UUID.class),
            row.getString("author_name"),
            row.getInt("rating"),
            row.getString("comment"),
            row.getTimestamp("updated_at").toInstant());

    private final JdbcTemplate jdbc;

    JdbcReviewStore(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<CourseReview> findByCourseAndUser(UUID courseId, UUID userId) {
        return jdbc.query("select * from reviews where course_id = ? and user_id = ?", ROW, courseId, userId)
                .stream().findFirst();
    }

    @Override
    public Optional<CourseReview> findById(UUID id) {
        return jdbc.query("select * from reviews where id = ?", ROW, id).stream().findFirst();
    }

    @Override
    public CourseReview save(CourseReview r) {
        var updated = jdbc.query("""
                update reviews
                   set rating = ?, comment = ?, hidden = ?, updated_at = ?, version = version + 1
                 where id = ?
                returning *""",
                ROW, r.rating(), r.comment(), r.hidden(), Timestamp.from(r.updatedAt()), r.id());
        if (!updated.isEmpty()) {
            return updated.getFirst();
        }
        // Hai yêu cầu đồng thời cùng đánh giá lần đầu: gộp vào một dòng duy nhất theo (course_id, user_id),
        // giữ nguyên id, created_at và trạng thái hidden của bản ghi hiện có.
        return jdbc.query("""
                insert into reviews (id, course_id, user_id, rating, comment, hidden, created_at, updated_at, version)
                values (?, ?, ?, ?, ?, ?, ?, ?, 0)
                on conflict (course_id, user_id) do update
                   set rating = excluded.rating,
                       comment = excluded.comment,
                       updated_at = excluded.updated_at,
                       version = reviews.version + 1
                returning *""",
                ROW, r.id(), r.courseId(), r.userId(), r.rating(), r.comment(), r.hidden(),
                Timestamp.from(r.createdAt()), Timestamp.from(r.updatedAt())).getFirst();
    }

    @Override
    public boolean deleteByCourseAndUser(UUID courseId, UUID userId) {
        return jdbc.update("delete from reviews where course_id = ? and user_id = ?", courseId, userId) > 0;
    }

    @Override
    public RatingSummary summarizeVisible(UUID courseId) {
        return jdbc.queryForObject("""
                select coalesce(avg(rating), 0) as avg_rating, count(*) as total
                  from reviews
                 where course_id = ? and not hidden""",
                (row, index) -> RatingSummary.of(row.getDouble("avg_rating"), row.getLong("total")),
                courseId);
    }

    @Override
    public PageResult<ReviewCourse.ReviewItem> findVisibleByCourse(UUID courseId, PageQuery page) {
        var where = " from reviews r join users u on u.id = r.user_id where r.course_id = ? and not r.hidden";
        long total = jdbc.queryForObject("select count(*)" + where, Long.class, courseId);
        var items = jdbc.query("""
                select r.id, r.course_id, u.display_name as author_name, r.rating, r.comment, r.updated_at"""
                        + where + " order by r.updated_at desc, r.id limit ? offset ?",
                ITEM_ROW, courseId, page.size(), (long) page.page() * page.size());
        return new PageResult<>(items, page.page(), page.size(), total);
    }

    @Override
    public PageResult<CourseReview> findAll(PageQuery page) {
        long total = jdbc.queryForObject("select count(*) from reviews", Long.class);
        var items = jdbc.query("select * from reviews order by updated_at desc, id limit ? offset ?",
                ROW, page.size(), (long) page.page() * page.size());
        return new PageResult<>(items, page.page(), page.size(), total);
    }
}
