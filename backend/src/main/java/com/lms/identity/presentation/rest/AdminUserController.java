package com.lms.identity.presentation.rest;

import com.lms.identity.application.usecase.ResetPasswordUseCase;
import org.springframework.web.bind.annotation.PutMapping;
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

import com.lms.identity.application.usecase.CreateAccountUseCase;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.PostMapping;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/users")
class AdminUserController {

    record UpdateUserRequest(UserStatus status, SystemRole role) {}

    record CreateUserRequest(@NotBlank @Email @Size(max = 254) String email,
                             @NotBlank @Size(max = 200) String displayName,
                             @NotBlank @Size(min = 8, max = 128) String password,
                             @NotNull SystemRole role) {}

    record CreatedResponse(UUID id) {}

    record ResetPasswordRequest(@NotBlank @Size(min = 8, max = 128) String password) {}


    private final CreateAccountUseCase accounts;
    private final ResetPasswordUseCase resetPassword;
    private final UpdateUserUseCase updateUser;
    private final CurrentUserProvider currentUser;
    private final ListUsersQuery listUsers;

    AdminUserController(UpdateUserUseCase updateUser, CurrentUserProvider currentUser,
                        ListUsersQuery listUsers, CreateAccountUseCase accounts,
                        ResetPasswordUseCase resetPassword) {
        this.resetPassword = resetPassword;
        this.accounts = accounts;
        this.listUsers = listUsers;
        this.updateUser = updateUser;
        this.currentUser = currentUser;
    }

    @GetMapping
    PageResult<ListUsersQuery.Item> list(@RequestParam(required = false) String q,
                                         @RequestParam(required = false) SystemRole role,
                                         @RequestParam(required = false) UserStatus status,
                                         @RequestParam(defaultValue = "0") int page,
                                         @RequestParam(defaultValue = "20") int size) {
        return listUsers.execute(q, role, status, new PageQuery(page, size));
    }

    @PutMapping("/{userId}/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void resetPassword(@PathVariable UUID userId, @Valid @RequestBody ResetPasswordRequest request) {
        resetPassword.execute(currentUser.require().id(), userId, request.password());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    CreatedResponse create(@Valid @RequestBody CreateUserRequest request) {
        var account = new CreateAccountUseCase.Account(
                request.email(), request.displayName(), request.password());
        return new CreatedResponse(accounts.createByAdmin(currentUser.require().id(), account, request.role()));
    }

    @PatchMapping("/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void update(@PathVariable UUID userId, @RequestBody UpdateUserRequest request) {
        updateUser.execute(new UpdateUserUseCase.Command(
                currentUser.require().id(), userId, request.status(), request.role()));
    }
}
