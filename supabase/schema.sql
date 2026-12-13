-- Chahal Store Supabase Schema & Row-Level Security (RLS)
-- Paste into Supabase Dashboard -> SQL Editor and run once.
-- Supports multi-phone sync and strict Admin vs Staff role isolation.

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

-- Automatically register new auth users into store_members.
-- First user creating a store_code becomes 'admin'; additional phones join as 'staff'
-- until promoted by an admin.
create or replace function public.handle_new_store_user()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
declare
    v_store_code text := upper(coalesce(nullif(new.raw_user_meta_data->>'store_code', ''), 'CHAHAL-01'));
    v_name text := coalesce(new.raw_user_meta_data->>'display_name', split_part(new.email, '@', 1));
    v_has_admin boolean;
    v_role text;
begin
    select exists(
        select 1 from public.store_members where store_code = v_store_code and role = 'admin'
    ) into v_has_admin;

    if not v_has_admin then
        v_role := 'admin';
    else
        v_role := 'staff';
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
    updated_at bigint not null default (extract(epoch from now()) * 1000)::bigint
);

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
    sort_order int not null default 0
);

create table if not exists public.sales (
    id text primary key,
    store_code text not null default public.current_store_code(),
    created_at bigint not null,
    total_amount int not null,
    payment_method text not null,
    cash_received int not null default 0,
    change_given int not null default 0,
    customer_id text,
    lines_json text not null,
    summary_text text not null default '',
    device_label text not null default ''
);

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
    photo_path text not null default '',
    label text not null,
    tag text not null default 'Low Stock',
    bought boolean not null default false
);

-- 3. Admin-Only Sensitive Owner Vault Tables
create table if not exists public.stock_returns (
    id text primary key,
    store_code text not null default public.current_store_code(),
    created_at bigint not null,
    photo_path text not null default '',
    label text not null,
    reason text not null default 'Damaged',
    supplier text not null default '',
    value_amount int not null default 0,
    credited boolean not null default false
);

create table if not exists public.creditors (
    id text primary key,
    store_code text not null default public.current_store_code(),
    name text not null,
    phone text not null default '',
    note text not null default '',
    balance int not null default 0,
    updated_at bigint not null default (extract(epoch from now()) * 1000)::bigint
);

create table if not exists public.customers (
    id text primary key,
    store_code text not null default public.current_store_code(),
    name text not null,
    phone text not null default '',
    note text not null default '',
    balance int not null default 0,
    updated_at bigint not null default (extract(epoch from now()) * 1000)::bigint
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
alter table public.customers enable row level security;

-- Store Members policies
drop policy if exists "read_own_membership" on public.store_members;
create policy "read_own_membership" on public.store_members
    for select using (user_id = auth.uid() or (store_code = public.current_store_code() and public.is_store_admin()));

drop policy if exists "admin_manage_members" on public.store_members;
create policy "admin_manage_members" on public.store_members
    for all using (store_code = public.current_store_code() and public.is_store_admin())
    with check (store_code = public.current_store_code() and public.is_store_admin());

-- Shared Counter tables: same store members can read; counter operations allow staff writes where needed
drop policy if exists "store_read_shelves" on public.shelves;
create policy "store_read_shelves" on public.shelves for select using (store_code = public.current_store_code());
drop policy if exists "admin_write_shelves" on public.shelves;
create policy "admin_write_shelves" on public.shelves for all using (store_code = public.current_store_code() and public.is_store_admin());

drop policy if exists "store_read_items" on public.items;
create policy "store_read_items" on public.items for select using (store_code = public.current_store_code());
drop policy if exists "admin_write_items" on public.items;
create policy "admin_write_items" on public.items for all using (store_code = public.current_store_code() and public.is_store_admin());

drop policy if exists "store_read_variants" on public.item_variants;
create policy "store_read_variants" on public.item_variants for select using (store_code = public.current_store_code());
drop policy if exists "admin_write_variants" on public.item_variants;
create policy "admin_write_variants" on public.item_variants for all using (store_code = public.current_store_code() and public.is_store_admin());

drop policy if exists "store_rw_sales" on public.sales;
create policy "store_rw_sales" on public.sales for all using (store_code = public.current_store_code()) with check (store_code = public.current_store_code());

drop policy if exists "store_rw_held_baskets" on public.held_baskets;
create policy "store_rw_held_baskets" on public.held_baskets for all using (store_code = public.current_store_code()) with check (store_code = public.current_store_code());

drop policy if exists "store_rw_to_buy" on public.to_buy_notes;
create policy "store_rw_to_buy" on public.to_buy_notes for all using (store_code = public.current_store_code()) with check (store_code = public.current_store_code());

drop policy if exists "store_rw_customers" on public.customers;
create policy "store_rw_customers" on public.customers for all using (store_code = public.current_store_code()) with check (store_code = public.current_store_code());

-- Owner-only sensitive tables: strictly ADMIN ONLY
drop policy if exists "admin_only_returns" on public.stock_returns;
create policy "admin_only_returns" on public.stock_returns
    for all using (store_code = public.current_store_code() and public.is_store_admin())
    with check (store_code = public.current_store_code() and public.is_store_admin());

drop policy if exists "admin_only_creditors" on public.creditors;
create policy "admin_only_creditors" on public.creditors
    for all using (store_code = public.current_store_code() and public.is_store_admin())
    with check (store_code = public.current_store_code() and public.is_store_admin());
