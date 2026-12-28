create table share_link (
    id            bigint generated always as identity primary key,
    commission_id bigint      not null references commission (id) on delete cascade,
    -- SHA-256 of the secret in the link, as 64 hex characters. The secret itself is never stored.
    token_hash    varchar(64) not null unique check (length(token_hash) = 64),
    created_at    timestamptz not null,
    -- Empty while the link works, set when the creative switches it off
    revoked_at    timestamptz
);

create index share_link_commission_idx on share_link (commission_id);
