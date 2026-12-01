package com.lms.identity.contracts;

public interface CurrentUserProvider {

    /** Chỉ dùng trong request đã xác thực; ném lỗi nếu không có người dùng. */
    CurrentUser require();
}
