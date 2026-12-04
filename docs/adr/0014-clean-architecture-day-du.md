# ADR-0014: Clean Architecture đầy đủ trong mỗi module

**Trạng thái:** chấp nhận (04/12/2026), bổ sung ADR-0002

## Bối cảnh
Sau ADR-0002, phụ thuộc đã hướng vào trong nhưng controller gọi thẳng class use case (có chỗ gọi thẳng port) và trả
kiểu của tầng trong ra JSON. Các tầng khó nhận ra khi đọc code. Bốn module mới chưa viết code.

## Quyết định
Vẫn chia module. Mỗi chức năng theo sơ đồ input boundary, interactor, output boundary, presenter:

    application/port/in/      <Việc>InputBoundary, <Việc>OutputBoundary, <Việc>RequestData, <Việc>ResponseData
    application/port/out/     repository và các cổng ra ngoài
    application/usecase/      <Việc>Interactor
    presentation/controller/  controller
    presentation/request/     thân request
    presentation/presenter/   <Việc>Presenter, tạo mới cho từng request
    presentation/response/    <Việc>ViewModel

- Việc không trả dữ liệu chỉ có input boundary.
- Chức năng đọc cũng theo khuôn này.
- Controller không dùng `domain` và `application/port/out`.
- Listener và bộ hẹn giờ là đầu vào, nằm ở `presentation`, gọi qua input boundary.
- Cài đặt contract hoặc SPI cho module khác nằm ở `application/provider/`; interface trong `contracts/` đóng vai
  input boundary, không thêm boundary thứ hai.
- Phần dùng chung giữa các interactor (như `Admission`) là class package-private trong `application/usecase/`.
- `contracts/`, URL và JSON không đổi.

Bốn module mới áp dụng từ đầu. Sáu module cũ chuyển dần; mẫu đầu tiên là đăng ký khóa học trong `learning`.

## Phương án khác
Chỉ sửa chỗ controller gọi thẳng port; đổi tên thư mục mà không thêm boundary. Cả hai ít file hơn nhưng không thể
hiện đủ sơ đồ.

## Hệ quả
- Nhiều file nhỏ hơn cho mỗi chức năng; interface chỉ có một cài đặt là chấp nhận được ở boundary.
- Trong lúc chuyển, sáu module cũ có cả hai kiểu. ArchUnit chỉ kiểm phần đã chuyển (`*Interactor`,
  `presentation/controller`).
