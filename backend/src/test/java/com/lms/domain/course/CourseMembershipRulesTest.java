package com.lms.domain.course;

import com.lms.kernel.DomainException;
import com.lms.kernel.NotFoundException;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CourseMembershipRulesTest {

    private final UUID owner = UUID.randomUUID();
    private final UUID helper = UUID.randomUUID();
    private final Course course = Course.create(UUID.randomUUID(), "Khóa", owner);

    private static void assertLastInstructor(Runnable action) {
        assertThatThrownBy(action::run).isInstanceOfSatisfying(DomainException.class,
                e -> assertThat(e.code()).isEqualTo("last_instructor"));
    }

    @Test
    void assistantCanViewButNotEdit() {
        course.assignMember(helper, MemberRole.ASSISTANT);

        course.requireStaff(helper);
        assertThatThrownBy(() -> course.requireInstructor(helper)).hasMessageContaining("giảng viên");
    }

    @Test
    void theLastInstructorCannotBeRemovedOrDemoted() {
        course.assignMember(helper, MemberRole.ASSISTANT);

        assertLastInstructor(() -> course.removeMember(owner));
        assertLastInstructor(() -> course.assignMember(owner, MemberRole.ASSISTANT));
    }

    @Test
    void anInstructorCanLeaveOnceAnotherExists() {
        course.assignMember(helper, MemberRole.INSTRUCTOR);

        course.removeMember(owner);

        assertThat(course.roleOf(owner)).isEmpty();
    }

    @Test
    void removingANonMemberFails() {
        assertThatThrownBy(() -> course.removeMember(helper)).isInstanceOf(NotFoundException.class);
    }
}
