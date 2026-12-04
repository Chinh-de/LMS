package com.lms.identity.domain.user;

import com.lms.shared.kernel.DomainException;

import java.util.Locale;
import java.util.regex.Pattern;

/** Value object: luôn ở dạng chuẩn hóa nên so sánh không phân biệt hoa thường. */
public record Email(String value) {

    private static final Pattern FORMAT = Pattern.compile("[^@\\s]+@[^@\\s]+\\.[^@\\s]+");

    public Email {
        value = value == null ? "" : value.strip().toLowerCase(Locale.ROOT);
        if (!FORMAT.matcher(value).matches()) {
            throw new DomainException("invalid_email", "Email không hợp lệ");
        }
    }
}
