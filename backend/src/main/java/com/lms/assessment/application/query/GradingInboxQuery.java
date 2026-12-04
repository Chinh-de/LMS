package com.lms.assessment.application.query;

import com.lms.assessment.application.port.AssignmentRepository;
import com.lms.assessment.domain.Assignment;
import com.lms.assessment.domain.GradeEntry;
import com.lms.assessment.domain.Submission;
import com.lms.assessment.domain.SubmittedFile;
import com.lms.course.contracts.TaughtCourses;
import com.lms.identity.contracts.UserDirectory;
import com.lms.identity.contracts.UserSummary;
import com.lms.shared.kernel.ForbiddenException;
import com.lms.shared.kernel.PageQuery;
import com.lms.shared.kernel.PageResult;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/** Bài nộp cần chấm của mọi khóa mà người này giảng dạy hoặc trợ giảng. */
public class GradingInboxQuery {

    public record Item(UUID id, UUID courseId, UUID assignmentId, String assignmentTitle, int maxScore,
                       UUID studentId, String studentName, String text, List<SubmittedFile> files,
                       Instant submittedAt, Integer score, List<GradeEntry> history) {}

    private final AssignmentRepository assignments;
    private final TaughtCourses courses;
    private final UserDirectory users;

    public GradingInboxQuery(AssignmentRepository assignments, TaughtCourses courses, UserDirectory users) {
        this.assignments = assignments;
        this.courses = courses;
        this.users = users;
    }

    public PageResult<Item> execute(UUID actorId, UUID courseId, UUID assignmentId, Boolean graded,
                                    PageQuery page) {
        var mine = courses.staffedBy(actorId);
        if (courseId != null && !mine.contains(courseId)) {
            throw new ForbiddenException("not_course_staff", "Bạn không giảng dạy khóa này");
        }
        var found = assignments.findAcrossCourses(courseId == null ? mine : List.of(courseId), assignmentId,
                graded, page);
        var names = users.findByIds(found.items().stream().map(Submission::studentId).toList()).stream()
                .collect(Collectors.toMap(UserSummary::id, UserSummary::displayName));
        var known = new HashMap<UUID, Assignment>();
        var items = found.items().stream().map(s -> {
            var assignment = known.computeIfAbsent(s.assignmentId(),
                    id -> assignments.findById(id).orElseThrow());
            return new Item(s.id(), assignment.courseId(), assignment.id(), assignment.title(),
                    assignment.maxScore(), s.studentId(), names.getOrDefault(s.studentId(), ""), s.text(),
                    s.files(), s.submittedAt(), s.grade().map(GradeEntry::score).orElse(null), s.history());
        }).toList();
        return new PageResult<>(items, found.page(), found.size(), found.total());
    }
}
