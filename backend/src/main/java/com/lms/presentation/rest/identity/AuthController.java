package com.lms.presentation.rest.identity;

import com.lms.application.usecase.identity.GetProfile;
import com.lms.application.usecase.identity.Login;
import com.lms.application.usecase.identity.RefreshSession;
import com.lms.application.usecase.identity.AccountRole;
import com.lms.application.api.identity.CurrentUserProvider;
import com.lms.kernel.Permission;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.lms.application.usecase.identity.CreateAccount;
import com.lms.application.usecase.identity.ManageProfile;
import org.springframework.web.bind.annotation.PutMapping;
import jakarta.validation.constraints.Email;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

import java.time.Instant;
import java.util.Set;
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

    record ProfileResponse(UUID id, String email, String displayName, AccountRole role,
                           Set<Permission> permissions) {}

    record RenameRequest(@NotBlank @Size(max = 200) String displayName) {}

    record PasswordRequest(@NotBlank @Size(max = 128) String currentPassword,
                           @NotBlank @Size(min = 8, max = 128) String newPassword) {}

    private final ManageProfile profiles;

    private final CreateAccount accounts;
    private final Login login;
    private final RefreshSession refresh;
    private final GetProfile getProfile;
    private final CurrentUserProvider currentUser;

    AuthController(Login login, GetProfile getProfile, CurrentUserProvider currentUser,
                   CreateAccount accounts, ManageProfile profiles, RefreshSession refresh) {
        this.refresh = refresh;
        this.profiles = profiles;
        this.accounts = accounts;
        this.login = login;
        this.getProfile = getProfile;
        this.currentUser = currentUser;
    }

    @PostMapping("/login")
    LoginResponse login(@Valid @RequestBody LoginRequest request) {
        var token = login.execute(new Login.Command(request.email(), request.password()));
        return new LoginResponse(token.value(), token.expiresAt());
    }

    /** Cần token còn hạn; web gọi định kỳ để phiên không hết giữa lúc làm bài. */
    @PostMapping("/refresh")
    LoginResponse refresh(@AuthenticationPrincipal Jwt jwt) {
        // Token cấp trước khi có claim này thì coi lúc cấp là lúc đăng nhập
        var signedInAt = jwt.hasClaim("auth_time") ? Instant.ofEpochSecond(jwt.<Number>getClaim("auth_time").longValue())
                : jwt.getIssuedAt();
        var token = refresh.execute(currentUser.require().id(), signedInAt);
        return new LoginResponse(token.value(), token.expiresAt());
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    CreatedResponse register(@Valid @RequestBody RegisterRequest request) {
        return new CreatedResponse(accounts.register(new CreateAccount.Account(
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
    ProfileResponse me() {
        var profile = getProfile.execute(currentUser.require().id());
        return new ProfileResponse(profile.id(), profile.email(), profile.displayName(), profile.role(),
                profile.permissions());
    }
}
