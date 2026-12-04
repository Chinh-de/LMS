-- ADR-0015: bỏ schema theo module, mọi bảng về schema public.
-- Index, ràng buộc và quyền đi theo bảng; tên bảng và tên index không trùng giữa các schema cũ.

alter table identity.users set schema public;
alter table identity.role_permissions set schema public;

alter table course.courses set schema public;
alter table course.sections set schema public;
alter table course.lessons set schema public;
alter table course.course_members set schema public;
alter table course.categories set schema public;

alter table media.assets set schema public;

alter table learning.enrollments set schema public;
alter table learning.watch_progress set schema public;
alter table learning.completed_lessons set schema public;

alter table assessment.questions set schema public;
alter table assessment.quizzes set schema public;
alter table assessment.attempts set schema public;
alter table assessment.assignments set schema public;
alter table assessment.submissions set schema public;
alter table assessment.extensions set schema public;

alter table engagement.course_stats set schema public;
alter table engagement.posts set schema public;
alter table engagement.notifications set schema public;
alter table engagement.email_outbox set schema public;
alter table engagement.audit_entries set schema public;

alter table shared.processed_events set schema public;

-- restrict: dừng lại nếu còn đối tượng nào sót trong schema cũ
drop schema identity restrict;
drop schema course restrict;
drop schema media restrict;
drop schema learning restrict;
drop schema assessment restrict;
drop schema engagement restrict;
drop schema shared restrict;

-- Event đổi package (com.lms.<module>.contracts -> com.lms.application.event.<module>):
-- publication chưa xong phải còn đọc được kiểu event để gửi lại
update event_publication
set event_type = regexp_replace(event_type, '^com\.lms\.([a-z]+)\.contracts\.', 'com.lms.application.event.\1.')
where event_type ~ '^com\.lms\.[a-z]+\.contracts\.';
