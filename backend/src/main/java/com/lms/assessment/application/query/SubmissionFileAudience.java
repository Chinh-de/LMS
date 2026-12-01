package com.lms.assessment.application.query;

import com.lms.assessment.application.port.AssignmentRepository;
import com.lms.media.contracts.MediaAudience;

import java.util.UUID;

/** Học viên xem lại được file mình đã nộp. Giảng viên và trợ giảng được phép qua module course. */
public class SubmissionFileAudience implements MediaAudience {

    private final AssignmentRepository assignments;

    public SubmissionFileAudience(AssignmentRepository assignments) {
        this.assignments = assignments;
    }

    @Override
    public boolean canWatch(UUID userId, UUID assetId, UUID owningCourseId) {
        return assignments.isInOwnSubmission(userId, assetId);
    }
}
