create schema course;

create table course.courses (
    id      uuid         not null primary key,
    title   varchar(200) not null,
    status  varchar(20)  not null,
    version bigint       not null
);

create table course.lessons (
    course_id uuid         not null references course.courses (id),
    lesson_id uuid         not null,
    title     varchar(200) not null,
    position  integer      not null,
    primary key (course_id, lesson_id)
);

create table course.course_members (
    course_id uuid        not null references course.courses (id),
    user_id   uuid        not null,
    role      varchar(20) not null,
    primary key (course_id, user_id)
);
