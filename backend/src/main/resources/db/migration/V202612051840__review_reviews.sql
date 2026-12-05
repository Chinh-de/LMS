create table reviews (
    id         uuid                     not null primary key,
    course_id  uuid                     not null references courses (id) on delete cascade,
    user_id    uuid                     not null references users (id) on delete cascade,
    rating     integer                  not null check (rating between 1 and 5),
    comment    text,
    hidden     boolean                  not null default false,
    created_at timestamp with time zone not null,
    updated_at timestamp with time zone not null,
    version    bigint                   not null default 0,
    unique (course_id, user_id)
);

create index reviews_course_visible_idx on reviews (course_id, updated_at desc, id) where not hidden;
