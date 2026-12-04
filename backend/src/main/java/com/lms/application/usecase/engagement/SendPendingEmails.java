package com.lms.application.usecase.engagement;

/** Gửi các email đang chờ. */
public interface SendPendingEmails {

    /** Trả về số email đã gửi được. */
    int execute();
}
