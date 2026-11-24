-- =====================================================================
-- Lechon ordering app: Supabase schema (RECONSTRUCTED from the brief).
-- The original lechon_schema.sql (YES-5..YES-9) was not available, so this
-- file re-implements its documented requirements. If you have the original,
-- diff it against this file before replacing anything.
-- ASSUMPTIONS (not specified in the brief): status names, Asia/Manila
-- timezone for the 2-day notice rule, quote expiry set per quote by staff.
-- =====================================================================
create extension if not exists pgcrypto;

create table if not exists public.profiles (
  id          uuid primary key references auth.users(id) on delete cascade,
  first_name  text not null default '',
  last_name   text not null default '',
  phone       text,
  birthdate   date,
  address     text,
  role        text not null default 'customer' check (role in ('customer','staff','admin')),
  is_active   boolean not null default true,
  consent_at  timestamptz,
  created_at  timestamptz not null default now()
);

create table if not exists public.id_types (            -- YES-9: lookup table, not an enum
  code       text primary key,
  label      text not null,
  is_primary boolean not null default false,
  sort_order int  not null default 100,
  is_active  boolean not null default true
);

create table if not exists public.id_verifications (
  id                  uuid primary key default gen_random_uuid(),
  user_id             uuid not null references public.profiles(id) on delete cascade,
  id_type             text not null references public.id_types(code),
  id_number_encrypted text not null,
  file_path           text not null,
  status              text not null default 'pending' check (status in ('pending','approved','rejected')),
  rejection_reason    text,
  reviewed_by         uuid references public.profiles(id),
  reviewed_at         timestamptz,
  is_dummy            boolean not null default true,
  created_at          timestamptz not null default now()
);

create table if not exists public.products (
  id          uuid primary key default gen_random_uuid(),
  name        text not null unique,
  description text not null default '',
  is_active   boolean not null default true,
  sort_order  int not null default 100,
  created_at  timestamptz not null default now()
);

create table if not exists public.product_components (  -- YES-9: bundle contents
  product_id   uuid not null references public.products(id) on delete cascade,
  component_id uuid not null references public.products(id) on delete restrict,
  quantity     int not null default 1 check (quantity > 0),
  primary key (product_id, component_id),
  check (product_id <> component_id)
);

create table if not exists public.orders (
  id                    uuid primary key default gen_random_uuid(),
  customer_id           uuid not null references public.profiles(id) on delete restrict,
  status                text not null default 'pending_review'
    check (status in ('pending_review','quoted','accepted','declined','expired','paid',
                      'out_for_delivery','delivered','completed')),
  guest_count           int check (guest_count is null or guest_count > 0),
  notes                 text,
  received_confirmed_at timestamptz,
  created_at            timestamptz not null default now(),
  updated_at            timestamptz not null default now()
);

create table if not exists public.order_items (
  id                  uuid primary key default gen_random_uuid(),
  order_id            uuid not null references public.orders(id) on delete cascade,
  product_id          uuid not null references public.products(id) on delete restrict,
  quantity            int not null check (quantity > 0),
  unit_price_snapshot numeric(10,2) check (unit_price_snapshot is null or unit_price_snapshot >= 0)
);

create table if not exists public.deliveries (
  order_id        uuid primary key references public.orders(id) on delete cascade,
  delivery_date   date not null,
  delivery_time   time not null,
  recipient_name  text not null,
  recipient_phone text not null,
  address         text not null,
  landmark        text,
  instructions    text,
  delivery_fee    numeric(10,2) check (delivery_fee is null or delivery_fee >= 0),
  driver_name     text,
  delivered_at    timestamptz,
  sim_progress    int not null default 0 check (sim_progress between 0 and 100),
  constraint delivery_time_window check (delivery_time between time '05:00' and time '21:00')
);

create table if not exists public.quotes (
  id           uuid primary key default gen_random_uuid(),
  order_id     uuid not null references public.orders(id) on delete cascade,
  total_price  numeric(10,2) not null check (total_price >= 0),
  expires_at   timestamptz not null,
  status       text not null default 'active'
    check (status in ('active','accepted','declined','expired','superseded')),
  quoted_by    uuid references public.profiles(id),
  created_at   timestamptz not null default now(),
  responded_at timestamptz
);
create unique index if not exists one_active_quote_per_order on public.quotes(order_id) where status = 'active';

