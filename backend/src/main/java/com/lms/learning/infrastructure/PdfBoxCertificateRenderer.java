package com.lms.learning.infrastructure;

import com.lms.shared.infrastructure.pdf.PdfText;
import com.lms.learning.application.port.out.CertificateRenderer;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** Một mẫu cố định, khổ A4 ngang. */
public class PdfBoxCertificateRenderer implements CertificateRenderer {

    private static final DateTimeFormatter DATE =
            DateTimeFormatter.ofPattern("dd/MM/yyyy").withZone(ZoneId.of("Asia/Ho_Chi_Minh"));
    private static final PDRectangle SIZE =
            new PDRectangle(PDRectangle.A4.getHeight(), PDRectangle.A4.getWidth());
    private static final float TEXT_WIDTH = SIZE.getWidth() - 160;

    @Override
    public byte[] render(Certificate certificate) {
        try (var document = new PDDocument(); var output = new ByteArrayOutputStream()) {
            var font = PdfText.vietnameseFont(document);
            var page = new PDPage(SIZE);
            document.addPage(page);
            try (var content = new PDPageContentStream(document, page)) {
                content.setLineWidth(3);
                content.addRect(30, 30, SIZE.getWidth() - 60, SIZE.getHeight() - 60);
                content.stroke();
                float y = SIZE.getHeight() - 120;
                y = centered(content, font, 30, y, "CHỨNG CHỈ HOÀN THÀNH");
                y = centered(content, font, 14, y - 25, "Chứng nhận học viên");
                y = centered(content, font, 28, y - 10, certificate.studentName());
                y = centered(content, font, 14, y - 15, "đã hoàn thành khóa học");
                y = centered(content, font, 20, y - 10, certificate.courseTitle());
                centered(content, font, 14, y - 30,
                        "Ngày hoàn thành: " + DATE.format(certificate.completedAt()));
                centered(content, font, 10, 70, "Mã chứng chỉ: " + certificate.code());
            }
            document.save(output);
            return output.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Viết căn giữa, tự xuống dòng; trả về tung độ của dòng kế tiếp. */
    private static float centered(PDPageContentStream content, PDFont font, float size, float y, String text)
            throws IOException {
        for (var line : wrap(font, size, PdfText.printable(font, text))) {
            content.beginText();
            content.setFont(font, size);
            content.newLineAtOffset((SIZE.getWidth() - width(font, size, line)) / 2, y);
            content.showText(line);
            content.endText();
            y -= size * 1.4f;
        }
        return y;
    }

    private static List<String> wrap(PDFont font, float size, String text) throws IOException {
        var lines = new ArrayList<String>();
        var line = "";
        for (var word : text.split(" ")) {
            var candidate = line.isEmpty() ? word : line + " " + word;
            if (!line.isEmpty() && width(font, size, candidate) > TEXT_WIDTH) {
                lines.add(line);
                line = word;
            } else {
                line = candidate;
            }
        }
        lines.add(line);
        return lines;
    }

    private static float width(PDFont font, float size, String text) throws IOException {
        return font.getStringWidth(text) / 1000 * size;
    }
}
