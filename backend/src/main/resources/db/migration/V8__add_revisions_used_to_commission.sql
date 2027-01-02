-- How often the client asked for changes. May go over revisions_included.
alter table commission
    add column revisions_used int not null default 0 check (revisions_used >= 0);
