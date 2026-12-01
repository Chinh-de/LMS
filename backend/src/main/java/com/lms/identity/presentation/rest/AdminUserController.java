package com.lms.identity.presentation.rest;

import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.GetMapping;
import com.lms.shared.kernel.PageResult;
import com.lms.shared.kernel.PageQuery;
import com.lms.identity.application.usecase.ListUsersQuery;
import com.lms.identity.application.usecase.UpdateUserUseCase;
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

    private final UpdateUserUseCase updateUser;
    private final CurrentUserProvider currentUser;
    private final ListUsersQuery listUsers;

    AdminUserController(UpdateUserUseCase updateUser, CurrentUserProvider currentUser,
                        ListUsersQuery listUsers) {
        this.listUsers = listUsers;
        this.updateUser = updateUser;
        this.currentUser = currentUser;
    }

    @GetMapping
    PageResult<ListUsersQuery.Item> list(@RequestParam(defaultValue = "0") int page,
                                         @RequestParam(defaultValue = "20") int size) {
        return listUsers.execute(new PageQuery(page, size));
    }

    @PatchMapping("/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void update(@PathVariable UUID userId, @RequestBody UpdateUserRequest request) {
        updateUser.execute(new UpdateUserUseCase.Command(
                currentUser.require().id(), userId, request.status(), request.role()));
    }
}
