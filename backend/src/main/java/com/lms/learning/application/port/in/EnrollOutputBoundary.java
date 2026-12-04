package com.lms.learning.application.port.in;

/** Bên gọi cài đặt để nhận kết quả đăng ký. */
public interface EnrollOutputBoundary {

    void present(EnrollResponseData result);
}
