create schema identity;

create table identity.users (
    id            uuid         not null primary key,
    email         varchar(254) not null unique,
    display_name  varchar(200) not null,
    password_hash varchar(255) not null,
    role          varchar(20)  not null,
    status        varchar(20)  not null
);
