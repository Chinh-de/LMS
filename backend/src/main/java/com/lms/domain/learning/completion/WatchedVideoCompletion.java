package com.lms.domain.learning.completion;

import com.lms.kernel.DomainException;

/** Video chỉ hoàn thành khi xem đủ tỉ lệ, do {@code Enrollment.recordWatch} quyết định. */
class WatchedVideoCompletion implements LessonCompletionRule {

    @Override
    public void requireSelfCompletable() {
        throw new DomainException("video_not_watched", "Hãy xem đủ video để hoàn thành bài này");
    }

    @Override
    public boolean tracksWatching() {
        return true;
    }
}
