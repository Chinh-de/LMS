create schema learning;

create table learning.enrollments (
    id               uuid                     not null primary key,
    student_id       uuid                     not null,
    course_id        uuid                     not null,
    last_activity_at timestamp with time zone not null,
    version          bigint                   not null,
    unique (student_id, course_id)
);

create table learning.completed_lessons (
    enrollment_id uuid not null references learning.enrollments (id),
    lesson_id     uuid not null,
    primary key (enrollment_id, lesson_id)
);
