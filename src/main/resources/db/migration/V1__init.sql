create table outbox
(
    id             bigint generated always as identity not null,
    aggregate_type varchar(255)                        not null,
    aggregate_id   varchar(255)                        not null,
    payload        jsonb                               not null,
    created_at     timestamptz                         not null default now(),
    published_at   timestamptz,
    partition_key  smallint generated always as (
        mod(
            abs(hashtextextended(aggregate_type || ':' || aggregate_id, 0)),
            60
        )
    ) stored
) partition by list (published_at);

create table outbox_unpublished partition of outbox for values in (null);
create table outbox_published partition of outbox default;

create index idx on outbox_unpublished (partition_key, id);

-- Workers registration
create table workers
(
    id         varchar(255) primary key,
    expires_at timestamptz --TODO live until?
);

create table partition_assignments
(
    partition_key smallint primary key,
    worker_id  varchar(255) references workers (id) on delete set null
);

insert into partition_assignments (partition_key)
select i from generate_series(0, 59) as i;


-- Clean up process from dead workers registrations on the PG side every 1 minute.
-- The process is agnostic of TTL of the workers and relies on the `expires_at` as truthful data.
create extension if not exists pg_cron;
select cron.schedule('cleanup-workers', '* * * * *', 'delete from workers where expires_at < now()');

-- TEST DATA

-- Published records
insert into outbox (aggregate_type, aggregate_id, payload, created_at, published_at)
select 'test_type',
       'test_id_' || i,
       '{}'::jsonb, now(),
       now()
from generate_series(1, 10000) as i;

-- Unpublished records
insert into outbox (aggregate_type, aggregate_id, payload, created_at, published_at)
select 'test_type',
       'test_id_' || i,
       '{}'::jsonb, now(),
       null
from generate_series(1, 1000) as i;

-- Important to refresh stats so that the PG planner sees it immediately
analyze outbox;