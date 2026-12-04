package com.lms.application.port.identity;

public interface LoginAttempts {

    /**
     * Ghi nhận một lần thử và trả về số lần thử trong cửa sổ hiện tại. Phải nguyên tử,
     * để nhiều request đồng thời không cùng lọt qua giới hạn.
     */
    long register(String key);

    void reset(String key);
}
