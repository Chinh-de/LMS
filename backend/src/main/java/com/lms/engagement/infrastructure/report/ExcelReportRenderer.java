package com.lms.engagement.infrastructure.report;

import com.lms.engagement.application.port.ReportRenderer;
import com.lms.engagement.domain.CourseReport;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xddf.usermodel.chart.AxisPosition;
import org.apache.poi.xddf.usermodel.chart.BarDirection;
import org.apache.poi.xddf.usermodel.chart.ChartTypes;
import org.apache.poi.xddf.usermodel.chart.XDDFBarChartData;
import org.apache.poi.xddf.usermodel.chart.XDDFDataSourcesFactory;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;

/** Trang tổng quan có biểu đồ cột gốc của Excel, trang học viên là bảng dữ liệu. */
public class ExcelReportRenderer implements ReportRenderer {

    @Override
    public String format() {
        return "xlsx";
    }

    @Override
    public String contentType() {
        return "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
    }

    @Override
    public byte[] render(CourseReport report) {
        try (var workbook = new XSSFWorkbook(); var output = new ByteArrayOutputStream()) {
            summary(workbook.createSheet("Tổng quan"), report);
            students(workbook.createSheet("Học viên"), report);
            workbook.write(output);
            return output.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void summary(XSSFSheet sheet, CourseReport report) {
        cells(sheet.createRow(0), "Khóa học", report.courseTitle());
        cells(sheet.createRow(1), "Số học viên", report.studentCount());
        cells(sheet.createRow(2), "Tỉ lệ hoàn thành (%)", report.completionRate());
        cells(sheet.createRow(3), "Điểm trung bình (%)", report.averageScore());
        int first = 6;
        cells(sheet.createRow(first - 1), "Khoảng điểm", "Số học viên");
        for (int i = 0; i < report.scoreBands().size(); i++) {
            var band = report.scoreBands().get(i);
            cells(sheet.createRow(first + i), band.label(), band.students());
        }
        sheet.setColumnWidth(0, 28 * 256);
        sheet.setColumnWidth(1, 20 * 256);

        var drawing = sheet.createDrawingPatriarch();
        var chart = drawing.createChart(drawing.createAnchor(0, 0, 0, 0, 3, 1, 11, 18));
        chart.setTitleText("Phân bố điểm");
        chart.setTitleOverlay(false);
        var categories = chart.createCategoryAxis(AxisPosition.BOTTOM);
        var values = chart.createValueAxis(AxisPosition.LEFT);
        int last = first + report.scoreBands().size() - 1;
        var data = (XDDFBarChartData) chart.createData(ChartTypes.BAR, categories, values);
        data.setBarDirection(BarDirection.COL);
        data.addSeries(
                        XDDFDataSourcesFactory.fromStringCellRange(sheet, new CellRangeAddress(first, last, 0, 0)),
                        XDDFDataSourcesFactory.fromNumericCellRange(sheet, new CellRangeAddress(first, last, 1, 1)))
                .setTitle("Số học viên", null);
        chart.plot(data);
    }

    private static void students(XSSFSheet sheet, CourseReport report) {
        cells(sheet.createRow(0), "Họ tên", "Email", "Tiến độ (%)", "Hoàn thành", "Điểm trung bình (%)");
        int index = 1;
        for (var row : report.rows()) {
            cells(sheet.createRow(index++), row.studentName(), row.email(), row.progressPercent(),
                    row.completed() ? "Có" : "Chưa", row.averageScore());
        }
        int[] widths = {30, 34, 14, 14, 22};
        for (int column = 0; column < widths.length; column++) {
            sheet.setColumnWidth(column, widths[column] * 256);
        }
    }

    /** Chữ luôn được ghi là chữ, không bao giờ thành công thức; null để ô trống. */
    private static void cells(Row row, Object... values) {
        for (int column = 0; column < values.length; column++) {
            var cell = row.createCell(column);
            if (values[column] instanceof Number number) {
                cell.setCellValue(number.doubleValue());
            } else if (values[column] != null) {
                cell.setCellValue(values[column].toString());
            }
        }
    }
}
