# Strategy: định dạng báo cáo

## Vấn đề
Cùng một báo cáo khóa học phải xuất ra PDF hoặc Excel theo lựa chọn của giảng viên.

## Vai trò
| Vai trò GoF | Trong dự án |
| --- | --- |
| Strategy | `ReportRenderer` |
| ConcreteStrategy | `PdfReportRenderer`, `ExcelReportRenderer` |
| Context | `CourseReportQuery.export` |

## Mã

### 1. Giao diện
`backend/src/main/java/com/lms/application/port/engagement/ReportRenderer.java`

```java
/** Một định dạng xuất báo cáo. Thêm định dạng: thêm một cài đặt. */
public interface ReportRenderer {

    /** Giá trị của tham số {@code format}, cũng là phần mở rộng của file. */
    String format();

    String contentType();

    byte[] render(CourseReport report);
}
```

### 2. Một cài đặt
`backend/src/main/java/com/lms/infrastructure/report/engagement/ExcelReportRenderer.java`

```java
@Override
public String format() {
    return "xlsx";
}
```

`backend/src/main/java/com/lms/infrastructure/report/engagement/ExcelReportRenderer.java`

```java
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
```

(phần dựng bảng và biểu đồ xem trong file)

### 3. Chọn theo yêu cầu
`backend/src/main/java/com/lms/application/usecase/engagement/CourseReportQuery.java`

```java
@Override
public Export export(UUID actorId, UUID courseId, String format) {
    var renderer = renderers.stream().filter(r -> r.format().equals(format)).findFirst()
            .orElseThrow(() -> new DomainException("unsupported_format",
                    "Chỉ xuất được pdf hoặc xlsx"));
    return new Export("bao-cao." + renderer.format(), renderer.contentType(),
            renderer.render(build(actorId, courseId)));
}
```

## Lợi ích
Thêm định dạng là thêm một class; use case không có `if` theo định dạng.
