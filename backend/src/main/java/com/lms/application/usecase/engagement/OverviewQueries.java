package com.lms.application.usecase.engagement;

import com.lms.application.api.course.CourseStatistics;
import com.lms.application.api.course.CourseSummaryQuery;
import com.lms.application.api.identity.UserPermissions;
import com.lms.application.api.identity.UserStatistics;
import com.lms.application.api.learning.EnrollmentStatistics;
import com.lms.application.port.engagement.TeachingStatistics;
import com.lms.kernel.ForbiddenException;
import com.lms.kernel.Permission;

import java.time.Clock;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/** Số liệu tổng quan, tính khi được hỏi từ dữ liệu hiện tại của các module. */
public class OverviewQueries implements ViewOverviews {

    private static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final int MONTHS = 6;
    private static final int TOP = 5;

    private final UserPermissions permissions;
    private final TeachingStatistics teaching;
    private final CourseSummaryQuery courses;
    private final UserStatistics users;
    private final CourseStatistics courseNumbers;
    private final EnrollmentStatistics enrollments;
    private final Clock clock;

    public OverviewQueries(UserPermissions permissions, TeachingStatistics teaching, CourseSummaryQuery courses,
                           UserStatistics users, CourseStatistics courseNumbers, EnrollmentStatistics enrollments,
                           Clock clock) {
        this.permissions = permissions;
        this.teaching = teaching;
        this.courses = courses;
        this.users = users;
        this.courseNumbers = courseNumbers;
        this.enrollments = enrollments;
        this.clock = clock;
    }

    @Override
    public Teaching teaching(UUID actorId) {
        require(actorId, Permission.COURSE_CREATE, "Chỉ giảng viên được xem");
        var taught = teaching.courses(actorId);
        var sizes = taught.stream()
                .map(course -> new CourseSize(course.courseId(), course.title(), course.students()))
                .toList();
        var since = firstMonth().atDay(1).atStartOfDay(ZONE).toInstant();
        return new Teaching(taught.size(),
                taught.stream().filter(TeachingStatistics.TaughtCourse::published).count(),
                teaching.distinctStudents(actorId), sizes.stream().mapToInt(CourseSize::students).sum(),
                sizes.stream()
                        .sorted(Comparator.comparingInt(CourseSize::students).reversed()
                                .thenComparing(CourseSize::title))
                        .limit(TOP).toList(),
                monthly(teaching.enrollmentDatesSince(actorId, since)));
    }

    @Override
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
