package com.lms.application.usecase.assessment;

import java.util.stream.Collectors;
import com.lms.application.api.identity.UserSummary;
import com.lms.application.api.identity.UserDirectory;
import com.lms.application.port.assessment.AssignmentRepository;
import com.lms.application.event.assessment.AssignmentGraded;
import com.lms.application.event.assessment.AssignmentPublished;
import com.lms.application.api.assessment.CourseStudents;
import com.lms.domain.assessment.Assignment;
import com.lms.domain.assessment.Submission;
import com.lms.domain.assessment.SubmittedFile;
import com.lms.application.api.course.CourseMembershipQuery;
import com.lms.application.api.media.MediaAssetQuery;
import com.lms.application.shared.EventPublisher;
import com.lms.application.shared.UnitOfWork;
import com.lms.kernel.DomainException;
import com.lms.kernel.ForbiddenException;
import com.lms.kernel.NotFoundException;
import com.lms.kernel.PageQuery;
import com.lms.kernel.PageResult;

import java.time.Clock;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.UUID;
import java.util.function.Consumer;

public class AssignmentUseCases implements ManageAssignments {

    private final AssignmentRepository assignments;
    private final CourseMembershipQuery memberships;
    private final CourseStaff staff;
    private final CourseStudents students;
    private final MediaAssetQuery assets;
    private final UnitOfWork unitOfWork;
    private final EventPublisher publisher;
    private final Clock clock;
    private final UserDirectory users;

    public AssignmentUseCases(AssignmentRepository assignments, CourseMembershipQuery memberships,
                              CourseStudents students, MediaAssetQuery assets, UnitOfWork unitOfWork,
                              EventPublisher publisher, Clock clock, UserDirectory users) {
        this.users = users;
        this.assignments = assignments;
        this.memberships = memberships;
        this.staff = new CourseStaff(memberships);
        this.students = students;
        this.assets = assets;
        this.unitOfWork = unitOfWork;
        this.publisher = publisher;
        this.clock = clock;
    }

    @Override
    public UUID create(UUID actorId, UUID courseId, Draft draft) {
        staff.requireInstructor(actorId, courseId);
        var assignment = build(UUID.randomUUID(), courseId, draft);
        return unitOfWork.execute(() -> {
            assignments.save(assignment);
            publisher.publish(List.of(new AssignmentPublished(UUID.randomUUID(), clock.instant(), courseId,
                    assignment.id(), assignment.title(), assignment.dueAt())));
            return assignment.id();
        });
    }

    @Override
    public void update(UUID actorId, UUID assignmentId, Draft draft) {
        var current = assignment(assignmentId);
        staff.requireInstructor(actorId, current.courseId());
        var updated = build(assignmentId, current.courseId(), draft);
        unitOfWork.execute(() -> {
            requireRoomForGrades(updated);
            assignments.save(updated);
            return null;
        });
    }

    /** Hạ thang điểm dưới điểm đã chấm sẽ làm phần trăm của học viên vượt 100%. */
    private void requireRoomForGrades(Assignment updated) {
        var highest = assignments.highestScore(updated.id());
        if (highest.isPresent() && highest.getAsInt() > updated.maxScore()) {
            throw new DomainException("max_score_below_grade", "Đã có bài được chấm " + highest.getAsInt()
                    + " điểm, thang điểm không được thấp hơn");
        }
    }

    @Override
    public void delete(UUID actorId, UUID assignmentId) {
        var assignment = assignment(assignmentId);
        staff.requireInstructor(actorId, assignment.courseId());
        unitOfWork.execute(() -> {
            if (assignments.hasSubmissions(assignmentId)) {
                throw new DomainException("assignment_has_submissions", "Đã có bài nộp nên không xóa được bài tập");
            }
            assignments.delete(assignmentId);
            return null;
        });
    }

