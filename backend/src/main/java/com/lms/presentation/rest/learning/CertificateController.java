package com.lms.presentation.rest.learning;

import com.lms.application.api.identity.CurrentUserProvider;
import com.lms.application.query.learning.DownloadCertificate;
import com.lms.application.query.learning.VerifyCertificate;
import com.lms.kernel.NotFoundException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.UUID;

@RestController
class CertificateController {

    record VerificationResponse(String studentName, String courseTitle, Instant completedAt) {}

    private final DownloadCertificate certificates;
    private final VerifyCertificate verification;
    private final CurrentUserProvider currentUser;

    CertificateController(DownloadCertificate certificates, VerifyCertificate verification,
                          CurrentUserProvider currentUser) {
        this.certificates = certificates;
        this.verification = verification;
        this.currentUser = currentUser;
    }

    /** Không cần đăng nhập: mã chứng chỉ khó đoán và chỉ lộ tên người học, tên khóa, ngày hoàn thành. */
    @GetMapping("/api/v1/certificates/{code}")
    VerificationResponse verify(@PathVariable UUID code) {
        return verification.verify(code)
                .map(r -> new VerificationResponse(r.studentName(), r.courseTitle(), r.completedAt()))
                .orElseThrow(() -> new NotFoundException("certificate_not_found", "Không tìm thấy chứng chỉ với mã này"));
    }

    @GetMapping("/api/v1/enrollments/{enrollmentId}/certificate")
    ResponseEntity<byte[]> download(@PathVariable UUID enrollmentId) {
        var pdf = certificates.execute(currentUser.require().id(), enrollmentId);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"chung-chi.pdf\"")
                .body(pdf);
    }
}
