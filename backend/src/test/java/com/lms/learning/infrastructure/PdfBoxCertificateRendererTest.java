package com.lms.learning.infrastructure;

import com.lms.learning.application.port.out.CertificateRenderer.Certificate;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class PdfBoxCertificateRendererTest {

    private final PdfBoxCertificateRenderer renderer = new PdfBoxCertificateRenderer();

    private String textOf(String student, String course) throws Exception {
        var pdf = renderer.render(new Certificate(UUID.randomUUID(), student, course,
                // 20:00 UTC là ngày hôm sau theo giờ Việt Nam
                Instant.parse("2026-12-01T20:00:00Z")));
        try (var document = Loader.loadPDF(pdf)) {
            assertThat(document.getNumberOfPages()).isEqualTo(1);
            return new PDFTextStripper().getText(document);
        }
    }

    @Test
    void keepsVietnameseDiacriticsAndUsesTheVietnamDate() throws Exception {
        var text = textOf("Nguyễn Thị Ánh Tuyết", "Kiến trúc phần mềm: Đặc tả và thiết kế");

        assertThat(text).contains("Nguyễn Thị Ánh Tuyết", "Kiến trúc phần mềm", "02/12/2026");
    }

    @Test
    void veryLongTitlesAndUnsupportedCharactersStillRender() throws Exception {
        var text = textOf("Lê Văn A 漢", "Một khóa học có tiêu đề rất dài ".repeat(8).strip());

        assertThat(text).contains("Lê Văn A ?");
    }
}
