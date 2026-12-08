create table if not exists public.rpm_snapshots (
  user_id uuid primary key references auth.users(id) on delete cascade,
  payload jsonb not null,
  updated_at timestamptz not null default now()
);
alter table public.rpm_snapshots enable row level security;
revoke all on public.rpm_snapshots from anon;
grant select, insert, update on public.rpm_snapshots to authenticated;
drop policy if exists rpm_select_own on public.rpm_snapshots;
create policy rpm_select_own on public.rpm_snapshots for select to authenticated using ((select auth.uid()) = user_id);
drop policy if exists rpm_insert_own on public.rpm_snapshots;
create policy rpm_insert_own on public.rpm_snapshots for insert to authenticated with check ((select auth.uid()) = user_id);
drop policy if exists rpm_update_own on public.rpm_snapshots;
create policy rpm_update_own on public.rpm_snapshots for update to authenticated using ((select auth.uid()) = user_id) with check ((select auth.uid()) = user_id);
