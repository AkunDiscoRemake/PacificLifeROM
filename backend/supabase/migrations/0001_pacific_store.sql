-- Pacific Store: schema + Row Level Security for Supabase (PostgreSQL).
-- Principles:
--   * The client only ever holds the anon key and the user's JWT. The service-role key never leaves the server.
--   * Everything is private by default: RLS is enabled on every table and only the policies below open access.
--   * Nothing becomes downloadable until a moderator approves that VERSION (not just the app).
--   * Downloads go through register_download(), which only returns a storage path for approved versions.
-- Validated locally against PostgreSQL with stub auth/roles (see backend/supabase/tests). NOT yet run on a real Supabase project.

create extension if not exists pgcrypto;

-- ---------------------------------------------------------------- types
create type app_kind       as enum ('apk', 'openxr', 'webxr');
create type app_status     as enum ('draft', 'published', 'suspended');
create type version_status as enum ('pending', 'approved', 'rejected', 'yanked');
create type image_kind     as enum ('icon', 'screenshot', 'banner');
create type compat_status  as enum ('works', 'partial', 'broken', 'untested');
create type report_status  as enum ('open', 'reviewing', 'actioned', 'dismissed');

-- ---------------------------------------------------------------- moderation
create table moderators (
  user_id    uuid primary key references auth.users (id) on delete cascade,
  created_at timestamptz not null default now()
);

-- SECURITY DEFINER so policies can ask "is this user a moderator?" without exposing the moderators table.
create function is_moderator() returns boolean
language sql stable security definer set search_path = public as $$
  select exists (select 1 from moderators where user_id = auth.uid());
$$;

-- ---------------------------------------------------------------- catalogue
create table developers (
  id         uuid primary key default gen_random_uuid(),
  owner_id   uuid not null references auth.users (id) on delete cascade,
  name       text not null check (char_length(name) between 2 and 80),
  slug       text not null unique check (slug ~ '^[a-z0-9][a-z0-9-]{1,38}$'),
  bio        text check (char_length(bio) <= 2000),
  website    text check (website ~ '^https://'),
  verified   boolean not null default false,
  created_at timestamptz not null default now()
);

create table categories (
  id   serial primary key,
  slug text not null unique check (slug ~ '^[a-z0-9-]+$'),
  name text not null,
  kind app_kind            -- null = applies to every kind
);

create table apps (
  id           uuid primary key default gen_random_uuid(),
  developer_id uuid not null references developers (id) on delete cascade,
  category_id  int references categories (id),
  kind         app_kind not null,
  package_name text check (package_name ~ '^[A-Za-z][A-Za-z0-9_]*(\.[A-Za-z][A-Za-z0-9_]*)+$'),
  slug         text not null unique check (slug ~ '^[a-z0-9][a-z0-9-]{1,60}$'),
  title        text not null check (char_length(title) between 2 and 100),
  summary      text check (char_length(summary) <= 200),
  description  text check (char_length(description) <= 8000),
  license      text,                       -- what the developer declares; shown to users
  featured     boolean not null default false,
  status       app_status not null default 'draft',
  created_at   timestamptz not null default now(),
  updated_at   timestamptz not null default now(),
  -- an Android APK app needs its package name; the other kinds do not
  constraint apk_has_package check (kind <> 'apk' or package_name is not null)
);
create unique index apps_package_unique on apps (package_name) where package_name is not null;

create table app_versions (
  id           uuid primary key default gen_random_uuid(),
  app_id       uuid not null references apps (id) on delete cascade,
  version_name text not null,
  version_code int  not null check (version_code > 0),
  changelog    text check (char_length(changelog) <= 4000),
  file_path    text not null,              -- path inside the private storage bucket 'packages'
  file_size    bigint not null check (file_size > 0),
  sha256       text not null check (sha256 ~ '^[0-9a-f]{64}$'),
  signer_sha256 text check (signer_sha256 ~ '^[0-9a-f]{64}$'),   -- SHA-256 of the APK signing certificate
  min_sdk      int,
  target_sdk   int,
  abis         text[] not null default '{}',
  status       version_status not null default 'pending',
  created_at   timestamptz not null default now(),
  unique (app_id, version_code)
);

create table app_images (
  id       uuid primary key default gen_random_uuid(),
  app_id   uuid not null references apps (id) on delete cascade,
  kind     image_kind not null,
  path     text not null,                  -- public bucket 'media'
  position int not null default 0
);

create table compatibility (
  id          uuid primary key default gen_random_uuid(),
  app_id      uuid not null references apps (id) on delete cascade,
  version_id  uuid references app_versions (id) on delete cascade,
  device      text not null default 'oculus-go',
  status      compat_status not null,
  notes       text check (char_length(notes) <= 1000),
  reported_by uuid not null default auth.uid() references auth.users (id) on delete cascade,
  created_at  timestamptz not null default now()
);

