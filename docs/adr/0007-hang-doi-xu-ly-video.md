# ADR-0007: Hàng đợi xử lý video trên PostgreSQL

**Trạng thái:** chấp nhận (01/12/2026). Thay cho JobRunr ghi trong đặc tả.

**Bối cảnh:** trạng thái video đã nằm ở bảng `media.assets`; chỉ có một loại việc nền nặng.

**Quyết định:** worker nhận việc bằng `update … for update skip locked`, giữ việc theo thời hạn (lease 2 giờ,
dài hơn thời hạn chuyển mã 90 phút), tối đa 3 lần thử, chờ 1 phút giữa hai lần. Video hết lượt mà
worker chết được đánh dấu `FAILED`.

**Phương án khác:** JobRunr (thêm thư viện và bảng, phải đồng bộ trạng thái job với trạng thái asset);
Redis và broker (thêm thành phần, cần outbox để không lệch với CSDL).

**Hệ quả:** tự viết và test phần nhận việc; không có trang theo dõi job; worker hỏi CSDL mỗi 5 giây.
Worker chết giữa chừng thì video chờ tới hết lease mới được nhận lại.
