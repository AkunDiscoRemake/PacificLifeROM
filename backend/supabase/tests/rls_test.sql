-- RLS / business-rule tests for the Pacific Store. Run by backend/supabase/tests/run.sh against a throwaway
-- PostgreSQL database with a stubbed auth schema. Every block must raise nothing; a failed ASSERT aborts the run.
\set ON_ERROR_STOP on

-- ---- helpers ---------------------------------------------------------------------------------------------
create function t_login(u uuid) returns void language plpgsql as $$
begin
  perform set_config('request.jwt.claim.sub', u::text, true);
  set local role authenticated;
end $$;
create function t_anon() returns void language plpgsql as $$
begin
  perform set_config('request.jwt.claim.sub', '', true);
  set local role anon;
end $$;
-- Runs SQL that MUST fail, returning normally only if it did. Fails the test if the statement succeeds.
create function t_must_fail(sql text, why text) returns void language plpgsql as $$
begin
  begin
    execute sql;
  exception when others then
    return;   -- expected
  end;
  raise exception 'EXPECTED FAILURE DID NOT HAPPEN: %', why;
end $$;
-- Under RLS an UPDATE/DELETE on rows you cannot see does NOT raise: it silently affects 0 rows. That is the correct
-- behaviour, so assert on the affected row count instead of expecting an exception.
create function t_must_touch_nothing(sql text, why text) returns void language plpgsql as $$
declare n bigint;
begin
  execute sql;
  get diagnostics n = row_count;
  if n <> 0 then raise exception 'EXPECTED 0 ROWS AFFECTED BUT GOT %: %', n, why; end if;
end $$;
grant execute on function t_login(uuid), t_anon(), t_must_fail(text, text), t_must_touch_nothing(text, text) to anon, authenticated;

-- ---- fixtures (as superuser) ---------------------------------------------------------------------------------
insert into auth.users (id) values
  ('00000000-0000-0000-0000-00000000a11c'),   -- alice: developer
  ('00000000-0000-0000-0000-0000000000b0'),   -- bob: ordinary user
  ('00000000-0000-0000-0000-00000000ad01');   -- mod: moderator
insert into moderators (user_id) values ('00000000-0000-0000-0000-00000000ad01');

-- ---- 1. a developer can register, create a draft app and upload a PENDING version ------------------------------
do $$
declare dev uuid; app uuid; ver uuid;
begin
  perform t_login('00000000-0000-0000-0000-00000000a11c');
  insert into developers (owner_id, name, slug) values (auth.uid(), 'Alice Studio', 'alice-studio') returning id into dev;
  insert into apps (developer_id, kind, package_name, slug, title)
    values (dev, 'apk', 'com.alice.demo', 'alice-demo', 'Demo') returning id into app;
  insert into app_versions (app_id, version_name, version_code, file_path, file_size, sha256)
    values (app, '1.0', 1, 'alice/demo-1.apk', 1000, repeat('a', 64)) returning id into ver;
  reset role;
  assert (select status from app_versions where id = ver) = 'pending', 'new version must be pending';
end $$;

-- ---- 2. drafts and pending versions are invisible to the public and to other users ----------------------------
do $$
begin
  perform t_anon();
  assert (select count(*) from apps) = 0, 'anon must not see draft apps';
  assert (select count(*) from app_versions) = 0, 'anon must not see pending versions';
  reset role;
  perform t_login('00000000-0000-0000-0000-0000000000b0');
  assert (select count(*) from apps) = 0, 'bob must not see alice''s draft';
  reset role;
end $$;

-- ---- 3. owners cannot self-approve, self-publish early, self-feature or self-verify -------------------------------
do $$
declare app uuid; ver uuid; dev uuid;
begin
  select id into app from apps where slug = 'alice-demo';
  select id into ver from app_versions where app_id = app;
  select id into dev from developers where slug = 'alice-studio';
  perform t_login('00000000-0000-0000-0000-00000000a11c');
  perform t_must_fail(format('update app_versions set status = ''approved'' where id = %L', ver), 'owner approved own version');
  perform t_must_fail(format('update apps set status = ''published'' where id = %L', app), 'published without an approved version');
  perform t_must_fail(format('update apps set featured = true where id = %L', app), 'owner featured own app');
  perform t_must_fail(format('update developers set verified = true where id = %L', dev), 'owner verified self');
  perform t_must_fail(format('insert into app_versions (app_id, version_name, version_code, file_path, file_size, sha256, status) values (%L, ''2'', 2, ''x'', 1, %L, ''approved'')', app, repeat('b', 64)), 'inserted an already-approved version');
  perform t_must_fail(format('update app_versions set sha256 = %L where id = %L', repeat('c', 64), ver), 'changed the hash of an uploaded file');
  perform t_must_fail(format('insert into app_versions (app_id, version_name, version_code, file_path, file_size, sha256) values (%L, ''x'', 9, ''x'', 1, ''nothex'')', app), 'accepted a malformed sha256');
  reset role;
end $$;

