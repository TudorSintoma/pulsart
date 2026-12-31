create table comment (
    id          bigint generated always as identity primary key,
    version_id  bigint        not null references version (id) on delete cascade,
    -- The name someone typed, because clients have no account
    author_name varchar(100)  not null,
    text        varchar(2000) not null,
    -- In milliseconds: 1:42 is 102000. Only a start is one moment, a start and an end is a range.
    start_ms    int check (start_ms >= 0),
    end_ms      int,
    created_at  timestamptz   not null,
    -- A range needs a start, and must end after it
    check (end_ms is null or (start_ms is not null and end_ms > start_ms))
);

-- Finds the comments of one version, already in time order
create index comment_version_idx on comment (version_id, start_ms);
