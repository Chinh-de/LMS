package com.lms.identity;

import com.lms.identity.application.port.RolePermissionStore;
import com.lms.identity.application.query.RolePolicy;
import com.lms.identity.application.query.RoleOverviewQuery;
import com.lms.identity.application.usecase.ChangeRolePermissionUseCase;
import com.lms.identity.contracts.UserStatistics;
import com.lms.identity.application.usecase.ResetPasswordUseCase;
import com.lms.identity.application.usecase.ListUsersQuery;
import com.lms.identity.application.usecase.ProfileUseCases;
import com.lms.identity.application.usecase.CreateAccountUseCase;
import com.lms.identity.application.port.LoginAttempts;
import com.lms.identity.application.port.PasswordHasher;
import com.lms.identity.application.port.TokenIssuer;
import com.lms.identity.application.port.UserRepository;
import com.lms.identity.application.query.UserDirectoryQuery;
import com.lms.identity.application.usecase.GetProfileUseCase;
import com.lms.identity.application.usecase.LoginUseCase;
import com.lms.identity.application.usecase.UpdateUserUseCase;
import com.lms.shared.application.UnitOfWork;
import com.lms.shared.application.EventPublisher;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Nối use case (Java thuần) với adapter. */
@Configuration(proxyBeanMethods = false)
class IdentityConfig {

    @Bean
    LoginUseCase loginUseCase(UserRepository users, PasswordHasher hasher, TokenIssuer tokens,
                              LoginAttempts attempts) {
        return new LoginUseCase(users, hasher, tokens, attempts);
    }

    @Bean
    UserDirectoryQuery userDirectoryQuery(UserRepository users, RolePolicy policy) {
        return new UserDirectoryQuery(users, policy);
    }

    @Bean
    GetProfileUseCase getProfileUseCase(UserRepository users, RolePolicy policy) {
        return new GetProfileUseCase(users, policy);
    }

    @Bean
    UpdateUserUseCase updateUserUseCase(UserRepository users, UnitOfWork unitOfWork,
                                        EventPublisher publisher, Clock clock) {
        return new UpdateUserUseCase(users, unitOfWork, publisher, clock);
    }

    @Bean
    CreateAccountUseCase createAccountUseCase(UserRepository users, PasswordHasher hasher,
                                              UnitOfWork unitOfWork, EventPublisher publisher,
                                              Clock clock) {
        return new CreateAccountUseCase(users, hasher, unitOfWork, publisher, clock);
    }

    @Bean
    ProfileUseCases profileUseCases(UserRepository users, PasswordHasher hasher, LoginAttempts attempts,
                                    UnitOfWork unitOfWork) {
        return new ProfileUseCases(users, hasher, attempts, unitOfWork);
    }

    @Bean
    ResetPasswordUseCase resetPasswordUseCase(UserRepository users, PasswordHasher hasher, UnitOfWork unitOfWork,
                                              EventPublisher publisher, Clock clock) {
        return new ResetPasswordUseCase(users, hasher, unitOfWork, publisher, clock);
    }

    @Bean
    RolePolicy rolePolicy(RolePermissionStore store) {
        return new RolePolicy(store);
    }

    @Bean
    RoleOverviewQuery roleOverviewQuery(RolePolicy policy, UserStatistics statistics) {
        return new RoleOverviewQuery(policy, statistics);
    }

    @Bean
    ChangeRolePermissionUseCase changeRolePermissionUseCase(UserRepository users, RolePermissionStore store,
                                                            RolePolicy policy, UnitOfWork unitOfWork,
                                                            EventPublisher publisher, Clock clock) {
        return new ChangeRolePermissionUseCase(users, store, policy, unitOfWork, publisher, clock);
    }

    @Bean
    ListUsersQuery listUsersQuery(UserRepository users) {
        return new ListUsersQuery(users);
    }
}