    @Override
    public List<Item> list(UUID actorId, UUID courseId) {
        if (memberships.roleOf(actorId, courseId).isEmpty() && !students.isStudent(actorId, courseId)) {
            throw new ForbiddenException("not_in_course", "Bạn không thuộc khóa này");
        }
        return assignments.findByCourse(courseId).stream()
                .map(a -> new Item(a.id(), a.courseId(), a.title(), a.instructions(), a.maxScore(), a.dueAt()))
                .toList();
    }

    @Override
    public void extend(UUID actorId, UUID assignmentId, UUID studentId, Instant dueAt) {
        var assignment = assignment(assignmentId);
        staff.requireInstructor(actorId, assignment.courseId());
        if (!students.isStudent(studentId, assignment.courseId())) {
            throw new DomainException("not_a_student", "Người này không học khóa này");
        }
        if (dueAt == null || !dueAt.isAfter(assignment.dueAt())) {
            throw new DomainException("invalid_extension", "Hạn mới phải sau hạn chung");
        }
        assignments.extend(assignmentId, studentId, dueAt);
    }

    @Override
    public void submit(UUID studentId, UUID assignmentId, String text, List<File> files) {
        var assignment = assignmentForStudent(studentId, assignmentId);
        files.forEach(file -> requireOwnFile(studentId, assignment.courseId(), file.assetId()));
        unitOfWork.execute(() -> {
            var existing = assignments.findSubmissionForUpdate(assignmentId, studentId);
            var submission = existing.orElseGet(
                    () -> Submission.empty(UUID.randomUUID(), assignmentId, studentId));
            var submitted = files.stream().map(f -> new SubmittedFile(f.assetId(), f.name())).toList();
            submission.submit(text, submitted, dueFor(assignment, studentId), clock.instant());
            if (existing.isPresent()) {
                assignments.saveSubmission(submission);
            } else {
                assignments.addSubmission(submission);
            }
            return null;
        });
    }

    @Override
    public MySubmission mine(UUID studentId, UUID assignmentId) {
        var assignment = assignmentForStudent(studentId, assignmentId);
        var due = dueFor(assignment, studentId);
        return unitOfWork.execute(() -> assignments.findSubmissionForUpdate(assignmentId, studentId)
                .map(s -> new MySubmission(due, s.text(), files(s.files()), s.submittedAt(),
                        s.grade().map(entry -> entry.score()).orElse(null),
                        s.grade().map(entry -> entry.comment()).orElse(null)))
                .orElseGet(() -> new MySubmission(due, "", List.of(), null, null, null)));
    }

    @Override
    public PageResult<SubmissionDetail> submissions(UUID actorId, UUID assignmentId, PageQuery page) {
        staff.requireStaff(actorId, assignment(assignmentId).courseId());
        var found = assignments.findSubmissions(assignmentId, page);
        return new PageResult<>(describe(found.items()), found.page(), found.size(), found.total());
    }

    @Override
    public SubmissionDetail submission(UUID actorId, UUID submissionId) {
        return unitOfWork.execute(() -> {
            var submission = lock(submissionId);
            staff.requireStaff(actorId, assignment(submission.assignmentId()).courseId());
            return describe(List.of(submission)).getFirst();
        });
    }

    @Override
    public List<StudentStatus> students(UUID actorId, UUID assignmentId) {
        var assignment = assignment(assignmentId);
        staff.requireStaff(actorId, assignment.courseId());
        var submissions = assignments.findSubmissionsInCourse(assignment.courseId()).stream()
                .filter(s -> s.assignmentId().equals(assignmentId))
                .collect(Collectors.toMap(Submission::studentId, Function.identity()));
        var extensions = assignments.extensionsOf(assignmentId);
        return users.findByIds(students.studentIds(assignment.courseId())).stream()
                .sorted(Comparator.comparing(UserSummary::displayName))
                .map(user -> {
                    var submission = Optional.ofNullable(submissions.get(user.id()));
                    // Gia hạn sớm hơn hạn chung thì không có tác dụng, giống lúc nộp bài
                    var due = Optional.ofNullable(extensions.get(user.id()))
                            .filter(extended -> extended.isAfter(assignment.dueAt()))
                            .orElse(assignment.dueAt());
                    return new StudentStatus(user.id(), user.displayName(), user.email(), due,
                            submission.map(Submission::submittedAt).orElse(null),
                            submission.flatMap(Submission::grade).map(entry -> entry.score()).orElse(null));
                })
                .toList();
    }

