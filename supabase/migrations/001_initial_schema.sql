-- Masroofy — Supabase PostgreSQL Initial Schema & Row Level Security (RLS)
-- Stage 4.1: Structured financial records only (NEVER upload raw SMS bodies by default)

create extension if not exists "pgcrypto";

-- 1. Financial Accounts
create table if not exists public.financial_accounts (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null references auth.users(id) on delete cascade,
    name text not null,
    provider text not null default 'OTHER',
    account_type text not null default 'WALLET',
    currency text not null default 'EGP',
    masked_identifier text,
    opening_balance_minor bigint,
    opening_balance_date timestamptz,
    credit_limit_minor bigint,
    is_archived boolean not null default false,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

create index if not exists idx_accounts_user_id on public.financial_accounts(user_id);

-- 2. Categories
create table if not exists public.categories (
    id text not null,
    user_id uuid not null references auth.users(id) on delete cascade,
    name_ar text not null,
    kind text not null check (kind in ('EXPENSE', 'INCOME', 'TRANSFER')),
    icon_key text not null default 'more_horiz',
    is_system boolean not null default false,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    primary key (user_id, id)
);

-- 3. Transactions (positive amount_minor, direction carries sign, no raw SMS body)
create table if not exists public.transactions (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null references auth.users(id) on delete cascade,
    account_id uuid not null references public.financial_accounts(id) on delete restrict,
    type text not null default 'PURCHASE',
    direction text not null check (direction in ('IN', 'OUT')),
    amount_minor bigint not null check (amount_minor >= 0),
    currency text not null default 'EGP',
    occurred_at timestamptz not null default now(),
    counterparty_name text,
    counterparty_identifier text,
    reference_number text,
    balance_after_minor bigint,
    category_id text,
    transfer_group_id uuid,
    source text not null default 'MANUAL',
    review_status text not null default 'CONFIRMED' check (review_status in ('CONFIRMED', 'NEEDS_REVIEW', 'REJECTED', 'VOIDED')),
    parser_id text,
    parser_version int,
    source_fingerprint text,
    notes text,
    version int not null default 1,
    deleted_at timestamptz,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

create index if not exists idx_transactions_user_occurred on public.transactions(user_id, occurred_at desc);
create index if not exists idx_transactions_account on public.transactions(account_id);
create unique index if not exists idx_transactions_idempotency
    on public.transactions(user_id, source_fingerprint)
    where source_fingerprint is not null;

-- ============================================================================
-- Row Level Security (RLS) — Mandatory for every user-owned table
-- ============================================================================

alter table public.financial_accounts enable row level security;
alter table public.categories enable row level security;
alter table public.transactions enable row level security;

-- financial_accounts policies
create policy "Users can view own accounts"
    on public.financial_accounts for select
    using (auth.uid() = user_id);

create policy "Users can insert own accounts"
    on public.financial_accounts for insert
    with check (auth.uid() = user_id);

create policy "Users can update own accounts"
    on public.financial_accounts for update
    using (auth.uid() = user_id)
    with check (auth.uid() = user_id);

create policy "Users can delete own accounts"
    on public.financial_accounts for delete
    using (auth.uid() = user_id);

-- categories policies
create policy "Users can view own categories"
    on public.categories for select
    using (auth.uid() = user_id);

create policy "Users can insert own categories"
    on public.categories for insert
    with check (auth.uid() = user_id);

create policy "Users can update own categories"
    on public.categories for update
    using (auth.uid() = user_id)
    with check (auth.uid() = user_id);

create policy "Users can delete own categories"
    on public.categories for delete
    using (auth.uid() = user_id);

-- transactions policies
create policy "Users can view own transactions"
    on public.transactions for select
    using (auth.uid() = user_id);

create policy "Users can insert own transactions"
    on public.transactions for insert
    with check (auth.uid() = user_id);

create policy "Users can update own transactions"
    on public.transactions for update
    using (auth.uid() = user_id)
    with check (auth.uid() = user_id);

create policy "Users can delete own transactions"
    on public.transactions for delete
    using (auth.uid() = user_id);
