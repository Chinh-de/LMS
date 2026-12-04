create table engagement.posts (
    id         uuid                     not null primary key,
    course_id  uuid                     not null,
    lesson_id  uuid                     not null,
    parent_id  uuid references engagement.posts (id),
    author_id  uuid                     not null,
    body       varchar(4000)            not null,
    created_at timestamp with time zone not null,
    deleted    boolean                  not null
);

create index posts_by_lesson on engagement.posts (course_id, lesson_id, created_at) where parent_id is null;
create index posts_by_parent on engagement.posts (parent_id);

create table engagement.notifications (
    id           uuid                     not null primary key,
    recipient_id uuid                     not null,
    course_id    uuid                     not null,
    title        varchar(300)             not null,
    body         varchar(1000)            not null,
    created_at   timestamp with time zone not null,
    read_at      timestamp with time zone
);

create index notifications_by_recipient on engagement.notifications (recipient_id, created_at desc);

create table engagement.email_outbox (
    id              uuid                     not null primary key,
    address         varchar(320)             not null,
    subject         varchar(300)             not null,
    body            varchar(1000)            not null,
    attempts        integer                  not null default 0,
    next_attempt_at timestamp with time zone not null default now(),
    sent_at         timestamp with time zone,
    last_error      varchar(500)
);

create index email_outbox_pending on engagement.email_outbox (next_attempt_at) where sent_at is null;
