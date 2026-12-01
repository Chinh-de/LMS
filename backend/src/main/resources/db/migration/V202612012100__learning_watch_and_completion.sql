alter table learning.enrollments add column completed_at timestamp with time zone;

create table learning.watch_progress (
    enrollment_id    uuid    not null references learning.enrollments (id),
    lesson_id        uuid    not null,
    duration_seconds integer not null,
    position_seconds integer not null,
    segments         text    not null,
    primary key (enrollment_id, lesson_id)
);

create index enrollments_course_unfinished on learning.enrollments (course_id) where completed_at is null;
