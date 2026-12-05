create table coupons (
    id         uuid primary key,
    code       varchar(20) not null unique,
    type       varchar(10) not null check (type in ('PERCENT', 'AMOUNT')),
    value      bigint      not null check (value > 0),
    starts_at  timestamptz not null,
    ends_at    timestamptz not null,
    max_uses   integer check (max_uses > 0),
    course_id  uuid references courses (id),
    active     boolean     not null,
    version    bigint      not null,
    check (ends_at > starts_at)
);

-- Khóa chính order_id: một đơn chỉ ghi một lượt. Không unique (coupon_id, user_id), xem docs/modules/promotion.md.
create table redemptions (
    order_id    uuid primary key,
    coupon_id   uuid        not null references coupons (id),
    user_id     uuid        not null,
    course_id   uuid        not null,
    redeemed_at timestamptz not null
);

create index redemptions_coupon_user_idx on redemptions (coupon_id, user_id);
