create table version (
    id            bigint generated always as identity primary key,
    commission_id bigint       not null references commission (id) on delete cascade,
    -- 1 for v1, 2 for v2. Every commission starts again at 1.
    number        int          not null check (number > 0),
    -- Where the file is in object storage. The audio itself is never in the database.
    file_key      varchar(200) not null unique,
    -- What the file was called on the creative's computer, only for showing it
    file_name     varchar(255) not null,
    content_type  varchar(100) not null,
    size_bytes    bigint       not null check (size_bytes > 0),
    created_at    timestamptz  not null,
    -- Its index also finds all versions of one commission
    unique (commission_id, number)
);
