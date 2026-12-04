create table course.sections (
    course_id  uuid         not null references course.courses (id),
    section_id uuid         not null,
    title      varchar(200) not null,
    position   integer      not null,
    deleted    boolean      not null,
    primary key (course_id, section_id)
);

alter table course.lessons
    add column section_id uuid,
    add column type       varchar(30),
    add column content    text,
    add column deleted    boolean not null default false;

-- Dữ liệu phẳng trước đó được đưa vào một chương mặc định
insert into course.sections (course_id, section_id, title, position, deleted)
select course_id, gen_random_uuid(), 'Chương 1', 1, false
from course.lessons group by course_id;

update course.lessons l
set section_id = s.section_id, type = 'ARTICLE', content = '{"markdown":"Chưa có nội dung"}'
from course.sections s
where s.course_id = l.course_id;

alter table course.lessons
    alter column section_id set not null,
    alter column type set not null,
    alter column content set not null;
