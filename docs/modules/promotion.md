# Đặc tả module promotion
**Chủ:** Huy (@HuyTrieuNg). **Review chéo:** Phúc (@minucedev).

## Trách nhiệm
Mã giảm giá theo phần trăm hoặc số tiền, hạn dùng, giới hạn lượt, phạm vi theo khóa; ghi lượt đã dùng.

## Contract
Cài đặt `application.api.payment.DiscountPolicy`; nghe `application.event.payment.PaymentSucceeded`. Không có contract riêng.
Khi payment chưa phát event, test bằng event tự tạo.

## Bất biến
- Mức giảm không vượt giá. Một đơn chỉ ghi một lượt dùng, kể cả khi event đến nhiều lần.
- Lượt dùng ghi sau khi thanh toán xong, nên giới hạn lượt có thể bị vượt khi nhiều đơn cùng chờ trả. Chấp nhận
  ở bản này.

## Thứ tự làm
Quản lý mã -> `DiscountPolicy` thật (xóa `PromotionStubs`) -> nghe `PaymentSucceeded` -> web.

Quyền: `UserPermissions.allows(userId, PROMOTION_MANAGE)`, người dùng hiện tại lấy qua `CurrentUserProvider`.

## Luật nghiệp vụ
1. Người có `PROMOTION_MANAGE` tạo và tắt mã. Mã 4-20 ký tự chữ và số, không phân biệt hoa thường, không trùng.
2. Giảm theo `PERCENT` (1-100) hoặc `AMOUNT` (VND > 0). Mức giảm không vượt giá; phần trăm làm tròn xuống.
3. Có thời gian bắt đầu, kết thúc; tổng lượt tối đa (trống là không giới hạn); phạm vi một khóa hoặc mọi khóa.
4. Mỗi người dùng một mã nhiều nhất một lần.
5. Lượt dùng ghi khi nhận `PaymentSucceeded` có `couponCode`; một `orderId` chỉ ghi một lượt.

## API
| Method, đường dẫn | Ai | Vào | Ra |
| --- | --- | --- | --- |
| `GET /coupons` | `PROMOTION_MANAGE` | `page, size` | trang `coupon` |
| `POST /coupons` | `PROMOTION_MANAGE` | `{code, type, value, startsAt, endsAt, maxUses?, courseId?}` | `coupon` |
| `POST /coupons/{id}/disable` | `PROMOTION_MANAGE` | | `coupon` |

`coupon`: các trường trên cùng `id, active, used`. Học viên không gọi API của promotion; payment hỏi qua `DiscountPolicy`.

## Dữ liệu
- `coupons(id pk, code unique, type, value, starts_at, ends_at, max_uses, course_id, active, version)`
- `redemptions(order_id pk, coupon_id, user_id, course_id, redeemed_at)`

## Web
`CouponAdmin` (`/admin/coupons`).

## Tiêu chí chấp nhận
- [ ] Mỗi luật 1-5 có test; `DiscountPolicy` trả rỗng cho mã tắt, ngoài hạn, hết lượt, sai khóa, đã dùng.
- [ ] Xóa `PromotionStubs`.
- [ ] Event giao hai lần chỉ ghi một lượt.

## Giới hạn chấp nhận
Đơn cũ trả muộn sau khi đơn mới đã trả có thể ghi lượt thứ hai cho cùng người và mã; vẫn ghi, không đặt unique
`(coupon_id, user_id)` để event không bị lặp mãi.
Nhiều đơn đang chờ cùng một mã có thể vượt giới hạn lượt.

## Quy ước chung
- Mỗi use case có input interface; không presenter (ADR-0014).
- API có tiền tố `/api/v1`, JSON camelCase; lỗi theo `ApiExceptionHandler`. Phân trang dùng `PageQuery`, `PageResult`.
- Code đặt theo tầng (ADR-0015): `domain/promotion/`, `application/{usecase,query,port}/promotion/`, `infrastructure/<loại>/promotion/`, `presentation/rest/promotion/`, bean trong `config/PromotionConfig.java`. Interface, DTO nghiệp vụ khác dùng ở `application/api/promotion/`, event ở `application/event/promotion/`.
- Bảng nằm trong schema `public`, migration `V<yyyyMMddHHmm>__promotion_<việc>.sql`, không `create schema`. Được dùng FK tới bảng của nghiệp vụ khác.
- Quyền kiểm tra trong use case. Không có quyền thì `ForbiddenException`, không thấy thì `NotFoundException`.
- Web: code ở `web/src/features/promotion/`, kiểu dữ liệu trong `features/promotion/types.ts`, gọi API qua `shared/api/http.ts`.
