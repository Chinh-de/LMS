package com.lms.engagement.infrastructure.report;

import com.lms.engagement.application.port.ReportRenderer;
import com.lms.engagement.domain.CourseReport;
import com.lms.shared.infrastructure.pdf.PdfText;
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

/** A4 dọc: tổng quan, biểu đồ cột phân bố điểm, rồi bảng học viên nối qua nhiều trang. */
public class PdfReportRenderer implements ReportRenderer {

    private static final DateTimeFormatter TIME =
            DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy").withZone(ZoneId.of("Asia/Ho_Chi_Minh"));
    private static final float MARGIN = 50;
    private static final float LINE = 18;
    private static final float BAR_WIDTH = 260;

    @Override
    public String format() {
        return "pdf";
    }

    @Override
    public String contentType() {
        return "application/pdf";
    }

    @Override
    public byte[] render(CourseReport report) {
        try (var document = new PDDocument(); var output = new ByteArrayOutputStream()) {
            try (var writer = new Writer(document)) {
                writer.line(16, "Báo cáo khóa học: " + report.courseTitle());
                writer.line(10, "Lập lúc " + TIME.format(report.generatedAt()) + " (giờ Việt Nam)");
                writer.line(11, "Số học viên: " + report.studentCount());
                writer.line(11, "Đã hoàn thành: " + report.completedCount() + " ("
                        + report.completionRate() + "%)");
                writer.line(11, "Điểm trung bình: "
                        + (report.averageScore() == null ? "chưa có" : report.averageScore() + "%"));
                chart(writer, report);
                writer.line(13, "Danh sách học viên (tiến độ, điểm trung bình)");
                for (var row : report.rows()) {
                    writer.line(10, row.studentName() + " | " + row.email() + " | " + row.progressPercent()
                            + "% | " + (row.averageScore() == null ? "-" : row.averageScore() + "%"));
                }
            }
            document.save(output);
            return output.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void chart(Writer writer, CourseReport report) throws IOException {
        writer.line(13, "Phân bố điểm");
        int most = Math.max(1, report.scoreBands().stream().mapToInt(CourseReport.Band::students).max().orElse(1));
        for (var band : report.scoreBands()) {
            writer.bar(band.label(), band.students(), BAR_WIDTH * band.students() / most);
        }
    }

    /** Giữ vị trí viết và tự sang trang. */
    private static final class Writer implements AutoCloseable {

        private final PDDocument document;
        private final PDFont font;
        private PDPageContentStream content;
        private float y;

        Writer(PDDocument document) throws IOException {
            this.document = document;
            this.font = PdfText.vietnameseFont(document);
            newPage();
        }

        void line(float size, String text) throws IOException {
            advance();
            text(MARGIN, size, text);
        }

        void bar(String label, int value, float width) throws IOException {
            advance();
            text(MARGIN, 10, label);
            content.addRect(MARGIN + 80, y - 2, width, 11);
            content.fill();
            text(MARGIN + 88 + width, 10, String.valueOf(value));
        }

        private void advance() throws IOException {
            y -= LINE;
            if (y < MARGIN) {
                newPage();
                y -= LINE;
            }
        }

        private void text(float x, float size, String value) throws IOException {
            var printable = PdfText.printable(font, value);
            // Dòng quá rộng được thu nhỏ cho vừa trang
            float available = PDRectangle.A4.getWidth() - MARGIN - x;
            float fitted = Math.min(size, available * 1000 / Math.max(1, font.getStringWidth(printable)));
            content.beginText();
            content.setFont(font, fitted);
            content.newLineAtOffset(x, y);
            content.showText(printable);
            content.endText();
        }

        private void newPage() throws IOException {
            close();
            var page = new PDPage(PDRectangle.A4);
            document.addPage(page);
            content = new PDPageContentStream(document, page);
            y = PDRectangle.A4.getHeight() - MARGIN;
        }

        @Override
        public void close() throws IOException {
            if (content != null) {
                content.close();
                content = null;
            }
        }
    }
}
