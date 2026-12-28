create table account (
    id            bigint generated always as identity primary key,
    email         varchar(254) not null unique check (email = lower(email)),
    display_name  varchar(100) not null,
    password_hash varchar(100) not null,
    created_at    timestamptz  not null
);

create table commission (
    id                 bigint generated always as identity primary key,
    creative_id        bigint       not null references account (id) on delete cascade,
    title              varchar(150) not null,
    client_name        varchar(100) not null,
    type               varchar(20)  not null check (type in ('AUDIO', 'VIDEO', 'ARTWORK')),
    status             varchar(20)  not null check (status in ('IN_PROGRESS', 'IN_REVIEW', 'APPROVED')),
    revisions_included int          not null check (revisions_included between 0 and 50),
    created_at         timestamptz  not null
);

create index commission_creative_idx on commission (creative_id, created_at desc);
