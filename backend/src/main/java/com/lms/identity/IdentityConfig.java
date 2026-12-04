package com.lms.identity;

import com.lms.identity.application.port.RolePermissionStore;
import com.lms.identity.application.query.RolePolicy;
import com.lms.identity.application.query.RoleOverviewQuery;
import com.lms.identity.application.query.ViewRoleOverview;
import com.lms.identity.application.usecase.ChangeRolePermissionUseCase;
import com.lms.identity.application.usecase.ChangeRolePermission;
import com.lms.identity.contracts.UserStatistics;
import com.lms.identity.application.usecase.ResetPasswordUseCase;
import com.lms.identity.application.usecase.ResetPassword;
import com.lms.identity.application.usecase.ListUsersQuery;
import com.lms.identity.application.usecase.ListUsers;
import com.lms.identity.application.usecase.ProfileUseCases;
import com.lms.identity.application.usecase.ManageProfile;
import com.lms.identity.application.usecase.CreateAccountUseCase;
import com.lms.identity.application.usecase.CreateAccount;
import com.lms.identity.application.port.LoginAttempts;
import com.lms.identity.application.port.PasswordHasher;
import com.lms.identity.application.port.TokenIssuer;
import com.lms.identity.application.port.UserRepository;
import com.lms.identity.application.query.UserDirectoryQuery;
import com.lms.identity.application.usecase.GetProfileUseCase;
import com.lms.identity.application.usecase.GetProfile;
import com.lms.identity.application.usecase.LoginUseCase;
import com.lms.identity.application.usecase.Login;
import com.lms.identity.application.usecase.UpdateUserUseCase;
import com.lms.identity.application.usecase.UpdateUser;
import com.lms.shared.application.UnitOfWork;
import com.lms.shared.application.EventPublisher;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Nối use case (Java thuần) với adapter. */
@Configuration(proxyBeanMethods = false)
class IdentityConfig {

    @Bean
    Login loginUseCase(UserRepository users, PasswordHasher hasher, TokenIssuer tokens,
                       LoginAttempts attempts) {
        return new LoginUseCase(users, hasher, tokens, attempts);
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
