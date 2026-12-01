create table assessment.assignments (
    id           uuid                     not null primary key,
    course_id    uuid                     not null,
    title        varchar(200)             not null,
    instructions varchar(10000)           not null,
    max_score    integer                  not null,
    due_at       timestamp with time zone not null,
    created_at   timestamp with time zone not null default now()
);

create index assignments_by_course on assessment.assignments (course_id);

create table assessment.extensions (
    assignment_id uuid                     not null references assessment.assignments (id),
    student_id    uuid                     not null,
    due_at        timestamp with time zone not null,
    primary key (assignment_id, student_id)
);

create table assessment.submissions (
    id            uuid                     not null primary key,
    assignment_id uuid                     not null references assessment.assignments (id),
    student_id    uuid                     not null,
    text          varchar(10000)           not null,
    files         text                     not null,
    history       text                     not null,
    submitted_at  timestamp with time zone not null,
    unique (assignment_id, student_id)
);

create index submissions_by_student on assessment.submissions (student_id);
