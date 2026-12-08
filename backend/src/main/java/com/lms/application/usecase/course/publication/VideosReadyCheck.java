package com.lms.application.usecase.course.publication;

import com.lms.application.api.media.MediaReadiness;
import com.lms.domain.course.Course;
import com.lms.domain.course.content.LessonTypes;
import com.lms.kernel.DomainException;

/**
 * Video tải lên phải chuyển mã xong. Lúc gắn vào bài, video đang chuyển mã vẫn được nhận để giảng viên
 * soạn tiếp, nên kiểm tra lại ở đây; nếu không, học viên mở bài chỉ thấy lỗi.
 */
public class VideosReadyCheck extends PublicationCheck {

    private final LessonTypes lessonTypes;
    private final MediaReadiness media;

    public VideosReadyCheck(LessonTypes lessonTypes, MediaReadiness media) {
        this.lessonTypes = lessonTypes;
        this.media = media;
    }

    @Override
    protected void verify(Course course) {
        for (var lesson : course.activeLessons()) {
            var asset = lessonTypes.assetOf(lesson.content());
            if (asset.isPresent() && asset.get().video() && !media.isReady(asset.get().assetId())) {
                throw new DomainException("video_not_ready", "Video của bài \"" + lesson.title()
                        + "\" đang chuyển mã hoặc chuyển mã lỗi, hãy đợi hoặc tải lại");
            }
        }
    }
}
