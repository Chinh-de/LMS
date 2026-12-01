# Xử lý media: không dùng Template Method

Chỉ video cần xử lý. Ảnh và PDF chỉ được kiểm tra lúc xác nhận upload rồi dùng ngay.
Không có khung chung với nhiều bước biến đổi khác nhau, nên một use case `ProcessVideoUseCase` là đủ.
Xét lại khi có loại file thứ hai cần xử lý theo cùng các bước.
