-- Enums
create type variable_kind as enum ('parameter', 'result', 'participant');
create type data_type     as enum ('int', 'float', 'bool', 'text', 'enum', 'vector3', 'json');
create type value_owner   as enum ('server', 'build', 'runtime');
create type schema_status as enum ('draft', 'published');

-- Definitions
create table templates (
  id         uuid primary key default gen_random_uuid(),
  key        text unique not null,
  name       text not null,
  created_at timestamptz not null default now()
);

create table variables (
  id                   uuid primary key default gen_random_uuid(),
  template_id          uuid not null references templates on delete cascade,
  key                  text not null,
  kind                 variable_kind not null,
  data_type            data_type not null,
  unit                 text,
  label                text,
  description          text,
  replaces_variable_id uuid references variables,
  unique (template_id, key, kind)
);

create table schema_versions (
  id              uuid primary key default gen_random_uuid(),
  template_id     uuid not null references templates on delete cascade,
  version         int  not null,
  status          schema_status not null default 'draft',
  hash            text,
  expected_levels text[],
  created_at      timestamptz not null default now(),
  published_at    timestamptz,
  unique (template_id, version)
);

create table schema_variables (
  schema_version_id uuid references schema_versions on delete cascade,
  variable_id       uuid references variables on delete restrict,
  owner             value_owner not null default 'server',
  required          bool not null default false,
  default_value     jsonb,
  constraints       jsonb,
  primary key (schema_version_id, variable_id)
);

create table builds (
  id                uuid primary key default gen_random_uuid(),
  template_id       uuid not null references templates,
  schema_version_id uuid not null references schema_versions,
  version           text not null,
  platform          text,
  uploaded_at       timestamptz not null default now(),
  unique (template_id, version, platform)
);

-- Indexes
create index on variables (template_id);
create index on schema_versions (template_id);
create index on builds (template_id);
create index on builds (schema_version_id);

-- Immutability triggers
create function variables_identity_immutable() returns trigger as $$
begin
  if (new.key, new.kind, new.data_type, new.unit)
     is distinct from (old.key, old.kind, old.data_type, old.unit) then
    raise exception 'key, kind, data_type and unit are immutable; create a new variable instead';
  end if;
  return new;
end $$ language plpgsql;

create trigger variables_identity_lock
  before update on variables
  for each row execute function variables_identity_immutable();

create function schema_versions_locked() returns trigger as $$
begin
  if old.status = 'published' then
    raise exception 'schema version is published; create a new version to change it';
  end if;
  return new;
end $$ language plpgsql;

create trigger schema_versions_lock
  before update on schema_versions
  for each row execute function schema_versions_locked();

create function schema_variables_locked() returns trigger as $$
declare v_status schema_status;
begin
  select status into v_status from schema_versions
  where id = coalesce(new.schema_version_id, old.schema_version_id);
  if v_status = 'published' then
    raise exception 'schema version is published; create a new version to change it';
  end if;
  return coalesce(new, old);
end $$ language plpgsql;

create trigger schema_variables_lock
  before insert or update or delete on schema_variables
  for each row execute function schema_variables_locked();
