-- Additional enums
create type node_control as enum ('server', 'build');
create type ordering     as enum ('fixed', 'random', 'counterbalance', 'latin_square');
create type plan_source  as enum ('live', 'ticket', 'embedded', 'build');
create type value_source as enum ('server', 'build', 'runtime', 'default');
create type file_status  as enum ('pending', 'complete');

-- Design
create table experiments (
  id                       uuid primary key default gen_random_uuid(),
  template_id              uuid not null references templates,
  name                     text not null,
  active_design_version_id uuid,
  created_at               timestamptz not null default now()
);

create table design_versions (
  id                uuid primary key default gen_random_uuid(),
  experiment_id     uuid not null references experiments on delete cascade,
  version           int  not null,
  schema_version_id uuid not null references schema_versions,
  based_on_id       uuid references design_versions,
  locked            bool not null default false,
  created_at        timestamptz not null default now(),
  unique (experiment_id, version)
);

alter table experiments
  add constraint experiments_active_design_fk
  foreign key (active_design_version_id) references design_versions;

create table design_levels (
  id                uuid primary key default gen_random_uuid(),
  design_version_id uuid not null references design_versions on delete cascade,
  depth             int  not null,
  name              text not null,
  unique (design_version_id, depth),
  unique (design_version_id, name)
);

create table conditions (
  id                uuid primary key default gen_random_uuid(),
  design_version_id uuid not null references design_versions on delete cascade,
  key               text not null,
  target_count      int,
  unique (design_version_id, key)
);

create table design_nodes (
  id                uuid primary key default gen_random_uuid(),
  design_version_id uuid not null references design_versions on delete cascade,
  parent_id         uuid references design_nodes on delete cascade,
  level_id          uuid not null references design_levels,
  position          int  not null default 0,
  name              text,
  control           node_control not null default 'server',
  child_ordering    ordering not null default 'fixed',
  repetitions       int  not null default 1
);

create table design_values (
  id           uuid primary key default gen_random_uuid(),
  node_id      uuid not null references design_nodes on delete cascade,
  condition_id uuid references conditions on delete cascade,
  variable_id  uuid not null references variables,
  value        jsonb not null,
  unique nulls not distinct (node_id, condition_id, variable_id)
);

create table design_factors (
  id          uuid primary key default gen_random_uuid(),
  node_id     uuid not null references design_nodes on delete cascade,
  variable_id uuid not null references variables,
  levels      jsonb not null
);

-- Execution
create table participants (
  id            uuid primary key default gen_random_uuid(),
  experiment_id uuid not null references experiments on delete cascade,
  code          text not null,
  unique (experiment_id, code)
);

create table devices (
  id       uuid primary key default gen_random_uuid(),
  name     text unique not null,
  platform text
);

create table sessions (
  id                uuid primary key,
  build_id          uuid not null references builds,
  design_version_id uuid references design_versions,
  condition_id      uuid references conditions,
  participant_id    uuid references participants,
  device_id         uuid references devices,
  plan_source       plan_source not null,
  seed              bigint,
  plan              jsonb,
  started_at        timestamptz,
  ended_at          timestamptz,
  synced_at         timestamptz not null default now()
);

create table session_nodes (
  id             uuid primary key,
  session_id     uuid not null references sessions on delete cascade,
  parent_id      uuid references session_nodes on delete cascade,
  design_node_id uuid references design_nodes,
  level_name     text not null,
  name           text,
  position       int  not null,
  started_at     timestamptz,
  ended_at       timestamptz
);