create table reviews (
  id         uuid primary key default gen_random_uuid(),
  app_id     uuid not null references apps (id) on delete cascade,
  user_id    uuid not null default auth.uid() references auth.users (id) on delete cascade,
  rating     int not null check (rating between 1 and 5),
  body       text check (char_length(body) <= 2000),
  created_at timestamptz not null default now(),
  unique (app_id, user_id)
);

create table reports (
  id          uuid primary key default gen_random_uuid(),
  app_id      uuid not null references apps (id) on delete cascade,
  reporter_id uuid not null default auth.uid() references auth.users (id) on delete cascade,
  reason      text not null check (reason in ('malware', 'copyright', 'broken', 'inappropriate', 'other')),
  details     text check (char_length(details) <= 2000),
  status      report_status not null default 'open',
  created_at  timestamptz not null default now()
);

create table downloads (
  id         bigint generated always as identity primary key,
  version_id uuid not null references app_versions (id) on delete cascade,
  user_id    uuid references auth.users (id) on delete set null,
  created_at timestamptz not null default now()
);

create index on apps (status, featured);
create index on app_versions (app_id, status);
create index on reviews (app_id);
create index on reports (status);

-- ---------------------------------------------------------------- helper: who owns an app / developer
create function owns_developer(dev uuid) returns boolean
language sql stable security definer set search_path = public as $$
  select exists (select 1 from developers where id = dev and owner_id = auth.uid());
$$;
create function owns_app(a uuid) returns boolean
language sql stable security definer set search_path = public as $$
  select exists (select 1 from apps p join developers d on d.id = p.developer_id
                 where p.id = a and d.owner_id = auth.uid());
$$;
create function app_is_public(a uuid) returns boolean
language sql stable security definer set search_path = public as $$
  select exists (select 1 from apps where id = a and status = 'published');
$$;

-- ---------------------------------------------------------------- triggers
create function touch_updated_at() returns trigger language plpgsql as $$
begin new.updated_at := now(); return new; end $$;
create trigger apps_touch before update on apps for each row execute function touch_updated_at();

-- Only moderators may set the "verified", "featured" or "published/suspended" flags; owners cannot self-promote.
create function guard_privileged_columns() returns trigger language plpgsql security definer set search_path = public as $$
begin
  if is_moderator() then return new; end if;
  if tg_table_name = 'developers' then
    if tg_op = 'INSERT' and new.verified then raise exception 'only moderators can verify developers'; end if;
    if tg_op = 'UPDATE' and new.verified is distinct from old.verified then raise exception 'only moderators can verify developers'; end if;
  elsif tg_table_name = 'apps' then
    if tg_op = 'INSERT' and (new.featured or new.status <> 'draft') then raise exception 'new apps must start as draft and not featured'; end if;
    if tg_op = 'UPDATE' and (new.featured is distinct from old.featured) then raise exception 'only moderators can feature apps'; end if;
    -- an owner may publish only if at least one version is approved, and may unpublish; suspension is moderator-only
    if tg_op = 'UPDATE' and new.status is distinct from old.status then
      if new.status = 'suspended' or old.status = 'suspended' then raise exception 'only moderators can change a suspended app'; end if;
      if new.status = 'published' and not exists (select 1 from app_versions where app_id = new.id and status = 'approved') then
        raise exception 'cannot publish an app without an approved version';
      end if;
    end if;
  elsif tg_table_name = 'app_versions' then
    if tg_op = 'INSERT' and new.status <> 'pending' then raise exception 'new versions start as pending'; end if;
    if tg_op = 'UPDATE' and new.status is distinct from old.status then raise exception 'only moderators can change version status'; end if;
    if tg_op = 'UPDATE' and (new.sha256 is distinct from old.sha256 or new.file_path is distinct from old.file_path) then
      raise exception 'a version file is immutable once uploaded; publish a new version instead';
    end if;
  end if;
  return new;
end $$;
create trigger developers_guard before insert or update on developers for each row execute function guard_privileged_columns();
create trigger apps_guard       before insert or update on apps       for each row execute function guard_privileged_columns();
create trigger versions_guard   before insert or update on app_versions for each row execute function guard_privileged_columns();

-- ---------------------------------------------------------------- RLS
alter table moderators    enable row level security;
alter table developers    enable row level security;
alter table categories    enable row level security;
alter table apps          enable row level security;
alter table app_versions  enable row level security;
alter table app_images    enable row level security;
alter table compatibility enable row level security;
alter table reviews       enable row level security;
alter table reports       enable row level security;
alter table downloads     enable row level security;
-- moderators: no policy at all = nobody can read or write it through the API (managed from the dashboard/SQL only).

create policy categories_read on categories for select using (true);
create policy categories_admin on categories for all using (is_moderator()) with check (is_moderator());

create policy developers_read   on developers for select using (true);
create policy developers_insert on developers for insert to authenticated with check (owner_id = auth.uid());
create policy developers_update on developers for update to authenticated using (owner_id = auth.uid() or is_moderator());
create policy developers_delete on developers for delete to authenticated using (owner_id = auth.uid() or is_moderator());

