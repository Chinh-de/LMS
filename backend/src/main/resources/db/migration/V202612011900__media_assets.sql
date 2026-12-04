create schema media;

create table media.assets (
    id         uuid         not null primary key,
    course_id  uuid         not null,
    owner_id   uuid         not null,
    file_name  varchar(200) not null,
    kind       varchar(10)  not null,
    size_bytes bigint       not null,
    status     varchar(20)  not null,
    version    bigint       not null
);

create index assets_course_idx on media.assets (course_id);
