package com.lms.identity;

import com.lms.identity.application.port.PasswordHasher;
import com.lms.identity.application.port.TokenIssuer;
import com.lms.identity.application.port.UserRepository;
import com.lms.identity.application.usecase.AssignRoleUseCase;
import com.lms.identity.application.usecase.ChangeUserStatusUseCase;
import com.lms.identity.application.usecase.GetProfileUseCase;
import com.lms.identity.application.usecase.LoginUseCase;
import com.lms.shared.application.UnitOfWork;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Nối use case (Java thuần) với adapter. */
@Configuration(proxyBeanMethods = false)
class IdentityConfig {

    @Bean
    LoginUseCase loginUseCase(UserRepository users, PasswordHasher hasher, TokenIssuer tokens) {
        return new LoginUseCase(users, hasher, tokens);
    }

    @Bean
    GetProfileUseCase getProfileUseCase(UserRepository users) {
        return new GetProfileUseCase(users);
    }

    @Bean
    ChangeUserStatusUseCase changeUserStatusUseCase(UserRepository users, UnitOfWork unitOfWork) {
        return new ChangeUserStatusUseCase(users, unitOfWork);
    }

    @Bean
    AssignRoleUseCase assignRoleUseCase(UserRepository users, UnitOfWork unitOfWork) {
        return new AssignRoleUseCase(users, unitOfWork);
    }
}
