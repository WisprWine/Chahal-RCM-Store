-- Chahal Store Supabase Schema & Row-Level Security (RLS)
-- Supports full 2-way multi-phone sync, Storage photos bucket, and Admin vs Staff role isolation.

create extension if not exists "pgcrypto";

-- 1. Store Memberships (drives Admin vs Staff access; non-admins never access Owner tables)
create table if not exists public.store_members (
    user_id uuid primary key references auth.users(id) on delete cascade,
    store_code text not null,
    role text not null check (role in ('admin', 'staff')) default 'staff',
    display_name text not null default '',
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

create index if not exists idx_store_members_code on public.store_members (store_code);

create or replace function public.current_store_code()
returns text
language sql
stable
security definer
set search_path = public
as $$
    select store_code from public.store_members where user_id = auth.uid() limit 1;
$$;

create or replace function public.is_store_admin()
returns boolean
language sql
stable
security definer
set search_path = public
as $$
    select exists (
        select 1 from public.store_members
        where user_id = auth.uid() and role = 'admin'
    );
$$;

create or replace function public.handle_new_store_user()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
declare
    v_store_code text := upper(coalesce(nullif(new.raw_user_meta_data->>'store_code', ''), 'CHAHAL-01'));
    v_name text := coalesce(new.raw_user_meta_data->>'display_name', split_part(new.email, '@', 1));
    v_explicit_role text := lower(coalesce(nullif(new.raw_user_meta_data->>'role', ''), ''));
    v_has_admin boolean;
    v_role text;
begin
    if v_explicit_role in ('admin', 'staff') then
        v_role := v_explicit_role;
    else
        select exists(
            select 1 from public.store_members where store_code = v_store_code and role = 'admin'
        ) into v_has_admin;
        v_role := case when not v_has_admin then 'admin' else 'staff' end;
    end if;

    insert into public.store_members (user_id, store_code, role, display_name)
    values (new.id, v_store_code, v_role, v_name)
    on conflict (user_id) do nothing;

    return new;
end;
$$;

drop trigger if exists on_auth_user_created_store_member on auth.users;
create trigger on_auth_user_created_store_member
    after insert on auth.users
    for each row execute function public.handle_new_store_user();

-- 2. Shared Counter & Operations Tables
create table if not exists public.shelves (
    id text primary key,
    store_code text not null default public.current_store_code(),
    name_en text not null,
    name_pa text not null default '',
    sort_order int not null default 0,
    deleted boolean not null default false,
    updated_at bigint not null default (extract(epoch from now()) * 1000)::bigint
);
alter table public.shelves add column if not exists deleted boolean not null default false;

create table if not exists public.items (
    id text primary key,
    store_code text not null default public.current_store_code(),
    shelf_id text not null,
    main_name text not null,
    alt_names text not null default '',
    pricing_type text not null,
    selling_price int not null default 0,
    wholesale_cost int,
    unit_label text not null default '',
    barcode text,
    photo_path text not null default '',
    favorite boolean not null default false,
    archived boolean not null default false,
    updated_at bigint not null default (extract(epoch from now()) * 1000)::bigint
);

create table if not exists public.item_variants (
    id text primary key,
    store_code text not null default public.current_store_code(),
    item_id text not null references public.items(id) on delete cascade,
    label text not null,
    selling_price int not null,
    wholesale_cost int,
    barcode text,
    sort_order int not null default 0,
    updated_at bigint not null default (extract(epoch from now()) * 1000)::bigint
);
alter table public.item_variants add column if not exists updated_at bigint not null default (extract(epoch from now()) * 1000)::bigint;

create table if not exists public.sales (
    id text primary key,
    store_code text not null default public.current_store_code(),
    created_at bigint not null,
    total_amount int not null,
    estimated_cost int not null default 0,
    payment_method text not null,
    cash_received int not null default 0,
    change_given int not null default 0,
    customer_id text,
    lines_json text not null,
    summary_text text not null default '',
    device_label text not null default ''
);
alter table public.sales add column if not exists estimated_cost int not null default 0;

create table if not exists public.held_baskets (
    id text primary key,
    store_code text not null default public.current_store_code(),
    created_at bigint not null,
    total_amount int not null,
    item_count int not null,
    lines_json text not null,
    note text not null default ''
);

create table if not exists public.to_buy_notes (
    id text primary key,
    store_code text not null default public.current_store_code(),
    created_at bigint not null,
    updated_at bigint not null default (extract(epoch from now()) * 1000)::bigint,
    photo_path text not null default '',
    label text not null,
    tag text not null default 'Low Stock',
    created_by text not null default 'Counter',
    bought boolean not null default false,
    deleted boolean not null default false
);
alter table public.to_buy_notes add column if not exists updated_at bigint not null default (extract(epoch from now()) * 1000)::bigint;
alter table public.to_buy_notes add column if not exists created_by text not null default 'Counter';
alter table public.to_buy_notes add column if not exists deleted boolean not null default false;

create table if not exists public.customers (
    id text primary key,
    store_code text not null default public.current_store_code(),
    name text not null,
    phone text not null default '',
    note text not null default '',
    notebook_page text not null default '',
    balance int not null default 0,
    deleted boolean not null default false,
    updated_at bigint not null default (extract(epoch from now()) * 1000)::bigint
);
alter table public.customers add column if not exists notebook_page text not null default '';
alter table public.customers add column if not exists deleted boolean not null default false;

create table if not exists public.tab_entries (
    id text primary key,
    store_code text not null default public.current_store_code(),
    customer_id text not null,
    amount_delta int not null,
    note text not null default '',
    recorded_by text not null default 'Counter',
    created_at bigint not null
);

-- 3. Admin-Only Sensitive Owner Vault Tables
create table if not exists public.stock_returns (
    id text primary key,
    store_code text not null default public.current_store_code(),
    created_at bigint not null,
    updated_at bigint not null default (extract(epoch from now()) * 1000)::bigint,
    photo_path text not null default '',
    label text not null,
    reason text not null default 'Damaged',
    supplier text not null default '',
    value_amount int not null default 0,
    credited boolean not null default false,
    deleted boolean not null default false
);
alter table public.stock_returns add column if not exists updated_at bigint not null default (extract(epoch from now()) * 1000)::bigint;
alter table public.stock_returns add column if not exists deleted boolean not null default false;

create table if not exists public.creditors (
    id text primary key,
    store_code text not null default public.current_store_code(),
    name text not null,
    phone text not null default '',
    note text not null default '',
    notebook_page text not null default '',
    balance int not null default 0,
    deleted boolean not null default false,
    updated_at bigint not null default (extract(epoch from now()) * 1000)::bigint
);
alter table public.creditors add column if not exists notebook_page text not null default '';
alter table public.creditors add column if not exists deleted boolean not null default false;

create table if not exists public.creditor_txns (
    id text primary key,
    store_code text not null default public.current_store_code(),
    creditor_id text not null,
    amount_delta int not null,
    note text not null default '',
    created_at bigint not null
);

-- 4. Enable Row Level Security across every table
alter table public.store_members enable row level security;
alter table public.shelves enable row level security;
alter table public.items enable row level security;
alter table public.item_variants enable row level security;
alter table public.sales enable row level security;
alter table public.held_baskets enable row level security;
alter table public.to_buy_notes enable row level security;
alter table public.stock_returns enable row level security;
alter table public.creditors enable row level security;
alter table public.creditor_txns enable row level security;
alter table public.customers enable row level security;
alter table public.tab_entries enable row level security;

-- Store Members policies
drop policy if exists "read_own_membership" on public.store_members;
create policy "read_own_membership" on public.store_members
    for select using (user_id = auth.uid() or (store_code = public.current_store_code() and public.is_store_admin()));

drop policy if exists "admin_manage_members" on public.store_members;
create policy "admin_manage_members" on public.store_members
    for all using (store_code = public.current_store_code() and public.is_store_admin())
    with check (store_code = public.current_store_code() and public.is_store_admin());

-- Shared Counter tables
drop policy if exists "store_read_shelves" on public.shelves;
create policy "store_read_shelves" on public.shelves for select using (store_code = public.current_store_code());
drop policy if exists "admin_write_shelves" on public.shelves;
create policy "admin_write_shelves" on public.shelves for all using (store_code = public.current_store_code() and public.is_store_admin()) with check (store_code = public.current_store_code() and public.is_store_admin());

drop policy if exists "store_read_items" on public.items;
create policy "store_read_items" on public.items for select using (store_code = public.current_store_code());
drop policy if exists "admin_write_items" on public.items;
create policy "admin_write_items" on public.items for all using (store_code = public.current_store_code() and public.is_store_admin()) with check (store_code = public.current_store_code() and public.is_store_admin());

drop policy if exists "store_read_variants" on public.item_variants;
create policy "store_read_variants" on public.item_variants for select using (store_code = public.current_store_code());
drop policy if exists "admin_write_variants" on public.item_variants;
create policy "admin_write_variants" on public.item_variants for all using (store_code = public.current_store_code() and public.is_store_admin()) with check (store_code = public.current_store_code() and public.is_store_admin());

drop policy if exists "store_rw_sales" on public.sales;
create policy "store_rw_sales" on public.sales for all using (store_code = public.current_store_code()) with check (store_code = public.current_store_code());

drop policy if exists "store_rw_held_baskets" on public.held_baskets;
create policy "store_rw_held_baskets" on public.held_baskets for all using (store_code = public.current_store_code()) with check (store_code = public.current_store_code());

drop policy if exists "store_rw_to_buy" on public.to_buy_notes;
create policy "store_rw_to_buy" on public.to_buy_notes for all using (store_code = public.current_store_code()) with check (store_code = public.current_store_code());

drop policy if exists "store_rw_customers" on public.customers;
create policy "store_rw_customers" on public.customers for all using (store_code = public.current_store_code()) with check (store_code = public.current_store_code());

drop policy if exists "store_rw_tab_entries" on public.tab_entries;
create policy "store_rw_tab_entries" on public.tab_entries for all using (store_code = public.current_store_code()) with check (store_code = public.current_store_code());

-- Owner-only sensitive tables: strictly ADMIN ONLY
drop policy if exists "admin_only_returns" on public.stock_returns;
create policy "admin_only_returns" on public.stock_returns
    for all using (store_code = public.current_store_code() and public.is_store_admin())
    with check (store_code = public.current_store_code() and public.is_store_admin());

drop policy if exists "admin_only_creditors" on public.creditors;
create policy "admin_only_creditors" on public.creditors
    for all using (store_code = public.current_store_code() and public.is_store_admin())
    with check (store_code = public.current_store_code() and public.is_store_admin());

drop policy if exists "admin_only_creditor_txns" on public.creditor_txns;
create policy "admin_only_creditor_txns" on public.creditor_txns
    for all using (store_code = public.current_store_code() and public.is_store_admin())
    with check (store_code = public.current_store_code() and public.is_store_admin());

-- 5. Supabase Storage Bucket for compressed WebP product / to-buy / return photos
insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values ('chahal-media', 'chahal-media', false, 5242880, array['image/webp', 'image/jpeg', 'image/png'])
on conflict (id) do nothing;

drop policy if exists "store_media_read" on storage.objects;
create policy "store_media_read" on storage.objects
    for select to authenticated
    using (bucket_id = 'chahal-media' and split_part(name, '/', 1) = public.current_store_code());

drop policy if exists "store_media_write" on storage.objects;
create policy "store_media_write" on storage.objects
    for insert to authenticated
    with check (bucket_id = 'chahal-media' and split_part(name, '/', 1) = public.current_store_code());

drop policy if exists "store_media_update" on storage.objects;
create policy "store_media_update" on storage.objects
    for update to authenticated
    using (bucket_id = 'chahal-media' and split_part(name, '/', 1) = public.current_store_code())
    with check (bucket_id = 'chahal-media' and split_part(name, '/', 1) = public.current_store_code());
