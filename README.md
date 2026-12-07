# Fit Tracker by Zawad

A Whoop-inspired Android companion app for the **Mecorly Band E500** (Veepoo / G Band hardware ecosystem), backed by **Supabase Postgres** so your biometric history, Recovery, Strain, Sleep, and Workouts are accessible from anywhere.

## Core Features
- **Whoop-Style Dashboard:** Sleep %, Recovery % (Green/Yellow/Red), and Strain (0–21) rings, Stress Monitor (0–3), Healthspan / Pace of Aging, and Sleep Planner.
- **Cloud-First Auto-Save (Supabase):** Automatic upsert of 5-min Heart Rate, Steps, Sleep Precision Hypnograms, HRV, SpO2, Respiratory Rate, Skin Temperature, Workouts, Nutrition, and Journal tags.
- **Pull-to-Refresh & Low-Battery Background Service:** Passive GATT connection with configurable periodic background sync (default 45 min) without continuous scanning or wakelocks.
- **Community-Requested Enhancements:**
  - Non-locking live workouts & Strength Trainer (minimizable banner so you can keep browsing other tabs)
  - On-demand daytime spot checks (HR, HRV, SpO2, Temp, BP, Stress, Blood Glucose)
  - Custom Journal tags + Habit-to-Recovery impact correlation engine
  - Haptic Smart Alarm configuration pushed directly to the E500
  - Customizable home cards, manual data editing/deletion, and JSON/CSV export

## Setup
1. Run `supabase/schema.sql` in your Supabase SQL Editor.
2. Copy `local.properties.example` to `local.properties` and set `SUPABASE_URL` and `SUPABASE_ANON_KEY` (or configure them inside the **Band** tab).
3. Build with `./gradlew assembleDebug`.
