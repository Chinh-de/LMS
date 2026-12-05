package com.lms.application.usecase.course.publication;

import com.lms.domain.course.Course;

/**
 * Một mắt xích trong chuỗi điều kiện trước khi công khai khóa (Chain of Responsibility).
 * Xem docs/patterns/publication-chain.md. Mắt xích không đạt thì ném lỗi và chuỗi dừng ở đó.
 */
public abstract class PublicationCheck {

    private PublicationCheck next;

    /** Nối {@code check} vào cuối chuỗi và trả về đầu chuỗi, để viết {@code a.then(b).then(c)}. */
    public PublicationCheck then(PublicationCheck check) {
        if (next == null) {
            next = check;
        } else {
            next.then(check);
        }
        return this;
    }

    public final void check(Course course) {
        verify(course);
        if (next != null) {
            next.check(course);
        }
    }

    protected abstract void verify(Course course);
}