    @Override
    public void grade(UUID actorId, UUID submissionId, int score, String comment) {
        changeGrade(actorId, submissionId, (submission) -> submission.grade(score, comment, actorId,
                assignment(submission.assignmentId()).maxScore(), clock.instant()));
    }

    @Override
    public void undoGrade(UUID actorId, UUID submissionId) {
        changeGrade(actorId, submissionId, submission -> submission.undoLastGrade(actorId, clock.instant()));
    }

    private List<SubmissionDetail> describe(List<Submission> items) {
        var names = users.findByIds(items.stream().map(Submission::studentId).toList()).stream()
                .collect(Collectors.toMap(UserSummary::id, UserSummary::displayName));
        return items.stream()
                .map(s -> new SubmissionDetail(s.id(), s.studentId(), names.getOrDefault(s.studentId(), ""),
                        s.text(), files(s.files()), s.submittedAt(),
                        s.grade().map(entry -> entry.score()).orElse(null), history(s.history())))
                .toList();
    }

    public static List<File> files(List<SubmittedFile> files) {
        return files.stream().map(f -> new File(f.assetId(), f.name())).toList();
    }

    public static List<GradeEntry> history(List<com.lms.domain.assessment.GradeEntry> history) {
        return history.stream()
                .map(e -> new GradeEntry(e.score(), e.comment(), e.graderId(), e.at(), e.undo()))
                .toList();
    }

    private void changeGrade(UUID actorId, UUID submissionId, Consumer<Submission> change) {
        unitOfWork.execute(() -> {
            var submission = lock(submissionId);
            var assignment = assignment(submission.assignmentId());
            staff.requireStaff(actorId, assignment.courseId());
            change.accept(submission);
            assignments.saveSubmission(submission);
            submission.grade().ifPresent(entry -> publisher.publish(List.of(new AssignmentGraded(
                    UUID.randomUUID(), clock.instant(), submission.studentId(), assignment.courseId(),
                    assignment.id(), assignment.title(), entry.score(), assignment.maxScore()))));
            return null;
        });
    }

    /** Chỉ nhận file do chính học viên tải lên trong khóa này, nếu không sẽ mở được file người khác. */
    private void requireOwnFile(UUID studentId, UUID courseId, UUID assetId) {
        boolean usable = assets.find(assetId)
                .filter(a -> a.usable() && !a.video())
                .filter(a -> a.courseId().equals(courseId) && a.ownerId().equals(studentId))
                .isPresent();
        if (!usable) {
            throw new DomainException("file_not_usable", "Không dùng được file này cho bài nộp");
        }
    }

    private Instant dueFor(Assignment assignment, UUID studentId) {
        return assignments.extensionFor(assignment.id(), studentId)
                .filter(extended -> extended.isAfter(assignment.dueAt()))
                .orElse(assignment.dueAt());
    }

    private Assignment assignmentForStudent(UUID studentId, UUID assignmentId) {
        var assignment = assignment(assignmentId);
        if (!students.isStudent(studentId, assignment.courseId())) {
            throw new ForbiddenException("not_in_course", "Bạn không học khóa này");
        }
        return assignment;
    }

    private Assignment assignment(UUID id) {
        return assignments.findById(id)
                .orElseThrow(() -> new NotFoundException("assignment_not_found", "Không tìm thấy bài tập"));
    }

    private Submission lock(UUID submissionId) {
        return assignments.findSubmissionForUpdate(submissionId)
                .orElseThrow(() -> new NotFoundException("submission_not_found", "Không tìm thấy bài nộp"));
    }

    private static Assignment build(UUID id, UUID courseId, Draft draft) {
        return new Assignment(id, courseId, draft.title(), draft.instructions(), draft.maxScore(),
                draft.dueAt());
    }
}
