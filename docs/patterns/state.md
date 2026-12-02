# State: không dùng

Lượt làm bài chỉ có hai trạng thái, suy ra từ `submittedAt`; việc học khóa suy ra từ `completedAt` và `withdrawnAt`.
Số phép chuyển ít và được chặn ngay trong aggregate, nên mỗi trạng thái một class là thừa. Xét lại khi thêm bước
duyệt hoặc phúc khảo. Bằng chứng: `AttemptTest`.
