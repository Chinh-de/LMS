package com.lms.application.query.learning;

import java.util.UUID;

/** Tải chứng chỉ PDF của một lượt học đã hoàn thành. */
public interface DownloadCertificate {

    byte[] execute(UUID studentId, UUID enrollmentId);
}
