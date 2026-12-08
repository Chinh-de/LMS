package com.lms.application.usecase.payment;

import com.lms.application.api.course.CourseMembershipQuery;
import com.lms.application.api.course.CourseRole;
import com.lms.application.port.payment.CoursePriceRepository;
import com.lms.kernel.DomainException;
import com.lms.kernel.ForbiddenException;

import java.time.Clock;

public class SetCoursePriceUseCase implements SetCoursePrice {

    private static final long MIN_PAID_VND = 10_000;

    private final CourseMembershipQuery memberships;
    private final CoursePriceRepository prices;
    private final Clock clock;

    public SetCoursePriceUseCase(CourseMembershipQuery memberships, CoursePriceRepository prices, Clock clock) {
        this.memberships = memberships;
        this.prices = prices;
        this.clock = clock;
    }

    @Override
    public long execute(Command command) {
        if (memberships.roleOf(command.actorId(), command.courseId()).filter(CourseRole.INSTRUCTOR::equals).isEmpty()) {
            throw new ForbiddenException("course_manager_required", "Chỉ giảng viên phụ trách được đặt giá");
        }
        long amount = command.amountVnd();
        if (amount != 0 && amount < MIN_PAID_VND) {
            throw new DomainException("invalid_price", "Giá là 0 hoặc từ 10.000 VND");
        }
        prices.save(command.courseId(), amount, clock.instant());
        return amount;
    }
}