create table recorded_values (
  session_node_id uuid not null references session_nodes on delete cascade,
  variable_id     uuid not null references variables,
  value           jsonb not null,
  source          value_source not null,
  planned_value   jsonb,
  recorded_at     timestamptz,
  value_num  numeric generated always as
             (case when jsonb_typeof(value) = 'number' then (value #>> '{}')::numeric end) stored,
  value_text text generated always as
             (case when jsonb_typeof(value) = 'string' then value #>> '{}' end) stored,
  primary key (session_node_id, variable_id)
);

create table session_events (
  id              uuid primary key,
  session_node_id uuid not null references session_nodes on delete cascade,
  kind            text not null,
  data            jsonb,
  at              timestamptz not null
);

create table files (
  id              uuid primary key,
  session_id      uuid not null references sessions on delete cascade,
  session_node_id uuid references session_nodes on delete cascade,
  kind            text not null,
  name            text not null,
  storage_key     text not null unique,
  content_type    text,
  size_bytes      bigint,
  sha256          text not null,
  status          file_status not null default 'pending',
  created_at      timestamptz not null default now()
);

-- Indexes
create index on experiments (template_id);
create index on design_versions (experiment_id);
create index on design_nodes (design_version_id, parent_id);
create index on participants (experiment_id);
create index on sessions (design_version_id);
create index on sessions (build_id);
create index on sessions (participant_id);
create index on sessions (device_id);
create index on session_nodes (session_id);
create index on session_nodes (parent_id);
create index on recorded_values (variable_id, value_num);
create index on recorded_values (variable_id, value_text);
create index on session_events (session_node_id);
create index on files (session_id);

-- Immutability triggers
create function design_version_is_locked(p_design_version_id uuid) returns bool as $$
  select coalesce((select locked from design_versions where id = p_design_version_id), false);
$$ language sql stable;

create function design_versions_locked() returns trigger as $$
begin
  if old.locked then
    raise exception 'design version is locked; create a new version to change it';
  end if;
  return new;
end $$ language plpgsql;

create trigger design_versions_lock
  before update on design_versions
  for each row execute function design_versions_locked();

create function design_rows_locked() returns trigger as $$
declare v_dv uuid;
begin
  if tg_table_name in ('design_nodes', 'design_levels', 'conditions') then
    v_dv := coalesce(new.design_version_id, old.design_version_id);
  else
    select design_version_id into v_dv from design_nodes
    where id = coalesce(new.node_id, old.node_id);
  end if;
  if design_version_is_locked(v_dv) then
    raise exception 'design version is locked; create a new version to change it';
  end if;
  return coalesce(new, old);
end $$ language plpgsql;

create trigger design_nodes_lock   before insert or update or delete on design_nodes   for each row execute function design_rows_locked();
create trigger design_levels_lock  before insert or update or delete on design_levels  for each row execute function design_rows_locked();
create trigger conditions_lock     before insert or update or delete on conditions     for each row execute function design_rows_locked();
create trigger design_values_lock  before insert or update or delete on design_values  for each row execute function design_rows_locked();
create trigger design_factors_lock before insert or update or delete on design_factors for each row execute function design_rows_locked();

create function recorded_values_immutable() returns trigger as $$
begin
  raise exception 'recorded values are immutable and cannot be rewritten';
end $$ language plpgsql;

create trigger recorded_values_lock
  before update on recorded_values
  for each row execute function recorded_values_immutable();

-- Tidy export view
create view leaf_rows as
select
  s.id                 as session_id,
  p.code               as participant,
  c.key                as condition,
  parent.name          as parent_name,
  sn.position + 1      as leaf_num,
  s.plan_source,
  jsonb_object_agg(v.key, rv.value) filter (where v.kind = 'parameter') as params,
  jsonb_object_agg(v.key, rv.value) filter (where v.kind = 'result')    as results
from session_nodes sn
join sessions s                on s.id = sn.session_id
left join participants p       on p.id = s.participant_id
left join conditions c         on c.id = s.condition_id
left join session_nodes parent on parent.id = sn.parent_id
join recorded_values rv        on rv.session_node_id = sn.id
join variables v               on v.id = rv.variable_id
where not exists (select 1 from session_nodes ch where ch.parent_id = sn.id)
group by sn.id, s.id, p.code, c.key, parent.name, sn.position, s.plan_source;
