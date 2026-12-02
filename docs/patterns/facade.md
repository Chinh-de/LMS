# Facade: không dùng

Upload là các use case riêng theo từng yêu cầu của client (bắt đầu, xác nhận, thử lại); controller mỗi lần chỉ
gọi một use case. Không có thao tác nào buộc bên gọi phối hợp ba thành phần theo thứ tự.
