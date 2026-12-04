package com.lms.learning.application.port.in;

/** Học viên tự đăng ký một khóa. */
public interface EnrollInputBoundary {

    void execute(EnrollRequestData input, EnrollOutputBoundary output);
}
