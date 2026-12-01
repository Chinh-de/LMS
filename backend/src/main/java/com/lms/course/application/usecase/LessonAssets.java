package com.lms.course.application.usecase;

import com.lms.course.application.port.CourseRepository;
import com.lms.course.domain.Attachment;
import com.lms.course.domain.Course;
import com.lms.course.domain.MemberRole;
import com.lms.course.domain.content.LessonContent;
import com.lms.media.contracts.MediaAssetQuery;
import com.lms.shared.kernel.DomainException;

import java.util.List;
import java.util.UUID;

/**
 * Gắn file vào bài học cấp quyền xem cho người học, nên người gắn phải làm giảng viên của khóa
 * đang sở hữu file. Nếu không, ai biết mã file cũng lấy được nội dung của người khác.
 */
public class LessonAssets {

    private final CourseRepository courses;
    private final MediaAssetQuery assets;

    public LessonAssets(CourseRepository courses, MediaAssetQuery assets) {
        this.courses = courses;
        this.assets = assets;
    }

    void requireUsable(UUID actorId, Course course, LessonContent content) {
        var assetId = content.data().get("assetId");
        if (assetId != null) {
            require(actorId, course, UUID.fromString(assetId), content.type().equals("VIDEO"));
        }
    }

    void requireUsable(UUID actorId, Course course, List<Attachment> attachments) {
        attachments.forEach(attachment -> require(actorId, course, attachment.assetId(), false));
    }

    private void require(UUID actorId, Course course, UUID assetId, boolean video) {
        var usable = assets.find(assetId)
                .filter(asset -> asset.usable() && asset.video() == video)
                .filter(asset -> asset.courseId().equals(course.id())
                        || courses.findById(asset.courseId())
                        .flatMap(owner -> owner.roleOf(actorId))
                        .filter(role -> role == MemberRole.INSTRUCTOR)
                        .isPresent())
                .isPresent();
        if (!usable) {
            // Cùng một lỗi cho "không có" và "không có quyền", để không dò được mã file
            throw new DomainException("asset_not_usable", "Không dùng được file này cho bài học");
        }
    }
}
