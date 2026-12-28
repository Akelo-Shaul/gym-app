-- The backup of everyone's plan, workouts and logs. Each person can only reach their own rows.
-- The app keeps everything on the phone and copies it here, so this table only has to store and merge it.

create table public.backup (
  owner uuid not null default auth.uid() references auth.users (id) on delete cascade,
  kind text not null check (kind in ('settings', 'workout', 'session')),
  id text not null check (length(id) between 1 and 100),
  -- null: deleted on a phone, so that the other phones delete it too
  data jsonb check (pg_column_size(data) < 200000),
  -- When it changed, in milliseconds by the clock of the phone. The later change wins.
  updated bigint not null,
  -- Grows with every change, so that a phone can ask for what is new.
  version bigint not null,
  primary key (owner, kind, id)
);

create index backup_version on public.backup (owner, version);
create sequence public.backup_version_number;

create function public.merge_backup() returns trigger
language plpgsql security definer set search_path = '' as $$
begin
  -- One writer at a time per person. Otherwise a phone could see version 8 before 7 and never get 7.
  perform pg_advisory_xact_lock(hashtextextended(new.owner::text, 0));
  -- A phone whose clock is years ahead must not win forever.
  new.updated := least(new.updated, (extract(epoch from clock_timestamp()) * 1000)::bigint + 300000);
  if tg_op = 'UPDATE' then
    if new.updated < old.updated or (new.updated = old.updated and new.data is not distinct from old.data) then
      return null;
    end if;
  end if;
  new.version := nextval('public.backup_version_number');
  return new;
end $$;

create trigger merge_backup before insert or update on public.backup
for each row execute function public.merge_backup();

alter table public.backup enable row level security;

create policy "Read your own" on public.backup for select to authenticated using ((select auth.uid()) = owner);
create policy "Add your own" on public.backup for insert to authenticated with check ((select auth.uid()) = owner);
create policy "Change your own" on public.backup for update to authenticated
  using ((select auth.uid()) = owner) with check ((select auth.uid()) = owner);

-- Google Play asks that people can delete their account in the app. The backup goes with it.
create function public.delete_account() returns void
language sql security definer set search_path = '' as $$
  delete from auth.users where id = (select auth.uid());
$$;

revoke all on public.backup from anon, authenticated;
revoke all on sequence public.backup_version_number from anon, authenticated;
revoke all on function public.merge_backup() from public, anon, authenticated;
revoke all on function public.delete_account() from public, anon;
grant select, insert, update on public.backup to authenticated;
grant execute on function public.delete_account() to authenticated;
