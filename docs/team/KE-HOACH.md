# Kế hoạch thêm module (04–10/12/2026)

Quy trình: `CONTRIBUTING.md` (người), `AGENTS.md` (agent). Contract: `docs/contracts/`. Quyết định: ADR-0013.

## Phân công
| Người | Module | Review chéo |
| --- | --- | --- |
| Định @Chinh-de | 6 module cũ, `shared`, hạ tầng, khung web | payment, promotion |
| Phúc @minucedev | payment | promotion |
| Huy @HuyTrieuNg | promotion | payment |
| Phong @LeTrungPhong | flashcard | review |
| Mirinda @NSM177 | review | flashcard |

## Không ai chờ ai
- Code 6 module cũ chạy được ngay. Contract của `payment` có sẵn kèm stub: mọi khóa miễn phí, không mã nào hợp lệ.
- Mỗi người chỉ sửa module của mình và `web/src/features/<module>/`. File chung duy nhất được thêm dòng:
  `web/src/app/routes.tsx`, `docs/contracts/`, Postman.
- Code đặt theo tầng (ADR-0015, `AGENTS.md`). Migration đặt tên `V<yyyyMMddHHmm>__<nghiệp vụ>_<việc>.sql`,
  bảng ở schema `public`, không tạo schema.
- Test tích hợp xuyên module do Định giữ.

Đặc tả từng module mới (luật, API, bảng, tiêu chí chấp nhận): `docs/modules/`. Route, menu, quyền, cấu hình và chỗ
cắm component đã chuẩn bị sẵn.

## Lịch
| Ngày | Mốc |
| --- | --- |
| 04/12 | Merge PR nền, tạo issue |
| 05–06/12 | Backend bốn module, thay stub |
| 07/12 | Web; nối learning với payment |
| 08/12 | Stripe test mode, AI soạn thẻ (tùy chọn) |
| 09/12 | Sửa lỗi, tài liệu; đóng băng code 18:00 |
| 10/12 | Tập vấn đáp |

Nếu trễ, cắt theo thứ tự: AI soạn thẻ -> Stripe (giữ cổng giả lập) -> promotion.

## Backlog (mỗi người một issue, tự tách PR nối tiếp)
| Người | Issue | Tiêu chí chấp nhận |
| --- | --- | --- |
| Phúc | payment: giá khóa, đơn hàng, cổng thanh toán | Đặt giá; tạo đơn; webhook sai chữ ký bị từ chối; webhook lặp chỉ ghi một lần; phát `PaymentSucceeded`; `CoursePurchases` thật; web mua và lịch sử đơn |
| Huy | promotion: mã giảm giá | Tạo, tắt mã; hạn và giới hạn lượt; `DiscountPolicy` thật; event lặp chỉ ghi một lượt; web quản lý mã |
| Mirinda | review: đánh giá khóa | Chỉ người đang học được đánh giá; mỗi người một đánh giá; admin ẩn; điểm trung bình; web ở trang giới thiệu khóa |
| Phong | flashcard: bộ thẻ và ôn ngắt quãng | Tạo bộ thẻ trong khóa; chỉ người học hoặc dạy được xem; thẻ đến hạn theo Leitner; web ôn thẻ |
| Định | core: sửa lỗi, tích hợp, demo | Test luồng áp mã -> thanh toán -> ghi danh; `main` xanh; kịch bản demo cập nhật |
