create schema assessment;

create table assessment.questions (
    id               uuid                     not null primary key,
    course_id        uuid                     not null,
    topic            varchar(100)             not null,
    difficulty       varchar(10)              not null,
    type             varchar(20)              not null,
    text             varchar(4000)            not null,
    options          text                     not null,
    accepted_answers text                     not null,
    created_at       timestamp with time zone not null default now()
);

create index questions_by_course on assessment.questions (course_id, topic, difficulty);
