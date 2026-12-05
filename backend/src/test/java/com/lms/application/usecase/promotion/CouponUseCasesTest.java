package com.lms.application.usecase.promotion;

import com.lms.application.api.course.CourseSummaryQuery;
import com.lms.application.port.promotion.InMemoryPromotionStore;
import com.lms.application.shared.UnitOfWork;
import com.lms.kernel.ConflictException;
import com.lms.kernel.DomainException;
import com.lms.kernel.ForbiddenException;
import com.lms.kernel.NotFoundException;
import com.lms.kernel.PageQuery;
import com.lms.kernel.Permission;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CouponUseCasesTest {

    private static final Instant START = Instant.parse("2026-12-01T00:00:00Z");
    private static final Instant END = Instant.parse("2026-12-31T00:00:00Z");

    private final UUID admin = UUID.randomUUID();
    private final UUID student = UUID.randomUUID();
    private final UUID courseId = UUID.randomUUID();

    private final InMemoryPromotionStore store = new InMemoryPromotionStore();
    private final CourseSummaryQuery courses = ids -> ids.stream()
            .filter(courseId::equals)
            .map(id -> new CourseSummaryQuery.CourseSummary(id, "Java", true))
            .toList();
    private final UnitOfWork unitOfWork = new UnitOfWork() {
        public <T> T execute(Supplier<T> work) {
            return work.get();
        }
    };
    private final ManageCoupons coupons = new CouponUseCases(store, store, courses, unitOfWork,
            (userId, permission) -> userId.equals(admin) && permission == Permission.PROMOTION_MANAGE);

    private ManageCoupons.CreateCommand command(String code, UUID course) {
        return new ManageCoupons.CreateCommand(admin, code, "PERCENT", 20, START, END, 100, course);
    }

    // Luật 1: chỉ người có PROMOTION_MANAGE tạo, tắt, xem mã

    @Test
    void managerCreatesCoupon() {
        var created = coupons.create(command("sale20", courseId));

        assertThat(created.code()).isEqualTo("SALE20");
        assertThat(created.type()).isEqualTo("PERCENT");
        assertThat(created.value()).isEqualTo(20);
        assertThat(created.startsAt()).isEqualTo(START);
        assertThat(created.endsAt()).isEqualTo(END);
        assertThat(created.maxUses()).isEqualTo(100);
        assertThat(created.courseId()).isEqualTo(courseId);
        assertThat(created.active()).isTrue();
        assertThat(created.used()).isZero();
        assertThat(store.findById(created.id())).isPresent();
    }

    @Test
    void couponForAllCoursesHasNoCourse() {
        var created = coupons.create(command("ALLCOURSES", null));

        assertThat(created.courseId()).isNull();
    }

    @Test
    void userWithoutPermissionCannotCreate() {
        var cmd = new ManageCoupons.CreateCommand(student, "SALE20", "PERCENT", 20, START, END, null, null);

        assertThatThrownBy(() -> coupons.create(cmd))
                .isInstanceOf(ForbiddenException.class);
        assertThat(store.existsByCode("SALE20")).isFalse();
    }

    @Test
    void codeMustBeUniqueIgnoringCase() {
        coupons.create(command("SALE20", null));

        assertThatThrownBy(() -> coupons.create(command("sale20", null)))
                .isInstanceOf(ConflictException.class)
                .extracting("code").isEqualTo("coupon_code_taken");
    }

    @Test
    void unknownDiscountTypeIsRejected() {
        var cmd = new ManageCoupons.CreateCommand(admin, "SALE20", "FREE", 20, START, END, null, null);

        assertThatThrownBy(() -> coupons.create(cmd))
                .isInstanceOf(DomainException.class)
                .extracting("code").isEqualTo("invalid_discount_type");
    }

    @Test
    void courseMustExist() {
        assertThatThrownBy(() -> coupons.create(command("SALE20", UUID.randomUUID())))
                .isInstanceOf(NotFoundException.class)
                .extracting("code").isEqualTo("course_not_found");
    }

    @Test
    void managerDisablesCoupon() {
        var created = coupons.create(command("SALE20", null));
        store.redeem(created.id(), student);

        var disabled = coupons.disable(admin, created.id());

        assertThat(disabled.active()).isFalse();
        assertThat(disabled.used()).isEqualTo(1);
        assertThat(store.findById(created.id()).orElseThrow().active()).isFalse();
    }

    @Test
    void userWithoutPermissionCannotDisable() {
        var created = coupons.create(command("SALE20", null));

        assertThatThrownBy(() -> coupons.disable(student, created.id()))
                .isInstanceOf(ForbiddenException.class);
        assertThat(store.findById(created.id()).orElseThrow().active()).isTrue();
    }

    @Test
    void disablingUnknownCouponIsNotFound() {
        assertThatThrownBy(() -> coupons.disable(admin, UUID.randomUUID()))
                .isInstanceOf(NotFoundException.class)
                .extracting("code").isEqualTo("coupon_not_found");
    }

    @Test
    void managerListsCouponsWithUsage() {
        var first = coupons.create(command("SALE20", null));
        coupons.create(command("SALE30", courseId));
        store.redeem(first.id(), student);

        var page = coupons.list(admin, new PageQuery(0, 10));

        assertThat(page.total()).isEqualTo(2);
        assertThat(page.items()).extracting(ManageCoupons.CouponView::code)
                .containsExactly("SALE20", "SALE30");
        assertThat(page.items()).extracting(ManageCoupons.CouponView::used)
                .containsExactly(1L, 0L);
    }

    @Test
    void userWithoutPermissionCannotList() {
        assertThatThrownBy(() -> coupons.list(student, new PageQuery(0, 10)))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void listIsEmptyWhenNoCoupons() {
        assertThat(coupons.list(admin, new PageQuery(0, 10)).items()).isEqualTo(List.of());
    }
}
