# Word Beautiful

A beautiful Microsoft Word-style Android app with Supabase authentication and a liquid-glass iOS-inspired UI.

## Features
- Supabase email/password authentication
- Create, edit, and delete Word documents
- Rich-text editor (bold, italic, underline, lists, headings)
- Cloud sync of documents via Supabase
- Liquid-glass UI with frosted surfaces and soft gradients

## Tech Stack
- Kotlin + Jetpack Compose
- Material 3
- Supabase (Auth + Postgres REST)
- WebView-based rich text editor

## Supabase Setup
A `documents` table is required:

```sql
create table public.documents (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  title text not null default 'Untitled',
  content text not null default '',
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);
alter table public.documents enable row level security;
create policy "read own" on public.documents for select using (auth.uid() = user_id);
create policy "insert own" on public.documents for insert with check (auth.uid() = user_id);
create policy "update own" on public.documents for update using (auth.uid() = user_id);
create policy "delete own" on public.documents for delete using (auth.uid() = user_id);
```

Update `SupabaseConfig.kt` with your project URL and anon key.

## Build
```bash
./gradlew assembleDebug
```
Or use the GitHub Actions workflow in `.github/workflows/build.yml` to build the APK automatically.

## APK
The latest debug APK is available as a build artifact in GitHub Actions.