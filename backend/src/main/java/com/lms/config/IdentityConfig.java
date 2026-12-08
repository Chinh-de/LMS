package com.lms.config;

import com.lms.application.port.identity.RolePermissionStore;
import com.lms.application.query.identity.RolePolicy;
import com.lms.application.query.identity.RoleOverviewQuery;
import com.lms.application.query.identity.ViewRoleOverview;
import com.lms.application.usecase.identity.ChangeRolePermissionUseCase;
import com.lms.application.usecase.identity.ChangeRolePermission;
import com.lms.application.api.identity.UserStatistics;
import com.lms.application.usecase.identity.ResetPasswordUseCase;
import com.lms.application.usecase.identity.ResetPassword;
import com.lms.application.usecase.identity.ListUsersQuery;
import com.lms.application.usecase.identity.ListUsers;
import com.lms.application.usecase.identity.ProfileUseCases;
import com.lms.application.usecase.identity.ManageProfile;
import com.lms.application.usecase.identity.CreateAccountUseCase;
import com.lms.application.usecase.identity.CreateAccount;
import com.lms.application.port.identity.LoginAttempts;
import com.lms.application.port.identity.PasswordHasher;
import com.lms.application.port.identity.TokenIssuer;
import com.lms.application.port.identity.UserRepository;
import com.lms.application.query.identity.UserDirectoryQuery;
import com.lms.application.usecase.identity.GetProfileUseCase;
import com.lms.application.usecase.identity.GetProfile;
import com.lms.application.usecase.identity.LoginUseCase;
import com.lms.application.usecase.identity.RefreshSession;
import com.lms.application.usecase.identity.RefreshSessionUseCase;
import com.lms.application.usecase.identity.Login;
import com.lms.application.usecase.identity.UpdateUserUseCase;
import com.lms.application.usecase.identity.UpdateUser;
import com.lms.application.shared.UnitOfWork;
import com.lms.application.shared.EventPublisher;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Nối use case (Java thuần) với adapter. */
@Configuration(proxyBeanMethods = false)
class IdentityConfig {

    @Bean
    RefreshSession refreshSession(UserRepository users, TokenIssuer tokens, Clock clock) {
        return new RefreshSessionUseCase(users, tokens, clock);
    }

    @Bean
    Login loginUseCase(UserRepository users, PasswordHasher hasher, TokenIssuer tokens,
                       LoginAttempts attempts, Clock clock) {
        return new LoginUseCase(users, hasher, tokens, attempts, clock);
    }

    @Bean
    UserDirectoryQuery userDirectoryQuery(UserRepository users, RolePolicy policy) {
        return new UserDirectoryQuery(users, policy);
    }

    @Bean
    GetProfile getProfileUseCase(UserRepository users, RolePolicy policy) {
        return new GetProfileUseCase(users, policy);
    }

    @Bean
    UpdateUser updateUserUseCase(UserRepository users, UnitOfWork unitOfWork,
                                 EventPublisher publisher, Clock clock) {
        return new UpdateUserUseCase(users, unitOfWork, publisher, clock);
    }

    @Bean
    CreateAccount createAccountUseCase(UserRepository users, PasswordHasher hasher,
                                       UnitOfWork unitOfWork, EventPublisher publisher,
                                       Clock clock) {
        return new CreateAccountUseCase(users, hasher, unitOfWork, publisher, clock);
    }

    @Bean
    ManageProfile profileUseCases(UserRepository users, PasswordHasher hasher, LoginAttempts attempts,
                                  UnitOfWork unitOfWork) {
        return new ProfileUseCases(users, hasher, attempts, unitOfWork);
    }

    @Bean
    ResetPassword resetPasswordUseCase(UserRepository users, PasswordHasher hasher, UnitOfWork unitOfWork,
                                       EventPublisher publisher, Clock clock) {
        return new ResetPasswordUseCase(users, hasher, unitOfWork, publisher, clock);
    }

    @Bean
    RolePolicy rolePolicy(RolePermissionStore store) {
        return new RolePolicy(store);
    }

    @Bean
    ViewRoleOverview roleOverviewQuery(RolePolicy policy, UserStatistics statistics) {
        return new RoleOverviewQuery(policy, statistics);
    }

    @Bean
    ChangeRolePermission changeRolePermissionUseCase(UserRepository users, RolePermissionStore store,
                                                     RolePolicy policy, UnitOfWork unitOfWork,
                                                     EventPublisher publisher, Clock clock) {
        return new ChangeRolePermissionUseCase(users, store, policy, unitOfWork, publisher, clock);
    }

    @Bean
    ListUsers listUsersQuery(UserRepository users) {
        return new ListUsersQuery(users);
    }
}
