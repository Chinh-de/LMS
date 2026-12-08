create table decks (
    id         uuid primary key,
    course_id  uuid         not null references courses (id) on delete cascade,
    title      varchar(200) not null,
    created_at timestamptz  not null
);

create index decks_course_idx on decks (course_id, created_at);

create table cards (
    id       uuid primary key,
    deck_id  uuid          not null references decks (id) on delete cascade,
    front    varchar(500)  not null,
    back     varchar(2000) not null,
    position integer       not null
);

create index cards_deck_idx on cards (deck_id, position);

-- Lịch ôn của riêng từng người; xóa thẻ thì xóa theo.
create table review_states (
    user_id uuid        not null references users (id) on delete cascade,
    card_id uuid        not null references cards (id) on delete cascade,
    box     integer     not null check (box between 1 and 5),
    due_at  timestamptz not null,
    version bigint      not null,
    primary key (user_id, card_id)
);

create index review_states_card_idx on review_states (card_id);
