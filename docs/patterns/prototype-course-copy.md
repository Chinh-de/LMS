# Prototype (dạng đơn giản): nhân bản khóa học

**Vấn đề:** mở lại khóa cho học kỳ mới cần chép cả cây chương, bài, giới thiệu nhưng đổi ID, không chép thành
viên, mã lớp và mục đã xóa.

**Cài đặt:** đối tượng tự sao chép: `Course.copy(newId, ownerId)`. Chỉ aggregate biết trường nào được chép.

**Khác GoF đầy đủ:** không có interface `Prototype` và không có cây lớp con, vì chỉ có một loại đối tượng.

**Bằng chứng:** `CourseCopyTest`.
