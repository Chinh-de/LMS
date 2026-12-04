package com.lms.presentation.rest.learning;

import com.lms.application.api.identity.CurrentUserProvider;
import com.lms.application.query.learning.DownloadCertificate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
class CertificateController {

    private final DownloadCertificate certificates;
    private final CurrentUserProvider currentUser;

    CertificateController(DownloadCertificate certificates, CurrentUserProvider currentUser) {
        this.certificates = certificates;
        this.currentUser = currentUser;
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
