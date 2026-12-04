alter table course.lessons
    add column available_from timestamp with time zone,
    add column attachments    text not null default '[]';
