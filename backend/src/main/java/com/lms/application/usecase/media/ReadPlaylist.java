package com.lms.application.usecase.media;

/** Trình phát đọc playlist bằng token trong đường dẫn. */
public interface ReadPlaylist {

    /** {@code name} là tên playlist, không kèm đuôi {@code .m3u8}. */
    record Command(String token, String name) {}

    /** Trả về nội dung playlist với segment đã ký. */
    String execute(Command command);
}
