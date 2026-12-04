# ADR-0013: Thêm payment, promotion, review, flashcard thành module riêng

Trạng thái: đề xuất, 04/12/2026.

## Bối cảnh
Hệ thống 6 module đã chạy đủ. Nhóm muốn sản phẩm gần web thật hơn và mỗi thành viên làm được một phần độc lập.

## Quyết định
- Giữ code `reference-v1`, thêm bốn module, mỗi module một schema và một chủ.
- Chiều phụ thuộc: `promotion -> payment -> course`; `learning -> payment`; `review`, `flashcard -> learning, course`.
- payment hỏi giảm giá qua SPI `DiscountPolicy` do chính nó khai báo, để promotion nghe được `PaymentSucceeded`
  mà không tạo vòng.

## Hệ quả
- Module mới làm song song với stub. learning phải thêm phần nối với payment.
- Lượt dùng mã ghi sau thanh toán nên giới hạn lượt có thể bị vượt khi nhiều đơn cùng chờ.
- Đặc tả được mở rộng: thanh toán không còn nằm trong mục "Không làm".
