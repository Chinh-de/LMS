package com.lms.presentation.rest.course;

import com.lms.application.usecase.course.ManageCourseMembers;
import com.lms.application.api.course.CourseRole;
import com.lms.application.api.identity.CurrentUserProvider;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/courses/{courseId}/members")
class CourseMemberController {

    record MemberRequest(@NotBlank String email, @NotNull CourseRole role) {}

    record MemberResponse(UUID userId, String email, String displayName, CourseRole role) {}

    private final ManageCourseMembers members;
    private final CurrentUserProvider currentUser;

    CourseMemberController(ManageCourseMembers members, CurrentUserProvider currentUser) {
        this.members = members;
        this.currentUser = currentUser;
    }

    @GetMapping
    List<MemberResponse> list(@PathVariable UUID courseId) {
        return members.list(currentUser.require().id(), courseId).stream()
                .map(m -> new MemberResponse(m.userId(), m.email(), m.displayName(), m.role()))
                .toList();
    }

    @PutMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void assign(@PathVariable UUID courseId, @Valid @RequestBody MemberRequest request) {
        members.assign(currentUser.require().id(), courseId, request.email(), request.role());
    }

    @DeleteMapping("/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void remove(@PathVariable UUID courseId, @PathVariable UUID userId) {
        members.remove(currentUser.require().id(), courseId, userId);
    }
}
