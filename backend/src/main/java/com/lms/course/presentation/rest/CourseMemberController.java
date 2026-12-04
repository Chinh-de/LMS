package com.lms.course.presentation.rest;

import com.lms.course.application.usecase.CourseMemberUseCases;
import com.lms.course.domain.MemberRole;
import com.lms.identity.contracts.CurrentUserProvider;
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

    record MemberRequest(@NotBlank String email, @NotNull MemberRole role) {}

    private final CourseMemberUseCases members;
    private final CurrentUserProvider currentUser;

    CourseMemberController(CourseMemberUseCases members, CurrentUserProvider currentUser) {
        this.members = members;
        this.currentUser = currentUser;
    }

    @GetMapping
    List<CourseMemberUseCases.MemberView> list(@PathVariable UUID courseId) {
        return members.list(currentUser.require().id(), courseId);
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
