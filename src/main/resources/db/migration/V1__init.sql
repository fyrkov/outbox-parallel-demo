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
