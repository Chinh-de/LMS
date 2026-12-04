package com.lms.it.engagement;

import com.lms.application.port.engagement.ReportRenderer;
import com.lms.domain.engagement.CourseReport;
import com.lms.infrastructure.report.engagement.ExcelReportRenderer;
import com.lms.infrastructure.report.engagement.PdfReportRenderer;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

class CourseReportTest {

    private static CourseReport.Row row(String name, boolean completed, Integer score) {
        return new CourseReport.Row(name, "a@lms.test", completed ? 100 : 40, completed, score);
    }

    private static CourseReport report(List<CourseReport.Row> rows) {
        return CourseReport.of("Kiến trúc phần mềm", Instant.parse("2026-12-01T00:00:00Z"), rows);
    }

    @Test
    void summarisesCompletionAndScoresOverGradedStudentsOnly() {
        var summary = report(List.of(row("A", true, 90), row("B", false, 49), row("C", false, null)));

        assertThat(summary.studentCount()).isEqualTo(3);
        assertThat(summary.completionRate()).isEqualTo(33);
        assertThat(summary.averageScore()).isEqualTo(69);
        assertThat(summary.scoreBands()).extracting(CourseReport.Band::students).containsExactly(1, 0, 0, 1);
    }

    @Test
    void anEmptyCourseHasNoAverage() {
        var summary = report(List.of());

        assertThat(summary.completionRate()).isZero();
        assertThat(summary.averageScore()).isNull();
    }

    @Test
    void thePdfListsEveryStudentAcrossPages() throws Exception {
        var rows = new ArrayList<>(IntStream.range(0, 80)
                .mapToObj(i -> row("Học viên số " + i, false, 50)).toList());
        ReportRenderer renderer = new PdfReportRenderer();

        try (var document = Loader.loadPDF(renderer.render(report(rows)))) {
            var text = new PDFTextStripper().getText(document);
            assertThat(document.getNumberOfPages()).isGreaterThan(1);
            assertThat(text).contains("Kiến trúc phần mềm", "Phân bố điểm", "Học viên số 0",
                    "Học viên số 79");
        }
    }

    @Test
    void theExcelFileHasTheDataAChartAndNoFormulasFromUserInput() throws Exception {
        var bytes = new ExcelReportRenderer().render(report(List.of(row("=1+1", true, 90))));

        try (var workbook = new XSSFWorkbook(new ByteArrayInputStream(bytes))) {
            var students = workbook.getSheet("Học viên");
            assertThat(students.getRow(1).getCell(0).getCellType()).isEqualTo(CellType.STRING);
            assertThat(students.getRow(1).getCell(0).getStringCellValue()).isEqualTo("=1+1");
            assertThat(students.getRow(1).getCell(4).getNumericCellValue()).isEqualTo(90);
            assertThat(workbook.getSheet("Tổng quan").getDrawingPatriarch().getCharts()).hasSize(1);
        }
    }
}
