# Adapter: nhà cung cấp AI

**Vấn đề:** Claude và Gemini khác nhau về định dạng yêu cầu, cách gửi khóa, cách báo bị chặn hay bị cắt.
Use case chỉ cần "đưa chỉ dẫn và dữ liệu, nhận văn bản hoặc đối tượng JSON".

**Cách làm:** `ModelClient` là giao diện đích; `ClaudeClient` (bọc SDK Java) và `GeminiClient` (bọc REST)
là hai adapter. Cả hai đổi lỗi về cùng ba mã `ai_refused`, `ai_incomplete`, `ai_failed`.
`GuardedTextGenerator` cài port `TextGenerator` và giữ phần chung. `AiConfig` chọn adapter theo
`LMS_AI_PROVIDER`.

**Vì sao dùng ở đây:** có hai cách làm thật đang chạy được, và thêm bên thứ ba không đụng vào module
nghiệp vụ.

**Đã cân nhắc và bỏ:** Factory Method hay Abstract Factory cho việc chọn nhà cung cấp. Chỉ có hai lựa
chọn và mỗi lựa chọn tạo một đối tượng, nên một `enum` kèm `switch` là đủ.
