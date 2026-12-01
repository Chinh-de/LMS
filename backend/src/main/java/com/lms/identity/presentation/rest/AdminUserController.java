package com.lms.identity.presentation.rest;

import com.lms.identity.application.usecase.AssignRoleUseCase;
import com.lms.identity.application.usecase.ChangeUserStatusUseCase;
import com.lms.identity.contracts.CurrentUserProvider;
import com.lms.identity.domain.user.SystemRole;
import com.lms.identity.domain.user.UserStatus;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/users")
class AdminUserController {

    record UpdateUserRequest(UserStatus status, SystemRole role) {}

    private final ChangeUserStatusUseCase changeStatus;
    private final AssignRoleUseCase assignRole;
    private final CurrentUserProvider currentUser;

    AdminUserController(ChangeUserStatusUseCase changeStatus, AssignRoleUseCase assignRole,
                        CurrentUserProvider currentUser) {
        this.changeStatus = changeStatus;
        this.assignRole = assignRole;
        this.currentUser = currentUser;
    }

    @PatchMapping("/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void update(@PathVariable UUID userId, @RequestBody UpdateUserRequest request) {
        var actorId = currentUser.require().id();
        if (request.status() != null) {
            changeStatus.execute(new ChangeUserStatusUseCase.Command(actorId, userId, request.status()));
        }
        if (request.role() != null) {
            assignRole.execute(new AssignRoleUseCase.Command(actorId, userId, request.role()));
        }
    }
}
