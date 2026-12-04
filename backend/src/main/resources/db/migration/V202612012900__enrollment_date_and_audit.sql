alter table learning.enrollments add column enrolled_at timestamp with time zone;
-- Lượt cũ không lưu ngày đăng ký; lấy hoạt động gần nhất làm giá trị gần đúng
update learning.enrollments set enrolled_at = last_activity_at;
alter table learning.enrollments alter column enrolled_at set not null;

create table engagement.audit_entries (
    id          uuid                     not null primary key,
    occurred_at timestamp with time zone not null,
    actor_id    uuid                     not null,
    detail      varchar(500)             not null
);
create index audit_entries_recent on engagement.audit_entries (occurred_at desc, id);
