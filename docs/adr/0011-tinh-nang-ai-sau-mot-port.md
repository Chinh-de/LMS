# ADR-0011: Tính năng AI sau một port, tắt mặc định

**Trạng thái:** chấp nhận (01/12/2026).

**Bối cảnh:** bốn tính năng cần mô hình ngôn ngữ: soạn câu hỏi nháp, tóm tắt bài đọc, nhận xét bài làm,
nhận xét số liệu lớp. Dịch vụ ở bên ngoài, tính phí theo lượt gọi, và nhận dữ liệu của người dùng.

**Quyết định:**

- Port `TextGenerator` trong `shared/application`. Phần chung (bật tắt, giới hạn lượt, bọc dữ liệu, đọc
  JSON) nằm ở `GuardedTextGenerator`; mỗi nhà cung cấp là một adapter `ModelClient`: Claude qua SDK Java
  chính thức, Gemini qua REST `generateContent`. Chọn bằng `LMS_AI_PROVIDER`, model bằng `LMS_AI_MODEL`
  (mặc định `claude-opus-5-5` và `gemini-3.1-flash-lite`). Đây là chỗ Adapter có hai cách làm thật.
  Mỗi use case tự viết yêu cầu của mình và tự kiểm quyền trước khi gọi.
- Chỉ bật khi đặt `LMS_AI_API_KEY`. Cố ý không đọc `ANTHROPIC_API_KEY` hay `GEMINI_API_KEY`.
- Không gửi tên, email, mã người dùng. Nhận xét bài làm không gửi đáp án đúng. Nhận xét báo cáo chỉ gửi
  số tổng hợp.
- Kết quả của AI không tự thay đổi dữ liệu. Câu hỏi nháp qua đúng quy tắc của `Question` và chỉ vào
  ngân hàng khi giảng viên bấm thêm.
- Giới hạn số lượt gọi mỗi người mỗi giờ. Không gọi trong transaction.

**Dữ liệu gửi đi:** nội dung bài đọc hoặc đoạn văn giảng viên dán vào; câu hỏi và câu trả lời của học
viên (câu trả lời tự do có thể chứa bất cứ điều gì học viên gõ); số liệu tổng hợp và không có tên.

**Hệ quả:** thêm nhà cung cấp chỉ viết adapter mới, use case không đổi. Gemini không thử lại tự động
(SDK Claude thử lại một lần). Dữ liệu đi tới nhà cung cấp được chọn, theo điều khoản của bên đó. Người dùng chờ trong lúc gọi (tối đa 90 giây, thử lại
một lần). Bộ đếm lượt nằm trong bộ nhớ nên mất khi khởi động lại và không dùng chung giữa nhiều bản API.
Kết quả có thể sai nên giao diện ghi rõ đây là nội dung do AI tạo. Chất lượng với mô hình thật chưa
được đánh giá; test tự động dùng máy chủ giả.