create table if not exists public.payments (
  id             uuid primary key default gen_random_uuid(),
  order_id       uuid not null references public.orders(id) on delete cascade,
  amount         numeric(10,2) not null check (amount >= 0),
  method         text not null check (method in ('simulated_card','cash','bank_transfer')),
  status         text not null default 'pending' check (status in ('pending','paid','failed')),
  simulated      boolean not null default true,
  failure_reason text,
  created_at     timestamptz not null default now(),
  paid_at        timestamptz
);

create table if not exists public.activity_logs (
  id         bigserial primary key,
  actor_id   uuid,
  action     text not null,
  table_name text,
  record_id  text,
  details    jsonb,
  created_at timestamptz not null default now()
);
create index if not exists activity_logs_created on public.activity_logs(created_at desc);
create index if not exists orders_customer on public.orders(customer_id);

-- delivery notice rule (YES-8): >= 2 days notice, Asia/Manila calendar days
create or replace function public.enforce_delivery_notice() returns trigger
language plpgsql as $$
begin
  if tg_op = 'INSERT' or new.delivery_date is distinct from old.delivery_date then
    if new.delivery_date < ((now() at time zone 'Asia/Manila')::date + 2) then
      raise exception 'Delivery requires at least 2 days notice' using errcode = '23514';
    end if;
  end if;
  return new;
end $$;
drop trigger if exists deliveries_notice on public.deliveries;
create trigger deliveries_notice before insert or update on public.deliveries
  for each row execute function public.enforce_delivery_notice();

create or replace function public.touch_updated_at() returns trigger language plpgsql as $$
begin new.updated_at = now(); return new; end $$;
drop trigger if exists orders_touch on public.orders;
create trigger orders_touch before update on public.orders for each row execute function public.touch_updated_at();

-- sign-up trigger: ALWAYS creates a customer (never trusts a role in metadata)
create or replace function public.handle_new_user() returns trigger
language plpgsql security definer set search_path = public as $$
begin
  insert into public.profiles (id, first_name, last_name, phone, birthdate, address, consent_at)
  values (new.id,
          coalesce(new.raw_user_meta_data->>'first_name',''),
          coalesce(new.raw_user_meta_data->>'last_name',''),
          nullif(new.raw_user_meta_data->>'phone',''),
          nullif(new.raw_user_meta_data->>'birthdate','')::date,
          nullif(new.raw_user_meta_data->>'address',''),
          case when (new.raw_user_meta_data->>'privacy_consent') = 'true' then now() end);
  return new;
end $$;
drop trigger if exists on_auth_user_created on auth.users;
create trigger on_auth_user_created after insert on auth.users
  for each row execute function public.handle_new_user();

-- RLS helpers: role is NULL when logged out or deactivated
create or replace function public.app_role() returns text
language sql stable security definer set search_path = public as $$
  select role from public.profiles where id = auth.uid() and is_active
$$;
create or replace function public.is_staff() returns boolean
language sql stable as $$ select coalesce(public.app_role() in ('staff','admin'), false) $$;
create or replace function public.is_admin() returns boolean
language sql stable as $$ select coalesce(public.app_role() = 'admin', false) $$;

-- Row Level Security on EVERY table
alter table public.profiles            enable row level security;
alter table public.id_types            enable row level security;
alter table public.id_verifications    enable row level security;
alter table public.products            enable row level security;
alter table public.product_components  enable row level security;
alter table public.orders              enable row level security;
alter table public.order_items         enable row level security;
alter table public.deliveries          enable row level security;
alter table public.quotes              enable row level security;
alter table public.payments            enable row level security;
alter table public.activity_logs       enable row level security;

create policy profiles_read  on public.profiles for select using ((id = auth.uid() and public.app_role() is not null) or public.is_staff());
create policy profiles_admin on public.profiles for all using (public.is_admin()) with check (public.is_admin());

create policy id_types_read    on public.id_types for select using (is_active or public.is_admin());
create policy id_types_admin   on public.id_types for all using (public.is_admin()) with check (public.is_admin());
create policy products_read    on public.products for select using (is_active or public.is_staff());
create policy products_admin   on public.products for all using (public.is_admin()) with check (public.is_admin());
create policy components_read  on public.product_components for select using (true);
create policy components_admin on public.product_components for all using (public.is_admin()) with check (public.is_admin());

