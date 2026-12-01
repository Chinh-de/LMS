# Strategy: cách chấm bài kiểm tra

**Vấn đề:** giảng viên chọn cho từng bài kiểm tra một trong hai cách chấm: đúng hết mới được điểm, hoặc chấm theo phần cho câu nhiều đáp án. Thuật toán đổi theo cấu hình lúc chạy.

**Cài đặt:** `assessment/domain/ScoringStrategy` với `AllOrNothingScoring` và `PartialCreditScoring`; enum `ScoringMode` là lựa chọn lưu trong bài kiểm tra. `Attempt.submit` chỉ biết interface.

**Vì sao không dùng `if`:** hai thuật toán có phần chuẩn hóa và công thức riêng, test độc lập được; thêm cách chấm là thêm một class và một hằng, không sửa `Attempt`.

**Không áp dụng cho:** cách lấy điểm cuối (cao nhất, lần gần nhất, trung bình) chỉ vài dòng mỗi cách nên là `switch` trong enum `GradePolicy`. Quy tắc dữ liệu của từng loại câu nằm trong enum `QuestionType`.
