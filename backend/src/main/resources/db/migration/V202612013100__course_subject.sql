alter table course.courses add column subject varchar(50) not null default '';
create index courses_by_subject on course.courses (subject);
