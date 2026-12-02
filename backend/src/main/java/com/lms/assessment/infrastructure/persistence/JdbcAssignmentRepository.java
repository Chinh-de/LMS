package com.lms.assessment.infrastructure.persistence;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import com.lms.assessment.application.port.AssignmentRepository;
import com.lms.assessment.domain.Assignment;
import com.lms.assessment.domain.GradeEntry;
import com.lms.assessment.domain.Submission;
import com.lms.assessment.domain.SubmittedFile;
import com.lms.shared.kernel.ConflictException;
import com.lms.shared.kernel.PageQuery;
import com.lms.shared.kernel.PageResult;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Repository
class JdbcAssignmentRepository implements AssignmentRepository {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private static final RowMapper<Assignment> ASSIGNMENT = (row, index) -> new Assignment(
            row.getObject("id", UUID.class), row.getObject("course_id", UUID.class), row.getString("title"),
            row.getString("instructions"), row.getInt("max_score"), row.getTimestamp("due_at").toInstant());

    private static final RowMapper<Submission> SUBMISSION = (row, index) -> Submission.restore(
            row.getObject("id", UUID.class), row.getObject("assignment_id", UUID.class),
            row.getObject("student_id", UUID.class), row.getString("text"),
            JSON.readValue(row.getString("files"), new TypeReference<List<SubmittedFile>>() {
            }),
            row.getTimestamp("submitted_at").toInstant(),
            JSON.readValue(row.getString("history"), new TypeReference<List<GradeEntry>>() {
            }));

    private final JdbcTemplate jdbc;

    JdbcAssignmentRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<Assignment> findById(UUID id) {
        return jdbc.query("select * from assessment.assignments where id = ?", ASSIGNMENT, id)
                .stream().findFirst();
    }

    @Override
    public List<Assignment> findByCourse(UUID courseId) {
        return jdbc.query("select * from assessment.assignments where course_id = ? order by due_at, id",
                ASSIGNMENT, courseId);
    }

    @Override
    public void save(Assignment a) {
        jdbc.update("""
                insert into assessment.assignments (id, course_id, title, instructions, max_score, due_at)
                values (?, ?, ?, ?, ?, ?)
                on conflict (id) do update set title = excluded.title, instructions = excluded.instructions,
                    max_score = excluded.max_score, due_at = excluded.due_at,
                    reminded_at = case when assignments.due_at = excluded.due_at then assignments.reminded_at end""",
                a.id(), a.courseId(), a.title(), a.instructions(), a.maxScore(), Timestamp.from(a.dueAt()));
    }

    @Override
    public List<Assignment> claimDueForReminder(Instant now, Instant until) {
        return jdbc.query("""
                update assessment.assignments set reminded_at = ?
                where reminded_at is null and due_at > ? and due_at <= ?
                returning *""", ASSIGNMENT, Timestamp.from(now), Timestamp.from(now), Timestamp.from(until));
    }

    @Override
    public Set<UUID> settledStudents(UUID assignmentId) {
        return Set.copyOf(jdbc.queryForList("""
                select student_id from assessment.submissions where assignment_id = ?
                union
                select student_id from assessment.extensions where assignment_id = ?""",
                UUID.class, assignmentId, assignmentId));
    }

    @Override
    public Optional<Instant> extensionFor(UUID assignmentId, UUID studentId) {
        return jdbc.query("select due_at from assessment.extensions where assignment_id = ? and student_id = ?",
                (row, index) -> row.getTimestamp(1).toInstant(), assignmentId, studentId)
                .stream().findFirst();
    }

    @Override
    public void extend(UUID assignmentId, UUID studentId, Instant dueAt) {
        jdbc.update("""
                insert into assessment.extensions (assignment_id, student_id, due_at) values (?, ?, ?)
                on conflict (assignment_id, student_id) do update set due_at = excluded.due_at""",
                assignmentId, studentId, Timestamp.from(dueAt));
    }

