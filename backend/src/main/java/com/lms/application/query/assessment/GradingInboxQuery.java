package com.lms.application.query.assessment;

import com.lms.application.api.course.TaughtCourses;
import com.lms.application.port.assessment.GradingInboxReader;
import com.lms.application.usecase.assessment.AssignmentUseCases;
import com.lms.kernel.ForbiddenException;
import com.lms.kernel.PageQuery;
import com.lms.kernel.PageResult;

import java.util.UUID;

public class GradingInboxQuery implements ViewGradingInbox {

    private final GradingInboxReader inbox;
    private final TaughtCourses courses;

    public GradingInboxQuery(GradingInboxReader inbox, TaughtCourses courses) {
        this.inbox = inbox;
        this.courses = courses;
    }

    @Override
    public PageResult<Item> execute(UUID actorId, UUID courseId, UUID assignmentId, Boolean graded,
                                    PageQuery page) {
        if (courseId != null && !courses.staffedBy(actorId).contains(courseId)) {
            throw new ForbiddenException("not_course_staff", "Bạn không giảng dạy khóa này");
        }
        var found = inbox.findForStaff(actorId, courseId, assignmentId, graded, page);
        var items = found.items().stream().map(row -> {
            var s = row.submission();
            return new Item(s.id(), row.courseId(), s.assignmentId(), row.assignmentTitle(), row.maxScore(),
                    s.studentId(), row.studentName(), s.text(), AssignmentUseCases.files(s.files()),
                    s.submittedAt(), s.grade().map(entry -> entry.score()).orElse(null),
                    AssignmentUseCases.history(s.history()));
        }).toList();
        return new PageResult<>(items, found.page(), found.size(), found.total());
    }
}
