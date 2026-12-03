#!/usr/bin/env bash
# Applies the store migration to a THROWAWAY local PostgreSQL database (with Supabase-like stubs) and runs the
# RLS tests. Run as root inside WSL:  wsl -u root -- bash backend/supabase/tests/run.sh
set -euo pipefail
HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
V="$(ls /usr/lib/postgresql | sort -n | tail -1)"
pg_lsclusters | grep -q online || pg_ctlcluster "$V" main start
sleep 2
PSQL=(su postgres -c)
run() { su postgres -c "psql -X -q -v ON_ERROR_STOP=1 $*"; }
run "-d postgres -c 'drop database if exists pacific_test'"
run "-d postgres -c 'create database pacific_test'"
# Roles are cluster-wide: create them only if missing.
run "-d postgres -c \"do \\\$\\\$ begin
  if not exists (select 1 from pg_roles where rolname='anon') then create role anon nologin; end if;
  if not exists (select 1 from pg_roles where rolname='authenticated') then create role authenticated nologin; end if;
  if not exists (select 1 from pg_roles where rolname='service_role') then create role service_role nologin bypassrls; end if;
end \\\$\\\$;\""
TMP="$(mktemp -d)"; chmod 755 "$TMP"
cat > "$TMP/stub.sql" <<'SQL'
-- Minimal stand-in for Supabase's auth schema: just enough for the migration and the tests.
create schema auth;
create table auth.users (id uuid primary key default gen_random_uuid());
create function auth.uid() returns uuid language sql stable
  as $$ select nullif(current_setting('request.jwt.claim.sub', true), '')::uuid $$;
grant usage on schema auth, public to anon, authenticated;
grant execute on function auth.uid() to anon, authenticated;
SQL
cp "$HERE/../migrations/0001_pacific_store.sql" "$TMP/migration.sql"; cp "$HERE/rls_test.sql" "$TMP/tests.sql"
chmod 644 "$TMP"/*.sql
echo "== stub auth schema";   run "-d pacific_test -f $TMP/stub.sql"
echo "== migration 0001";     run "-d pacific_test -f $TMP/migration.sql"
echo "== RLS tests";          run "-d pacific_test -f $TMP/tests.sql"
echo "== tables with RLS enabled / total:"
run "-d pacific_test -At -c \"select count(*) filter (where relrowsecurity) || ' / ' || count(*) from pg_class c join pg_namespace n on n.oid=c.relnamespace where n.nspname='public' and c.relkind='r'\""
rm -rf "$TMP"
