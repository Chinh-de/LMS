# Strategy: định dạng báo cáo (và vì sao không dùng Abstract Factory)

**Vấn đề:** cùng một báo cáo khóa học phải xuất ra PDF hoặc Excel theo lựa chọn lúc chạy.

**Cài đặt:** port `ReportRenderer` với `PdfReportRenderer`, `ExcelReportRenderer`. `CourseReportQuery` chọn theo
mã định dạng. Thêm định dạng là thêm một class.

**Không dùng Abstract Factory:** không có họ sản phẩm (tiêu đề, bảng, biểu đồ) được tạo riêng rồi ghép lại;
mỗi renderer dựng trọn file bằng thư viện của nó, nên không có nguy cơ trộn thành phần hai định dạng.

**Bằng chứng:** `CourseReport` là dữ liệu thuần, hai renderer đọc cùng một đầu vào.
