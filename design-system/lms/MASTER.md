# Design system LMS

Nguồn sự thật cho giao diện. Phong cách tham chiếu: https://www.uupm.cc/demo/educational-platform (người dùng chọn ngày 01/12/2026), điều chỉnh theo `design-taste-frontend` để không mang dáng giao diện do AI sinh. Rà theo `ui-ux-pro-max` khi làm từng màn hình.

**Design read:** nền tảng học cho sinh viên và giảng viên Việt Nam; thân thiện, rõ ràng, kiểu "clay" viền đậm. Dial: VARIANCE 4, MOTION 3, DENSITY 5.

## Lấy từ trang mẫu

- Nền trắng và kem ấm; chữ xanh than đậm.
- Viền đậm 3px, bóng cứng lệch xuống phải, bo góc lớn.
- Nút "ấn xuống": hover thì bóng ngắn lại và nút dịch theo.
- Mảng màu pastel đào và xanh trời; một màu hành động xanh lá.
- Tiêu đề font tròn, thân bài Nunito.

## Chỗ cố ý làm khác

| Trang mẫu | Dự án | Lý do |
| --- | --- | --- |
| Emoji và ô icon bay trang trí | Không emoji; icon Phosphor chỉ khi mang nghĩa | Yêu cầu của người dùng; dấu hiệu giao diện AI |
| Nhãn dạng viên thuốc trên mỗi mục | Bỏ, chỉ dùng tiêu đề | Tối đa 1 eyebrow cho 3 mục |
| Chữ tiêu đề chuyển màu, blob | Chữ một màu, không blob | Dấu hiệu giao diện AI |
| Số liệu "10K+", "2M+", lời chứng thực, huy hiệu "AI-Powered" | Không bịa; chỉ hiện dữ liệu thật | Trung thực |
| Thêm tím nhạt và bạc hà | Bỏ | Giữ một accent, đào và xanh trời chỉ làm nền |
| Font tiêu đề Fredoka | Baloo 2 | Google Fonts không cung cấp subset tiếng Việt cho Fredoka (đã kiểm tra 01/12/2026) |
| Chữ trắng trên nút `#22c55e` | Chữ `#2d3748` trên `#22c55e` | Trắng chỉ đạt 2,28:1; chữ đậm đạt 5,26:1 |
| Viền `#e2e8f0` | Viền input `#64748b` | `#e2e8f0` chỉ đạt 1,23:1, không thấy ranh giới ô nhập |

## Màu

Giá trị nằm ở `web/src/shared/styles/tokens.css`; component không viết mã hex.

| Token (tên theo shadcn) | Giá trị | Dùng cho |
| --- | --- | --- |
| `background` / `muted`, `accent` | `#ffffff` / `#fff9f5` | Nền trang; nền vùng và nền hover |
| `foreground` / `muted-foreground` | `#2d3748` / `#556275` | Chữ chính, chữ phụ |
| `primary` / `primary-foreground` | `#22c55e` / `#2d3748` | Hành động chính (màu nhấn duy nhất; `accent` của shadcn chỉ là nền hover) |
| `link` | `#15803d` | Liên kết, chữ xanh trên nền sáng (5,02:1) |
| `secondary`, `tint-peach` | `#add8e6`, `#fdbcb4` | Chỉ làm nền khối |
| `border-strong` / `border` / `input` | `#2d3748` / `#e2e8f0` / `#64748b` | Viền đậm, đường chia, viền ô nhập |
| `destructive` | `#b91c1c` | Lỗi, xóa (chữ trắng) |

Component dùng **shadcn/ui** (nền Radix) trong `web/src/shared/ui/`, style bằng Tailwind v4. Thêm component bằng `pnpm dlx shadcn@4.23.1 add <tên>`, sau đó chỉnh theo tài liệu này; không để nguyên giao diện mặc định. `Button`: `default`, `secondary` là kiểu Clay; `outline`, `ghost` là kiểu Gọn. `Card`: `variant="clay" | "compact"`.

Trạng thái (đúng, sai, đang khóa) luôn có chữ hoặc icon kèm theo, không chỉ dựa vào màu.

## Nền và khung (cập nhật theo góp ý ngày 01/12/2026: sinh động và đồng bộ hơn)

- **Nền toàn trang:** giấy kẻ ô trên màu kem (`--grid-line` mỗi 28px, `--grid-line-strong` mỗi 112px). Chữ không nằm trực tiếp trên nền kẻ, trừ nhãn rất ngắn.
- **Utility dùng chung** (`shared/styles/index.css`): `surface` (khung nội dung: viền 2px đậm, bóng cứng 3px, nền đặc), `banner` (băng tiêu đề xanh trời có sọc), `stripes` (dải sọc chéo đào và xanh trời, chỉ trang trí, đặt `aria-hidden`).
- Không tự viết viền, bóng riêng cho khung ngoài cùng. Khung lồng bên trong `surface` dùng viền mảnh `border-border` để không rối.

| Mức | Ở đâu | Kiểu |
| --- | --- | --- |
| **Clay** | Trang giới thiệu, đăng nhập, thẻ khóa học, nút chính, băng tiêu đề | Viền 3px, bóng cứng 4–6px, bo 16–24px, có dải sọc |
| **Surface** | Bảng, form, trang học, danh sách | Viền 2px, bóng cứng 3px, bo 16px |

## Chữ

Baloo 2 (600, 700) cho tiêu đề; Nunito (400, 600, 700) cho thân bài; tự host qua `@fontsource`. Thân bài 16px, line-height 1.6, dòng tối đa 65ch. Không dùng Baloo 2 cho đoạn văn.

## Chuyển động và truy cập

- Chuyển tiếp 150–200ms, chỉ `transform`, `opacity`, `box-shadow`; tắt khi `prefers-reduced-motion`.
- Focus: vòng 3px màu `foreground`, cách 2px.
- Vùng chạm tối thiểu 44px. Kiểm tra ở 375, 768, 1024, 1440px.
- Chỉ có light mode trong MVP.

## Nội dung

Tiếng Việt, câu ngắn, nói đúng chức năng. Không emoji, không dấu gạch dài, không khẩu hiệu quảng cáo rỗng.