    @Override
    public Optional<Submission> findSubmissionForUpdate(UUID submissionId) {
        return jdbc.query("select * from assessment.submissions where id = ? for update",
                SUBMISSION, submissionId).stream().findFirst();
    }

    @Override
    public Optional<Submission> findSubmissionForUpdate(UUID assignmentId, UUID studentId) {
        return jdbc.query("""
                select * from assessment.submissions
                where assignment_id = ? and student_id = ? for update""",
                SUBMISSION, assignmentId, studentId).stream().findFirst();
    }

    @Override
    public PageResult<Submission> findSubmissions(UUID assignmentId, PageQuery page) {
        long total = jdbc.queryForObject("select count(*) from assessment.submissions where assignment_id = ?",
                Long.class, assignmentId);
        var items = jdbc.query("""
                select * from assessment.submissions where assignment_id = ?
                order by submitted_at, id limit ? offset ?""",
                SUBMISSION, assignmentId, page.size(), (long) page.page() * page.size());
        return new PageResult<>(items, page.page(), page.size(), total);
    }

    @Override
    public PageResult<Submission> findAcrossCourses(Collection<UUID> courseIds, UUID assignmentId, Boolean graded,
                                                    PageQuery page) {
        if (courseIds.isEmpty()) {
            return new PageResult<>(List.of(), page.page(), page.size(), 0);
        }
        var where = new StringBuilder(" from assessment.submissions s"
                + " join assessment.assignments a on a.id = s.assignment_id where a.course_id in ("
                + String.join(",", Collections.nCopies(courseIds.size(), "?")) + ")");
        var args = new ArrayList<Object>(courseIds);
        if (assignmentId != null) {
            where.append(" and a.id = ?");
            args.add(assignmentId);
        }
        if (graded != null) {
            // Dòng cuối của lịch sử điểm quyết định bài đang có điểm hay không
            where.append(" and (s.history::jsonb -> -1 ->> 'score') is ").append(graded ? "not null" : "null");
        }
        long total = jdbc.queryForObject("select count(*)" + where, Long.class, args.toArray());
        args.add(page.size());
        args.add((long) page.page() * page.size());
        var items = jdbc.query("select s.*" + where + " order by s.submitted_at, s.id limit ? offset ?",
                SUBMISSION, args.toArray());
        return new PageResult<>(items, page.page(), page.size(), total);
    }

    @Override
    public List<Submission> findSubmissionsInCourse(UUID courseId) {
        return jdbc.query("""
                select s.* from assessment.submissions s
                join assessment.assignments a on a.id = s.assignment_id where a.course_id = ?""",
                SUBMISSION, courseId);
    }

    @Override
    public void addSubmission(Submission s) {
        try {
            jdbc.update("""
                    insert into assessment.submissions
                    (id, assignment_id, student_id, text, files, history, submitted_at)
                    values (?, ?, ?, ?, ?, ?, ?)""",
                    s.id(), s.assignmentId(), s.studentId(), s.text(), JSON.writeValueAsString(s.files()),
                    JSON.writeValueAsString(s.history()), Timestamp.from(s.submittedAt()));
        } catch (DuplicateKeyException concurrentSubmit) {
            throw new ConflictException("submission_conflict", "Bài vừa được nộp ở nơi khác, hãy tải lại");
        }
    }

    @Override
    public void saveSubmission(Submission s) {
        jdbc.update("""
                update assessment.submissions set text = ?, files = ?, history = ?, submitted_at = ?
                where id = ?""",
                s.text(), JSON.writeValueAsString(s.files()), JSON.writeValueAsString(s.history()),
                Timestamp.from(s.submittedAt()), s.id());
    }

    @Override
    public boolean isInOwnSubmission(UUID studentId, UUID assetId) {
        // UUID không chứa ký tự đại diện của LIKE
        return jdbc.queryForObject("""
                select exists (select 1 from assessment.submissions where student_id = ? and files like ?)""",
                Boolean.class, studentId, "%" + assetId + "%");
    }
}
