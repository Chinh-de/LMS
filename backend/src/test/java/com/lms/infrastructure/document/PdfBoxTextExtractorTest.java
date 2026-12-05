package com.lms.infrastructure.document;

import com.lms.application.port.learning.CertificateRenderer;
import com.lms.infrastructure.document.media.PdfBoxTextExtractor;
import com.lms.infrastructure.learning.PdfBoxCertificateRenderer;
import com.lms.kernel.DomainException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PdfBoxTextExtractorTest {

    private final PdfBoxTextExtractor extractor = new PdfBoxTextExtractor();

    @Test
    void readsVietnameseTextFromAPdf(@TempDir Path dir) throws Exception {
        // Dùng chứng chỉ có sẵn để có một PDF nhúng font tiếng Việt
        var pdf = new PdfBoxCertificateRenderer().render(new CertificateRenderer.Certificate(
                UUID.randomUUID(), "Nguyễn Văn Á", "Mẫu thiết kế Strategy", Instant.now()));
        var file = Files.write(dir.resolve("a.pdf"), pdf);

        assertThat(extractor.extractText(file)).contains("Mẫu thiết kế Strategy");
    }

    @Test
    void aBrokenFileIsReportedAsUnreadable(@TempDir Path dir) throws Exception {
        var file = Files.writeString(dir.resolve("b.pdf"), "%PDF-1.7 hỏng");

        assertThatThrownBy(() -> extractor.extractText(file))
                .isInstanceOfSatisfying(DomainException.class,
                        e -> assertThat(e.code()).isEqualTo("document_unreadable"));
    }
}