-- ---- 4. only moderators moderate; then the owner can publish and the world can see it --------------------------------
do $$
declare app uuid; ver uuid;
begin
  select id into app from apps where slug = 'alice-demo';
  select id into ver from app_versions where app_id = app;
  perform t_login('00000000-0000-0000-0000-0000000000b0');
  perform t_must_fail(format('select moderate_version(%L, ''approved'')', ver), 'a normal user moderated');
  reset role;
  perform t_login('00000000-0000-0000-0000-00000000ad01');
  perform moderate_version(ver, 'approved');
  reset role;
  perform t_login('00000000-0000-0000-0000-00000000a11c');
  update apps set status = 'published' where id = app;
  reset role;
  perform t_anon();
  assert (select count(*) from apps) = 1, 'published app must be visible to anon';
  assert (select count(*) from app_versions) = 1, 'approved version must be visible to anon';
  reset role;
end $$;

-- ---- 5. download path: only approved versions of published apps; the table itself is sealed --------------------------
do $$
declare app uuid; ver uuid; ver2 uuid; r record;
begin
  select id into app from apps where slug = 'alice-demo';
  select id into ver from app_versions where app_id = app and version_code = 1;
  insert into app_versions (app_id, version_name, version_code, file_path, file_size, sha256)
    values (app, '2.0', 2, 'alice/demo-2.apk', 2000, repeat('d', 64)) returning id into ver2;   -- stays pending
  perform t_login('00000000-0000-0000-0000-0000000000b0');
  select * into r from register_download(ver);
  assert r.sha256 = repeat('a', 64), 'register_download must return the hash to verify';
  assert r.package_name = 'com.alice.demo', 'register_download must return the package name';
  perform t_must_fail(format('select * from register_download(%L)', ver2), 'downloaded a pending version');
  perform t_must_fail('select * from downloads', 'read the downloads table directly');
  perform t_must_fail(format('insert into downloads (version_id) values (%L)', ver), 'wrote the downloads table directly');
  reset role;
  assert (select count(*) from downloads) = 1, 'exactly one download must be recorded';
  perform t_anon();
  assert (select count(*) from app_versions) = 1, 'anon must still not see the pending version 2';
  reset role;
end $$;

-- ---- 6. reviews: one per user, not for your own app, not anonymous; stats aggregate them -------------------------
do $$
declare app uuid;
begin
  select id into app from apps where slug = 'alice-demo';
  perform t_login('00000000-0000-0000-0000-0000000000b0');
  insert into reviews (app_id, rating, body) values (app, 4, 'ok');
  perform t_must_fail(format('insert into reviews (app_id, rating) values (%L, 5)', app), 'second review by the same user');
  perform t_must_fail(format('insert into reviews (app_id, rating) values (%L, 9)', app), 'rating out of range');
  reset role;
  perform t_login('00000000-0000-0000-0000-00000000a11c');
  perform t_must_fail(format('insert into reviews (app_id, rating) values (%L, 5)', app), 'owner reviewed own app');
  reset role;
  perform t_anon();
  perform t_must_fail(format('insert into reviews (app_id, rating) values (%L, 5)', app), 'anonymous review');
  assert (select avg_rating from app_stats where app_id = app) = 4.00, 'avg rating';
  assert (select download_count from app_stats where app_id = app) = 1, 'download count';
  reset role;
end $$;

-- ---- 7. isolation between users, reports, compatibility -----------------------------------------------------------
do $$
declare app uuid; rep uuid;
begin
  select id into app from apps where slug = 'alice-demo';
  perform t_login('00000000-0000-0000-0000-0000000000b0');
  perform t_must_touch_nothing(format('update apps set title = ''hacked'' where id = %L', app), 'bob edited alice''s app');
  perform t_must_touch_nothing(format('delete from apps where id = %L', app), 'bob deleted alice''s app');
  assert (select count(*) from apps where title = 'hacked') = 0, 'title must be untouched';
  insert into reports (app_id, reason, details) values (app, 'malware', 'test') returning id into rep;
  insert into compatibility (app_id, status, notes) values (app, 'works', 'ran fine on Go');
  reset role;
  perform t_login('00000000-0000-0000-0000-00000000a11c');
  assert (select count(*) from reports) = 0, 'alice must not read bob''s report';
  perform t_must_fail('select * from moderators', 'read moderators');
  reset role;
  perform t_login('00000000-0000-0000-0000-00000000ad01');
  assert (select count(*) from reports) = 1, 'moderator must read reports';
  reset role;
  perform t_anon();
  perform t_must_fail(format('insert into reports (app_id, reason) values (%L, ''malware'')', app), 'anonymous report');
  assert (select count(*) from compatibility) = 1, 'compatibility is public for published apps';
  reset role;
end $$;

-- ---- 8. moderators can suspend; an owner cannot undo it --------------------------------------------------------------
do $$
declare app uuid;
begin
  select id into app from apps where slug = 'alice-demo';
  perform t_login('00000000-0000-0000-0000-00000000ad01');
  update apps set status = 'suspended', featured = true where id = app;
  reset role;
  perform t_login('00000000-0000-0000-0000-00000000a11c');
  perform t_must_fail(format('update apps set status = ''published'' where id = %L', app), 'owner un-suspended own app');
  reset role;
  perform t_anon();
  assert (select count(*) from apps) = 0, 'suspended app must disappear from the public';
  reset role;
end $$;

select 'ALL RLS TESTS PASSED' as result;
