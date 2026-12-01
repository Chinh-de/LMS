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

import java.time.Instant;

@RestController
@RequestMapping("/api/v1/auth")
class AuthController {

    // Giới hạn độ dài để không phải băm chuỗi khổng lồ
    record LoginRequest(@NotBlank @Size(max = 254) String email, @NotBlank @Size(max = 128) String password) {}

    record LoginResponse(String accessToken, Instant expiresAt) {}

    private final LoginUseCase login;
    private final GetProfileUseCase getProfile;
    private final CurrentUserProvider currentUser;

    AuthController(LoginUseCase login, GetProfileUseCase getProfile, CurrentUserProvider currentUser) {
        this.login = login;
        this.getProfile = getProfile;
        this.currentUser = currentUser;
    }

    @PostMapping("/login")
    LoginResponse login(@Valid @RequestBody LoginRequest request) {
        var token = login.execute(new LoginUseCase.Command(request.email(), request.password()));
        return new LoginResponse(token.value(), token.expiresAt());
    }

    @GetMapping("/me")
    GetProfileUseCase.Profile me() {
        return getProfile.execute(currentUser.require().id());
    }
}
