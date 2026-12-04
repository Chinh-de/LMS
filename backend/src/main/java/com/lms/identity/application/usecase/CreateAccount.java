package com.lms.identity.application.usecase;

import java.util.UUID;

/** Hai đường tạo tài khoản: tự đăng ký (luôn là học viên) và quản trị viên tạo với vai trò bất kỳ. */
public interface CreateAccount {

    record Account(String email, String displayName, String password) {}

    UUID register(Account account);

    UUID createByAdmin(UUID actorId, Account account, AccountRole role);
}
