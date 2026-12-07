-- Giá khóa (VND). Không có dòng nghĩa là miễn phí.
create table course_prices (
    course_id  uuid                     not null primary key references courses (id),
    amount_vnd bigint                   not null check (amount_vnd >= 0),
    updated_at timestamp with time zone not null
);

create table orders (
    id           uuid                     not null primary key,
    user_id      uuid                     not null references users (id),
    course_id    uuid                     not null references courses (id),
    price_vnd    bigint                   not null check (price_vnd >= 0),
    discount_vnd bigint                   not null check (discount_vnd >= 0),
    amount_vnd   bigint                   not null check (amount_vnd >= 0),
    coupon_code  varchar(64),
    status       varchar(16)              not null,
    gateway      varchar(32)              not null,
    gateway_ref  varchar(128),
    created_at   timestamp with time zone not null,
    paid_at      timestamp with time zone,
    version      bigint                   not null
);

-- Một người chỉ có một đơn PENDING cho một khóa, kể cả khi hai request đến cùng lúc
create unique index orders_one_pending_per_user_course on orders (user_id, course_id) where status = 'PENDING';
create index orders_user_created on orders (user_id, created_at desc);
