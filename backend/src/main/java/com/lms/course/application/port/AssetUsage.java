package com.lms.course.application.port;

import java.util.Set;
import java.util.UUID;

public interface AssetUsage {

    Set<UUID> publishedCoursesUsing(UUID assetId);

    boolean isStaffOfACourseUsing(UUID userId, UUID assetId);
}
