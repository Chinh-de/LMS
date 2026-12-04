package com.lms.engagement.application.usecase;

import com.lms.course.contracts.CourseStatistics;
import com.lms.course.contracts.CourseSummaryQuery;
import com.lms.course.contracts.TaughtCourses;
import com.lms.identity.contracts.UserPermissions;
import com.lms.identity.contracts.UserStatistics;
import com.lms.learning.contracts.CourseParticipants;
import com.lms.learning.contracts.EnrollmentStatistics;
import com.lms.shared.kernel.ForbiddenException;
import com.lms.shared.kernel.Permission;

import java.time.Clock;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/** Số liệu tổng quan, tính khi được hỏi từ dữ liệu hiện tại của các module. */
public class OverviewQueries {

    private static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final int MONTHS = 6;
    private static final int TOP = 5;

    public record CourseSize(UUID courseId, String title, int students) {}

    public record Month(String month, long enrollments) {}

    public record Teaching(int courseCount, long publishedCount, int studentCount, int enrollmentCount,
                           List<CourseSize> topCourses, List<Month> monthly) {}

    public record Admin(Map<String, Long> usersByRole, long lockedUsers, long publishedCourses,
                        long draftCourses, long enrollments, List<CourseSize> topCourses, List<Month> monthly) {}

    private final UserPermissions permissions;
    private final TaughtCourses taught;
    private final CourseSummaryQuery courses;
    private final CourseParticipants participants;
    private final UserStatistics users;
    private final CourseStatistics courseNumbers;
    private final EnrollmentStatistics enrollments;
    private final Clock clock;

    public OverviewQueries(UserPermissions permissions, TaughtCourses taught, CourseSummaryQuery courses,
                           CourseParticipants participants, UserStatistics users,
                           CourseStatistics courseNumbers, EnrollmentStatistics enrollments, Clock clock) {
        this.permissions = permissions;
        this.taught = taught;
        this.courses = courses;
        this.participants = participants;
        this.users = users;
        this.courseNumbers = courseNumbers;
        this.enrollments = enrollments;
        this.clock = clock;
    }

    // shortcut: tải từng khóa một; đủ cho vài chục khóa mỗi giảng viên, nhiều hơn thì cần truy vấn theo lô
    public Teaching teaching(UUID actorId) {
        require(actorId, Permission.COURSE_CREATE, "Chỉ giảng viên được xem");
        var summaries = courses.summaries(taught.taughtBy(actorId));
        var people = new HashSet<UUID>();
        var sizes = summaries.stream().map(course -> {
            var ids = participants.studentIds(course.courseId());
            people.addAll(ids);
            return new CourseSize(course.courseId(), course.title(), ids.size());
        }).toList();
        var monthly = monthly(summaries.stream()
                .flatMap(course -> participants.enrollmentDates(course.courseId()).stream())
                .toList());
        return new Teaching(summaries.size(),
                summaries.stream().filter(CourseSummaryQuery.CourseSummary::published).count(),
                people.size(), sizes.stream().mapToInt(CourseSize::students).sum(),
                sizes.stream()
                        .sorted(Comparator.comparingInt(CourseSize::students).reversed()
                                .thenComparing(CourseSize::title))
                        .limit(TOP).toList(),
                monthly);
    }

    public Admin admin(UUID actorId) {
        require(actorId, Permission.USER_MANAGE, "Chỉ admin được xem");
        var accounts = users.count();
        var totals = courseNumbers.count();
        var sizes = enrollments.largestCourses(TOP);
        var top = courses.summaries(List.copyOf(sizes.keySet())).stream()
                .map(course -> new CourseSize(course.courseId(), course.title(), sizes.get(course.courseId())))
                .sorted(Comparator.comparingInt(CourseSize::students).reversed().thenComparing(CourseSize::title))
                .toList();
        var since = firstMonth().atDay(1).atStartOfDay(ZONE).toInstant();
        return new Admin(accounts.byRole(), accounts.locked(), totals.published(), totals.draft(),
                enrollments.activeEnrollments(), top, monthly(enrollments.activeEnrollmentDatesSince(since)));
    }

    private YearMonth firstMonth() {
        return YearMonth.now(clock.withZone(ZONE)).minusMonths(MONTHS - 1L);
    }

    /** Đủ {@value #MONTHS} tháng gần nhất, tháng không có lượt nào vẫn hiện số 0. */
    private List<Month> monthly(List<Instant> dates) {
        var counts = dates.stream()
                .collect(Collectors.groupingBy(date -> YearMonth.from(date.atZone(ZONE)), Collectors.counting()));
        return IntStream.range(0, MONTHS)
                .mapToObj(index -> firstMonth().plusMonths(index))
                .map(month -> new Month(month.toString(), counts.getOrDefault(month, 0L)))
                .toList();
    }

    private void require(UUID actorId, Permission permission, String message) {
        if (!permissions.allows(actorId, permission)) {
            throw new ForbiddenException("permission_required", message);
        }
    }
}
