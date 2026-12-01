create schema engagement;

create table engagement.course_stats (
    course_id              uuid    not null primary key,
    student_count          integer not null,
    completed_lesson_count integer not null
);