create policy apps_read   on apps for select using (status = 'published' or owns_developer(developer_id) or is_moderator());
create policy apps_insert on apps for insert to authenticated with check (owns_developer(developer_id));
create policy apps_update on apps for update to authenticated using (owns_developer(developer_id) or is_moderator());
create policy apps_delete on apps for delete to authenticated using (owns_developer(developer_id) or is_moderator());

-- A version is visible to everyone only when it is approved AND its app is published.
create policy versions_read on app_versions for select
  using ((status = 'approved' and app_is_public(app_id)) or owns_app(app_id) or is_moderator());
create policy versions_insert on app_versions for insert to authenticated with check (owns_app(app_id));
create policy versions_update on app_versions for update to authenticated using (owns_app(app_id) or is_moderator());
create policy versions_delete on app_versions for delete to authenticated using (owns_app(app_id) or is_moderator());

create policy images_read   on app_images for select using (app_is_public(app_id) or owns_app(app_id) or is_moderator());
create policy images_write  on app_images for all to authenticated using (owns_app(app_id) or is_moderator()) with check (owns_app(app_id) or is_moderator());

create policy compat_read   on compatibility for select using (app_is_public(app_id) or owns_app(app_id) or is_moderator());
create policy compat_insert on compatibility for insert to authenticated with check (reported_by = auth.uid() and app_is_public(app_id));
create policy compat_delete on compatibility for delete to authenticated using (reported_by = auth.uid() or is_moderator());

create policy reviews_read   on reviews for select using (app_is_public(app_id) or user_id = auth.uid() or is_moderator());
create policy reviews_insert on reviews for insert to authenticated with check (user_id = auth.uid() and app_is_public(app_id) and not owns_app(app_id));
create policy reviews_update on reviews for update to authenticated using (user_id = auth.uid()) with check (user_id = auth.uid());
create policy reviews_delete on reviews for delete to authenticated using (user_id = auth.uid() or is_moderator());

create policy reports_insert on reports for insert to authenticated with check (reporter_id = auth.uid());
create policy reports_read   on reports for select to authenticated using (reporter_id = auth.uid() or is_moderator());
create policy reports_update on reports for update to authenticated using (is_moderator());

-- downloads: no policies. Only register_download() (security definer) writes; nobody reads rows directly.

-- ---------------------------------------------------------------- RPC
-- Moderators approve/reject a version through this function; it is the only door to the status column.
create function moderate_version(p_version uuid, p_status version_status) returns void
language plpgsql security definer set search_path = public as $$
begin
  if not is_moderator() then raise exception 'moderators only'; end if;
  if p_status = 'pending' then raise exception 'cannot move a version back to pending'; end if;
  update app_versions set status = p_status where id = p_version;
end $$;

-- Returns what the client needs to install: storage path + the hashes it must verify. Only for approved versions of
-- published apps. The installer MUST check sha256 and signer_sha256 itself; the server cannot do that on the device.
create function register_download(p_version uuid)
returns table (file_path text, sha256 text, signer_sha256 text, file_size bigint, package_name text, version_code int)
language plpgsql security definer set search_path = public as $$
begin
  return query
    select v.file_path, v.sha256, v.signer_sha256, v.file_size, a.package_name, v.version_code
    from app_versions v join apps a on a.id = v.app_id
    where v.id = p_version and v.status = 'approved' and a.status = 'published';
  if not found then raise exception 'version not available'; end if;
  insert into downloads (version_id, user_id) values (p_version, auth.uid());
end $$;

-- Aggregates without exposing individual rows.
create view app_stats as
  select a.id as app_id,
         coalesce((select round(avg(rating)::numeric, 2) from reviews r where r.app_id = a.id), null) as avg_rating,
         (select count(*) from reviews r where r.app_id = a.id) as review_count,
         (select count(*) from downloads d join app_versions v on v.id = d.version_id where v.app_id = a.id) as download_count
  from apps a where a.status = 'published';

-- Make the API surface explicit instead of relying on defaults.
revoke all on all tables in schema public from anon, authenticated;
grant select on categories, developers, apps, app_versions, app_images, compatibility, reviews, app_stats to anon, authenticated;
grant insert, update, delete on developers, apps, app_versions, app_images to authenticated;
grant insert, delete on compatibility to authenticated;
grant insert, update, delete on reviews to authenticated;
grant select, insert, update on reports to authenticated;
grant insert, update, delete on categories to authenticated;   -- gated by is_moderator() policy
grant usage, select on all sequences in schema public to authenticated;
grant execute on function register_download(uuid), moderate_version(uuid, version_status) to authenticated;
revoke execute on function moderate_version(uuid, version_status) from anon;

insert into categories (slug, name, kind) values
  ('games', 'Jogos', null), ('media', 'Mídia e vídeo', null), ('tools', 'Ferramentas', 'apk'),
  ('productivity', 'Produtividade', null), ('social', 'Social', null), ('education', 'Educação', null),
  ('webxr-experiences', 'Experiências WebXR', 'webxr'), ('openxr-apps', 'Apps OpenXR', 'openxr');
