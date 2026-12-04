alter table media.assets
    add column created_at    timestamp with time zone not null default now(),
    add column attempts      integer                  not null default 0,
    add column claimed_until timestamp with time zone;

create index assets_processing_idx on media.assets (created_at) where status = 'PROCESSING';
