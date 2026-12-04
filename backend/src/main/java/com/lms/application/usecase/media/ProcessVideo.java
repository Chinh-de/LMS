package com.lms.application.usecase.media;

/** Worker xử lý video đang chờ, mỗi lần một video. */
public interface ProcessVideo {

    /** @return false nếu không có việc */
    boolean processNext();
}
