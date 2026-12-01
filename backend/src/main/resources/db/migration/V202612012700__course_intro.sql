alter table course.courses add column summary varchar(300) not null default '';
alter table course.courses add column description text not null default '';
alter table course.courses add column cover_asset_id uuid;
