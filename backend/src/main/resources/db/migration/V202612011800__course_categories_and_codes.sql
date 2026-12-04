create table course.categories (
    id   uuid         not null primary key,
    name varchar(100) not null unique
);

alter table course.courses
    add column category_id     uuid references course.categories (id) on delete set null,
    add column enrollment_code varchar(16);

create index courses_category_idx on course.courses (category_id);