create policy idv_customer_read   on public.id_verifications for select using (user_id = auth.uid() and public.app_role() is not null);
create policy idv_customer_insert on public.id_verifications for insert
  with check (user_id = auth.uid() and public.app_role() = 'customer'
              and status = 'pending' and reviewed_by is null and reviewed_at is null);
create policy idv_staff_read      on public.id_verifications for select using (public.is_staff());
create policy idv_staff_review    on public.id_verifications for update using (public.is_staff()) with check (public.is_staff());

create policy orders_customer_read   on public.orders for select using (customer_id = auth.uid() and public.app_role() is not null);
create policy orders_customer_insert on public.orders for insert
  with check (customer_id = auth.uid() and public.app_role() = 'customer' and status = 'pending_review');
create policy orders_staff           on public.orders for all using (public.is_staff()) with check (public.is_staff());

create policy items_customer_read on public.order_items for select
  using (exists (select 1 from public.orders o where o.id = order_id and o.customer_id = auth.uid() and public.app_role() is not null));
create policy items_customer_insert on public.order_items for insert
  with check (unit_price_snapshot is null and public.app_role() = 'customer' and exists
    (select 1 from public.orders o where o.id = order_id and o.customer_id = auth.uid() and o.status = 'pending_review'));
create policy items_staff on public.order_items for all using (public.is_staff()) with check (public.is_staff());

create policy deliveries_customer_read on public.deliveries for select
  using (exists (select 1 from public.orders o where o.id = order_id and o.customer_id = auth.uid() and public.app_role() is not null));
create policy deliveries_customer_insert on public.deliveries for insert
  with check (delivery_fee is null and driver_name is null and delivered_at is null and sim_progress = 0
    and public.app_role() = 'customer' and exists
    (select 1 from public.orders o where o.id = order_id and o.customer_id = auth.uid() and o.status = 'pending_review'));
create policy deliveries_staff on public.deliveries for all using (public.is_staff()) with check (public.is_staff());

create policy quotes_customer_read on public.quotes for select
  using (exists (select 1 from public.orders o where o.id = order_id and o.customer_id = auth.uid() and public.app_role() is not null));
create policy quotes_staff on public.quotes for all using (public.is_staff()) with check (public.is_staff());
create policy payments_customer_read on public.payments for select
  using (exists (select 1 from public.orders o where o.id = order_id and o.customer_id = auth.uid() and public.app_role() is not null));
create policy payments_staff on public.payments for all using (public.is_staff()) with check (public.is_staff());

create policy logs_admin_read   on public.activity_logs for select using (public.is_admin());
create policy logs_staff_insert on public.activity_logs for insert with check (public.is_staff());

-- private ID storage
insert into storage.buckets (id, name, public) values ('id-uploads','id-uploads', false)
on conflict (id) do update set public = false;
create policy id_upload_own_insert on storage.objects for insert
  with check (bucket_id = 'id-uploads' and public.app_role() is not null
              and (storage.foldername(name))[1] = auth.uid()::text);
create policy id_upload_own_read on storage.objects for select
  using (bucket_id = 'id-uploads' and ((storage.foldername(name))[1] = auth.uid()::text or public.is_staff()));

-- seed data
insert into public.id_types (code,label,is_primary,sort_order) values
 ('birth_certificate','Birth Certificate',true,1),
 ('baptismal_certificate','Baptismal Certificate',false,10),
 ('drivers_license','Driver''s License',false,20),
 ('passport','Passport',false,30),
 ('philsys','PhilSys ID / ePhilID',false,40),
 ('prc','PRC Card',false,50),
 ('sss','SSS Digitized ID',false,60),
 ('seamans_book','Seaman''s Book',false,70),
 ('umid','UMID Card',false,80)
on conflict (code) do nothing;

insert into public.products (name, description, sort_order) values
 ('Full Lechon','Whole roasted pig. Includes Dinuguan and Chicharon Bulaklak.',1),
 ('Lechon Belly','Rolled, herb-stuffed pork belly with crackling skin.',2),
 ('Chicharon Bulaklak','Crispy ruffle-fat chicharon.',3),
 ('Dinuguan','Pork blood stew simmered in vinegar and spices.',4)
on conflict (name) do nothing;

insert into public.product_components (product_id, component_id, quantity)
select f.id, c.id, 1 from public.products f, public.products c
where f.name = 'Full Lechon' and c.name in ('Dinuguan','Chicharon Bulaklak')
on conflict do nothing;
