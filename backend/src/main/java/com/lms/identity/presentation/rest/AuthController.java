package com.lms.identity.presentation.rest;

import com.lms.identity.application.usecase.GetProfileUseCase;
import com.lms.identity.application.usecase.LoginUseCase;
import com.lms.identity.contracts.CurrentUserProvider;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.lms.identity.application.usecase.CreateAccountUseCase;
import com.lms.identity.application.usecase.ProfileUseCases;
import org.springframework.web.bind.annotation.PutMapping;
import jakarta.validation.constraints.Email;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

import java.time.Instant;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/auth")
class AuthController {

    // Giới hạn độ dài để không phải băm chuỗi khổng lồ
    record LoginRequest(@NotBlank @Size(max = 254) String email, @NotBlank @Size(max = 128) String password) {}

    record LoginResponse(String accessToken, Instant expiresAt) {}

    record RegisterRequest(@NotBlank @Email @Size(max = 254) String email,
                           @NotBlank @Size(max = 200) String displayName,
                           @NotBlank @Size(min = 8, max = 128) String password) {}

    record CreatedResponse(UUID id) {}

    record RenameRequest(@NotBlank @Size(max = 200) String displayName) {}

    record PasswordRequest(@NotBlank @Size(max = 128) String currentPassword,
                           @NotBlank @Size(min = 8, max = 128) String newPassword) {}

    private final ProfileUseCases profiles;

    private final CreateAccountUseCase accounts;
    private final LoginUseCase login;
    private final GetProfileUseCase getProfile;
    private final CurrentUserProvider currentUser;

    AuthController(LoginUseCase login, GetProfileUseCase getProfile, CurrentUserProvider currentUser,
                   CreateAccountUseCase accounts, ProfileUseCases profiles) {
        this.profiles = profiles;
        this.accounts = accounts;
        this.login = login;
        this.getProfile = getProfile;
        this.currentUser = currentUser;
    }

    @PostMapping("/login")
    LoginResponse login(@Valid @RequestBody LoginRequest request) {
        var token = login.execute(new LoginUseCase.Command(request.email(), request.password()));
        return new LoginResponse(token.value(), token.expiresAt());
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    CreatedResponse register(@Valid @RequestBody RegisterRequest request) {
        return new CreatedResponse(accounts.register(new CreateAccountUseCase.Account(
                request.email(), request.displayName(), request.password())));
    }

    @PutMapping("/me")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void rename(@Valid @RequestBody RenameRequest request) {
        profiles.rename(currentUser.require().id(), request.displayName());
    }

    @PutMapping("/me/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void changePassword(@Valid @RequestBody PasswordRequest request) {
        profiles.changePassword(currentUser.require().id(), request.currentPassword(), request.newPassword());
    }

    @GetMapping("/me")
    GetProfileUseCase.Profile me() {
        return getProfile.execute(currentUser.require().id());
    }
}
