# Đặc tả module payment
**Chủ:** Phúc (@minucedev). **Review chéo:** Huy (@HuyTrieuNg).

## Trách nhiệm
Giá khóa (VND), đơn hàng `PENDING` -> `PAID` | `FAILED` | `EXPIRED`, cổng thanh toán sau port `PaymentGateway`
(cổng giả lập trước, Stripe test mode sau), webhook có chữ ký, lịch sử đơn.

## Contract
| Contract | Loại | Bên dùng |
| --- | --- | --- |
| `CoursePurchases` | query | learning |
| `DiscountPolicy` | SPI, promotion cài đặt | payment |
| `PaymentSucceeded` | event | learning, promotion |

## Dùng của module khác
`CourseMembershipQuery` (ai được đặt giá), `CourseSummaryQuery`, `CurrentUserProvider`, `UserPermissions` (`COURSE_ENROLL`). "Người quản lý khóa" là `CourseMembershipQuery.roleOf`
trả `INSTRUCTOR`.

## Bất biến
- Chỉ tin webhook đã kiểm chữ ký; webhook đến nhiều lần chỉ ghi nhận một lần.
- Số tiền tính ở server. Đơn và `PaymentSucceeded` ghi cùng transaction.
- Cổng giả lập chỉ bật ở profile dev và demo. Khóa bí mật chỉ ở `.env`.

## Thứ tự làm
Giá khóa + `CoursePurchases` thật -> đơn hàng -> cổng giả lập + webhook -> web -> Stripe.

## Luật nghiệp vụ
1. Người quản lý khóa (quyền trong khóa `COURSE_MANAGE`) đặt giá, VND, số nguyên. 0 hoặc chưa đặt là miễn phí; giá
   khác 0 phải từ 10.000.
2. Chỉ người có `COURSE_ENROLL` mua; khóa chưa xuất bản, miễn phí hoặc đã mua thì không tạo đơn.
3. Một người chỉ có một đơn `PENDING` cho một khóa; gọi lại trả đơn cũ. Đổi mã giảm giá thì đơn cũ thành `EXPIRED`.
4. Đơn: `PENDING` -> `PAID` | `FAILED` | `EXPIRED` (quá 30 phút). Webhook báo thành công cho đơn `EXPIRED` vẫn ghi
   `PAID` vì tiền đã trả.
5. Giá cuối = giá khóa trừ `DiscountPolicy`; mã không hợp lệ thì từ chối tạo đơn. Giá cuối 0 thì đơn `PAID` ngay và
   vẫn phát `PaymentSucceeded` (`amountVnd=0`) để learning ghi danh, promotion ghi lượt dùng.
6. Webhook sai chữ ký bị từ chối; lặp lại không phát thêm `PaymentSucceeded`; sai số tiền thì không ghi `PAID`.

## API
| Method, đường dẫn | Ai | Vào | Ra |
| --- | --- | --- | --- |
| `GET /courses/{courseId}/price` | khách | | `{amountVnd}` |
| `PUT /courses/{courseId}/price` | quản lý khóa | `{amountVnd}` | `{amountVnd}` |
| `POST /orders` | học viên | `{courseId, couponCode?}` | `{order, checkoutUrl}` |
| `GET /orders/{id}` | chủ đơn | | `order` |
| `GET /orders/mine` | học viên | `page, size` | trang `order` |
| `POST /payments/fake/{orderId}` | chủ đơn, chỉ khi gateway là `fake` | `{success}` | `order` |
| `POST /payments/webhooks/{gateway}` | cổng | thân và header của cổng | 200, hoặc 400 khi sai chữ ký |

`order`: `{id, courseId, courseTitle, priceVnd, discountVnd, amountVnd, couponCode, status, createdAt}`.

## Dữ liệu
- `course_prices(course_id pk, amount_vnd, updated_at)`
- `orders(id pk, user_id, course_id, price_vnd, discount_vnd, amount_vnd, coupon_code, status, gateway, gateway_ref,
  created_at, paid_at, version)`; unique một phần `(user_id, course_id) where status = 'PENDING'`.

## Cổng thanh toán
Port `PaymentGateway` (tạo phiên, kiểm và đọc webhook). Cấu hình `lms.payment.*` đã khai báo. `fake`: không có trang riêng;
`checkoutUrl` là `{web-url}/checkout/{courseId}?orderId=`, `Checkout` hiện hai nút thành công, thất bại gọi
`POST /payments/fake/{orderId}`; backend tự ký HMAC và đi qua đúng luồng xử lý webhook. Không cần sửa bảo mật hay route. `stripe`: gọi HTTP bằng `RestClient`, không thêm thư viện; VND không nhân 100.
Gateway trống thì tạo đơn trả lỗi.

## Web
`Checkout` (`/checkout/:courseId`, ô mã giảm giá), `PaymentResult` (`/payments/result?orderId=`, hỏi lại khi còn
`PENDING`), `OrderHistory`, `CoursePrice` (giá, khách cũng thấy), `CourseAction` (khóa trả phí chưa mua thì thay nút đăng ký), `CoursePriceSetting`.

## Tiêu chí chấp nhận
- [ ] Mỗi luật 1-6 có test.
- [ ] `CoursePurchases` thật, xóa `PaymentStubs`.
- [ ] `PaymentSucceeded` ghi cùng transaction với đơn.
- [ ] Cổng giả không bật được khi gateway để trống.
- [ ] Cổng `stripe` không khởi động khi khóa webhook trống hoặc là `dev-webhook-secret`.
- [ ] Demo: đặt giá -> mua -> thành công và thất bại.

## Phần của learning (Định, đã cài đặt)
Khóa `requiresPayment` mà `hasPaid` sai thì từ chối tự đăng ký; nghe `PaymentSucceeded` để ghi danh, bỏ qua mã lớp.
Học viên đã đăng ký trước khi khóa có giá vẫn giữ quyền học.

## Quy ước chung
- Mỗi use case có input interface; không presenter (ADR-0014).
- API có tiền tố `/api/v1`, JSON camelCase; lỗi theo `ApiExceptionHandler`. Phân trang dùng `PageQuery`, `PageResult`.
- Code đặt theo tầng (ADR-0015): `domain/payment/`, `application/{usecase,query,port}/payment/`, `infrastructure/<loại>/payment/`, `presentation/rest/payment/`, bean trong `config/PaymentConfig.java`. Interface, DTO nghiệp vụ khác dùng ở `application/api/payment/`, event ở `application/event/payment/`.
- Bảng nằm trong schema `public`, migration `V<yyyyMMddHHmm>__payment_<việc>.sql`, không `create schema`. Được dùng FK tới bảng của nghiệp vụ khác.
- Quyền kiểm tra trong use case. Không có quyền thì `ForbiddenException`, không thấy thì `NotFoundException`.
- Web: code ở `web/src/features/payment/`, kiểu dữ liệu trong `features/payment/types.ts`, gọi API qua `shared/api/http.ts`.
