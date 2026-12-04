-- Hủy đăng ký chỉ đánh dấu, để tiến độ còn nguyên khi học viên quay lại
alter table learning.enrollments add column withdrawn_at timestamp with time zone;
