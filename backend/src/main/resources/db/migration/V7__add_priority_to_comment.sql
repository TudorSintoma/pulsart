-- How important the client finds a comment. NORMAL unless they choose something else,
-- and also for the comments that already exist.
alter table comment
    add column priority varchar(10) not null default 'NORMAL' check (priority in ('LOW', 'NORMAL', 'HIGH'));
