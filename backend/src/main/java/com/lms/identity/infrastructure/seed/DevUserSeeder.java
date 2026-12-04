package com.lms.identity.infrastructure.seed;

import com.lms.identity.application.port.PasswordHasher;
import com.lms.identity.application.port.UserRepository;
import com.lms.identity.domain.user.Email;
import com.lms.identity.domain.user.SystemRole;
import com.lms.identity.domain.user.User;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.UUID;

/** Tài khoản mẫu cho môi trường phát triển. Vai trò trong khóa được gán khi tạo khóa. */
@Component
@Profile("dev")
class DevUserSeeder implements ApplicationRunner {

    private final UserRepository users;
    private final PasswordHasher hasher;
    private final String password;

    DevUserSeeder(UserRepository users, PasswordHasher hasher,
                  @Value("${lms.dev.seed-password}") String password) {
        this.users = users;
        this.hasher = hasher;
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        seed("admin@lms.test", "Quản trị viên", SystemRole.ADMIN);
        seed("giangvien@lms.test", "Giảng viên mẫu", SystemRole.INSTRUCTOR);
        seed("trogiang@lms.test", "Trợ giảng mẫu", SystemRole.STUDENT);
        seed("hocvien@lms.test", "Học viên mẫu", SystemRole.STUDENT);
    }

    private void seed(String address, String name, SystemRole role) {
        var email = new Email(address);
        if (users.findByEmail(email).isEmpty()) {
            users.save(User.register(UUID.randomUUID(), email, name, hasher.hash(password), role));
        }
    }
}
