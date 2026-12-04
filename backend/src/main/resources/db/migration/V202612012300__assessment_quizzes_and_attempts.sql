create table assessment.quizzes (
    id         uuid                     not null primary key,
    course_id  uuid                     not null,
    definition text                     not null,
    created_at timestamp with time zone not null default now()
);

create index quizzes_by_course on assessment.quizzes (course_id);

create table assessment.attempts (
    id            uuid                     not null primary key,
    quiz_id       uuid                     not null references assessment.quizzes (id),
    course_id     uuid                     not null,
    student_id    uuid                     not null,
    number        integer                  not null,
    paper         text                     not null,
    answers       text                     not null,
    revision      bigint                   not null,
    started_at    timestamp with time zone not null,
    deadline      timestamp with time zone not null,
    submitted_at  timestamp with time zone,
    score_percent integer,
    unique (student_id, quiz_id, course_id, number)
);

-- Mỗi lúc chỉ một lượt đang làm, kể cả khi hai request bắt đầu cùng lúc
create unique index attempts_one_open on assessment.attempts (student_id, quiz_id, course_id)
    where submitted_at is null;

create index attempts_open_by_deadline on assessment.attempts (deadline) where submitted_at is null;
