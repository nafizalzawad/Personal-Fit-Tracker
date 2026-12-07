-- Fit Tracker by Zawad - Full Cloud Schema (Supabase Postgres)
-- Safe to re-run in Supabase Dashboard -> SQL Editor -> New Query

create table if not exists public.devices (
    mac text primary key,
    name text not null,
    device_number text,
    firmware_version text,
    battery_percent integer,
    last_synced_at timestamptz not null default now()
);

create table if not exists public.health_samples (
    id bigint generated always as identity primary key,
    device_mac text not null references public.devices(mac) on delete cascade,
    recorded_at text not null,
    date text not null,
    heart_rate integer not null default 0,
    steps integer not null default 0,
    calories double precision not null default 0,
    distance_km double precision not null default 0,
    bp_high integer not null default 0,
    bp_low integer not null default 0,
    temp_one integer not null default 0,
    temp_two integer not null default 0,
    wear_state integer not null default 0,
    created_at timestamptz not null default now(),
    unique (device_mac, recorded_at)
);

create table if not exists public.sleep_sessions (
    id bigint generated always as identity primary key,
    device_mac text not null references public.devices(mac) on delete cascade,
    date text not null,
    sleep_down text not null,
    sleep_up text not null,
    total_min integer not null default 0,
    deep_min integer not null default 0,
    light_min integer not null default 0,
    other_min integer not null default 0,
    wake_count integer not null default 0,
    sleep_quality integer not null default 0,
    sleep_line text,
    created_at timestamptz not null default now(),
    unique (device_mac, date, sleep_down)
);

create table if not exists public.hrv_samples (
    id bigint generated always as identity primary key,
    device_mac text not null references public.devices(mac) on delete cascade,
    recorded_at text not null,
    date text not null,
    hrv_value integer not null default 0,
    day_score integer not null default 0,
    rates_csv text,
    temp_one integer not null default 0,
    created_at timestamptz not null default now(),
    unique (device_mac, recorded_at)
);

create table if not exists public.spo2_samples (
    id bigint generated always as identity primary key,
    device_mac text not null references public.devices(mac) on delete cascade,
    recorded_at text not null,
    date text not null,
    spo2_value integer not null default 0,
    heart_rate integer not null default 0,
    respiration_rate integer not null default 0,
    cardiac_load integer not null default 0,
    hr_variation integer not null default 0,
    temp_one integer not null default 0,
    created_at timestamptz not null default now(),
    unique (device_mac, recorded_at)
);

create table if not exists public.temperature_samples (
    id bigint generated always as identity primary key,
    device_mac text not null references public.devices(mac) on delete cascade,
    recorded_at text not null,
    date text not null,
    temperature_c double precision not null default 0,
    base_temperature_c double precision not null default 0,
    created_at timestamptz not null default now(),
    unique (device_mac, recorded_at)
);

create table if not exists public.daily_journal (
    id bigint generated always as identity primary key,
    device_mac text not null references public.devices(mac) on delete cascade,
    date text not null,
    caffeine boolean not null default false,
    alcohol boolean not null default false,
    late_meal boolean not null default false,
    hydration boolean not null default false,
    creatine boolean not null default false,
    high_stress boolean not null default false,
    custom_tags_json text not null default '[]',
    notes text not null default '',
    updated_at timestamptz not null default now(),
    unique (device_mac, date)
);

alter table public.daily_journal add column if not exists custom_tags_json text not null default '[]';

create table if not exists public.workouts (
    id bigint generated always as identity primary key,
    device_mac text not null references public.devices(mac) on delete cascade,
    date text not null,
    started_at text not null,
    ended_at text not null,
    activity_type text not null,
    duration_min integer not null default 0,
    avg_hr integer not null default 0,
    max_hr integer not null default 0,
    strain_added double precision not null default 0,
    calories double precision not null default 0,
    exercises_json text not null default '[]',
    notes text not null default '',
    created_at timestamptz not null default now(),
    unique (device_mac, started_at)
);

create table if not exists public.nutrition_logs (
    id bigint generated always as identity primary key,
    device_mac text not null references public.devices(mac) on delete cascade,
    date text not null,
    water_ml integer not null default 0,
    calories integer not null default 0,
    protein_g integer not null default 0,
    carbs_g integer not null default 0,
    fat_g integer not null default 0,
    updated_at timestamptz not null default now(),
    unique (device_mac, date)
);

create table if not exists public.daily_scores (
    id bigint generated always as identity primary key,
    device_mac text not null references public.devices(mac) on delete cascade,
    date text not null,
    recovery_pct integer not null default 0,
    strain_score double precision not null default 0,
    sleep_perf_pct integer not null default 0,
    rhr_bpm integer not null default 0,
    hrv_ms integer not null default 0,
    resp_rate double precision not null default 0,
    spo2_avg double precision not null default 0,
    skin_temp_c double precision not null default 0,
    steps_total integer not null default 0,
    calories_total double precision not null default 0,
    updated_at timestamptz not null default now(),
    unique (device_mac, date)
);

-- Indexes
create index if not exists idx_health_samples_date on public.health_samples (device_mac, date desc);
create index if not exists idx_sleep_sessions_date on public.sleep_sessions (device_mac, date desc);
create index if not exists idx_hrv_samples_date on public.hrv_samples (device_mac, date desc);
create index if not exists idx_spo2_samples_date on public.spo2_samples (device_mac, date desc);
create index if not exists idx_temp_samples_date on public.temperature_samples (device_mac, date desc);
create index if not exists idx_workouts_date on public.workouts (device_mac, date desc);
create index if not exists idx_daily_scores_date on public.daily_scores (device_mac, date desc);

alter table public.devices enable row level security;
alter table public.health_samples enable row level security;
alter table public.sleep_sessions enable row level security;
alter table public.hrv_samples enable row level security;
alter table public.spo2_samples enable row level security;
alter table public.temperature_samples enable row level security;
alter table public.daily_journal enable row level security;
alter table public.workouts enable row level security;
alter table public.nutrition_logs enable row level security;
alter table public.daily_scores enable row level security;

drop policy if exists "allow_all_devices" on public.devices;
drop policy if exists "allow_all_health_samples" on public.health_samples;
drop policy if exists "allow_all_sleep_sessions" on public.sleep_sessions;
drop policy if exists "allow_all_hrv_samples" on public.hrv_samples;
drop policy if exists "allow_all_spo2_samples" on public.spo2_samples;
drop policy if exists "allow_all_temperature_samples" on public.temperature_samples;
drop policy if exists "allow_all_daily_journal" on public.daily_journal;
drop policy if exists "allow_all_workouts" on public.workouts;
drop policy if exists "allow_all_nutrition_logs" on public.nutrition_logs;
drop policy if exists "allow_all_daily_scores" on public.daily_scores;

create policy "allow_all_devices" on public.devices for all using (true) with check (true);
create policy "allow_all_health_samples" on public.health_samples for all using (true) with check (true);
create policy "allow_all_sleep_sessions" on public.sleep_sessions for all using (true) with check (true);
create policy "allow_all_hrv_samples" on public.hrv_samples for all using (true) with check (true);
create policy "allow_all_spo2_samples" on public.spo2_samples for all using (true) with check (true);
create policy "allow_all_temperature_samples" on public.temperature_samples for all using (true) with check (true);
create policy "allow_all_daily_journal" on public.daily_journal for all using (true) with check (true);
create policy "allow_all_workouts" on public.workouts for all using (true) with check (true);
create policy "allow_all_nutrition_logs" on public.nutrition_logs for all using (true) with check (true);
create policy "allow_all_daily_scores" on public.daily_scores for all using (true) with check (true);
