# Module identity

**Chủ:** Phúc (@minucedev). **Review chéo:** Mirinda (@NSM177). Schema: `identity`.

## Trách nhiệm
Tài khoản, đăng ký, đăng nhập JWT (30 phút), vai trò hệ thống và quyền (ADR-0009, ADR-0012), khóa/mở tài khoản,
đặt lại và đổi mật khẩu, hồ sơ. Trạng thái tài khoản và dấu mật khẩu đọc từ CSDL mỗi request: đổi mật khẩu hay
khóa tài khoản làm token cũ mất hiệu lực ngay.

## Contract (đóng băng)
| Contract | Loại | Bên dùng |
| --- | --- | --- |
| `CurrentUserProvider`, `CurrentUser` | query | mọi module |
| `UserDirectory`, `UserSummary` | query | course, learning, assessment, engagement |
| `UserPermissions` | query | course, learning, engagement |
| `UserStatistics` | query | engagement |
| `AccountCreatedByAdmin`, `AccountRoleChanged`, `AccountLockChanged`, `AccountPasswordReset`, `RolePermissionChanged` | event | engagement (nhật ký) |

## Bất biến
- Tự đăng ký luôn tạo `STUDENT`; vai trò khác chỉ admin cấp.
- Email duy nhất, so sánh không phân biệt hoa thường.
- Không trả mật khẩu băm ra ngoài module.
- Admin không tự khóa hoặc tự hạ vai trò của chính mình.

## Thứ tự làm
Đăng ký + đăng nhập + bộ lọc JWT + `/auth/me` → `CurrentUserProvider` thật → admin (lọc, khóa, đổi vai trò,
đặt lại mật khẩu) → chỉnh quyền vai trò → hồ sơ, đổi mật khẩu.

REST và JSON giữ như Postman (`/api/v1/auth/*`, `/api/v1/admin/users/*`, `/api/v1/admin/roles/*`).
Tham chiếu: `git ls-tree -r --name-only reference-v1 -- backend/src/main/java/com/lms/identity`.
