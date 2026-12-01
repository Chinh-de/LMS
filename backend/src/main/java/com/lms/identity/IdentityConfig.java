package com.lms.identity;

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
    UserDirectoryQuery userDirectoryQuery(UserRepository users) {
        return new UserDirectoryQuery(users);
    }

    @Bean
    GetProfileUseCase getProfileUseCase(UserRepository users) {
        return new GetProfileUseCase(users);
    }

    @Bean
    UpdateUserUseCase updateUserUseCase(UserRepository users, UnitOfWork unitOfWork) {
        return new UpdateUserUseCase(users, unitOfWork);
    }

    @Bean
    CreateAccountUseCase createAccountUseCase(UserRepository users, PasswordHasher hasher,
                                              UnitOfWork unitOfWork) {
        return new CreateAccountUseCase(users, hasher, unitOfWork);
    }

    @Bean
    ProfileUseCases profileUseCases(UserRepository users, PasswordHasher hasher, LoginAttempts attempts,
                                    UnitOfWork unitOfWork) {
        return new ProfileUseCases(users, hasher, attempts, unitOfWork);
    }

    @Bean
    ListUsersQuery listUsersQuery(UserRepository users) {
        return new ListUsersQuery(users);
    }
}
