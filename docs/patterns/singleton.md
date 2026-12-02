# Singleton: không tự viết

Cần một cấu hình dùng chung thì đã có bean phạm vi singleton của Spring: một thể hiện trong mỗi container,
tiêm qua constructor nên test thay được. Không viết `getInstance()`. Lưu ý khi vấn đáp: `api` và `worker` là hai
tiến trình nên mỗi bên một thể hiện.
