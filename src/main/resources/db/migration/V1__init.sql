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

-- Balancing func
create or replace function rebalance_partition_assignments()
returns trigger
language plpgsql
as $$
declare
total_partitions int := 60;

  active_worker_ids varchar[];
  active_workers_count int;

  partitions_per_worker_floor int;
  extra_partitions_count int;

  shuffled_partition_keys smallint[];
  next_partition_index int := 1;

  worker_index int;
  partition_key_to_assign smallint;
begin
  perform pg_advisory_xact_lock(hashtext('rebalance_partition_assignments'));

select array_agg(id order by id)
into active_worker_ids
from workers
where expires_at is null or expires_at > now();

active_workers_count := coalesce(array_length(active_worker_ids, 1), 0);

update partition_assignments
set worker_id = null;

if active_workers_count = 0 then
    return null;
end if;

  partitions_per_worker_floor :=
    floor(total_partitions::numeric / active_workers_count)::int;

  extra_partitions_count :=
    total_partitions - (partitions_per_worker_floor * active_workers_count);

select array_agg(partition_key order by random())
into shuffled_partition_keys
from partition_assignments;

for worker_index in 1..active_workers_count loop
    for i in 1..partitions_per_worker_floor loop
      partition_key_to_assign := shuffled_partition_keys[next_partition_index];

update partition_assignments
set worker_id = active_worker_ids[worker_index]
where partition_key = partition_key_to_assign;

next_partition_index := next_partition_index + 1;
end loop;
end loop;

  while extra_partitions_count > 0 loop
    partition_key_to_assign := shuffled_partition_keys[next_partition_index];

update partition_assignments
set worker_id = active_worker_ids[1 + floor(random() * active_workers_count)::int]
where partition_key = partition_key_to_assign;

next_partition_index := next_partition_index + 1;
    extra_partitions_count := extra_partitions_count - 1;
end loop;

return null;
end;
$$;

drop trigger if exists trg_workers_rebalance on workers;

create trigger trg_workers_rebalance
    after insert or delete on workers
for each statement
execute function rebalance_partition_assignments();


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