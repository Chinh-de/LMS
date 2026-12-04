package com.lms.identity.presentation.rest;

import com.lms.identity.application.usecase.ResetPassword;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.GetMapping;
import com.lms.shared.kernel.PageResult;
import com.lms.shared.kernel.PageQuery;
import com.lms.identity.application.usecase.ListUsers;
import com.lms.identity.application.usecase.UpdateUser;
import com.lms.identity.contracts.CurrentUserProvider;
import com.lms.identity.application.usecase.AccountRole;
import com.lms.identity.application.usecase.AccountStatus;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.lms.identity.application.usecase.CreateAccount;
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

    record UpdateUserRequest(AccountStatus status, AccountRole role) {}

    record CreateUserRequest(@NotBlank @Email @Size(max = 254) String email,
                             @NotBlank @Size(max = 200) String displayName,
                             @NotBlank @Size(min = 8, max = 128) String password,
                             @NotNull AccountRole role) {}

    record CreatedResponse(UUID id) {}

    record ResetPasswordRequest(@NotBlank @Size(min = 8, max = 128) String password) {}

    record UserResponse(UUID id, String email, String displayName, AccountRole role, AccountStatus status) {}

    private final CreateAccount accounts;
    private final ResetPassword resetPassword;
    private final UpdateUser updateUser;
    private final CurrentUserProvider currentUser;
    private final ListUsers listUsers;

    AdminUserController(UpdateUser updateUser, CurrentUserProvider currentUser,
                        ListUsers listUsers, CreateAccount accounts,
                        ResetPassword resetPassword) {
        this.resetPassword = resetPassword;
        this.accounts = accounts;
        this.listUsers = listUsers;
        this.updateUser = updateUser;
        this.currentUser = currentUser;
    }

    @GetMapping
    PageResult<UserResponse> list(@RequestParam(required = false) String q,
                                  @RequestParam(required = false) AccountRole role,
                                  @RequestParam(required = false) AccountStatus status,
                                  @RequestParam(defaultValue = "0") int page,
                                  @RequestParam(defaultValue = "20") int size) {
        var found = listUsers.execute(q, role, status, new PageQuery(page, size));
        return new PageResult<>(found.items().stream()
                .map(u -> new UserResponse(u.id(), u.email(), u.displayName(), u.role(), u.status()))
                .toList(), found.page(), found.size(), found.total());
    }

    @PutMapping("/{userId}/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void resetPassword(@PathVariable UUID userId, @Valid @RequestBody ResetPasswordRequest request) {
        resetPassword.execute(currentUser.require().id(), userId, request.password());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    CreatedResponse create(@Valid @RequestBody CreateUserRequest request) {
        var account = new CreateAccount.Account(
                request.email(), request.displayName(), request.password());
        return new CreatedResponse(accounts.createByAdmin(currentUser.require().id(), account, request.role()));
    }

    @PatchMapping("/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void update(@PathVariable UUID userId, @RequestBody UpdateUserRequest request) {
        updateUser.execute(new UpdateUser.Command(
                currentUser.require().id(), userId, request.status(), request.role()));
    }
}
