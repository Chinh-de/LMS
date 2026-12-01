# ADR-0006: Event tin cậy

**Trạng thái:** chấp nhận (01/12/2026)

**Bối cảnh:** event giữ trong bộ nhớ sẽ mất khi tiến trình dừng.

**Quyết định:** Event Publication Registry của Spring Modulith ghi publication cùng transaction với dữ liệu. Worker gửi lại publication chưa hoàn tất mỗi 30 giây; publication treo quá 5 phút bị đánh dấu lỗi. Consumer ghi `(event_id, consumer)` cùng transaction với hiệu ứng.

**Phương án khác:** tự viết outbox và BullMQ/broker (thêm hạ tầng).

**Hệ quả:** giao ít nhất một lần, không bảo đảm đúng một lần với tác dụng ngoài CSDL như email; không bảo đảm thứ tự; bảng publication và processed_events cần được dọn định kỳ (chưa làm).
