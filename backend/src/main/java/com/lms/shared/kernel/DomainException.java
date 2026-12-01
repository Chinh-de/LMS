package com.lms.shared.kernel;

/** Vi phạm quy tắc nghiệp vụ. {@code code} ổn định để client xử lý; tầng web đổi sang mã HTTP. */
public class DomainException extends RuntimeException {

    private final String code;

    public DomainException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String code() {
        return code;
    }
}
