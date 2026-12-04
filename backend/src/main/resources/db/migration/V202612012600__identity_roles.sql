-- Tách vai trò USER thành INSTRUCTOR và STUDENT.
-- Ngoại lệ một lần của quy tắc "không đọc chéo schema": cần dữ liệu thành viên khóa để chuyển đổi.
update identity.users set role = 'INSTRUCTOR'
where role = 'USER'
  and id in (select user_id from course.course_members where role = 'INSTRUCTOR');

update identity.users set role = 'STUDENT' where role = 'USER';
