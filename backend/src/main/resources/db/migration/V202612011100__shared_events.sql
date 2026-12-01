-- Event Publication Registry của Spring Modulith (đóng vai trò outbox)
create table event_publication (
    id                     uuid                     not null primary key,
    publication_date       timestamp with time zone not null,
    listener_id            text                     not null,
    serialized_event       text                     not null,
    event_type             text                     not null,
    completion_date        timestamp with time zone,
    last_resubmission_date timestamp with time zone,
    completion_attempts    integer                  not null,
    status                 varchar(20)
);

create index event_publication_incomplete_idx on event_publication (publication_date)
    where completion_date is null;

create schema shared;

create table shared.processed_events (
    event_id     uuid                     not null,
    consumer     varchar(100)             not null,
    processed_at timestamp with time zone not null,
    primary key (event_id, consumer)
);
