<div align="center">

# Chahal RCM Store

**An offline-first Android counter, billing, and inventory app built with Kotlin, Jetpack Compose, and Supabase.**

<p>
  <a href="https://github.com/WisprWine/Chahal-RCM-Store/releases/latest">
    <img src="https://img.shields.io/github/v/release/WisprWine/Chahal-RCM-Store?label=Latest%20Build&style=for-the-badge&color=ffffff&labelColor=000000" alt="Latest Release" />
  </a>
  <img src="https://img.shields.io/badge/Android-14%2B%20(SDK%2034--36)-3DDC84?style=for-the-badge&logo=android&logoColor=white&labelColor=000000" alt="Android 14+" />
  <img src="https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white&labelColor=000000" alt="Kotlin & Compose" />
</p>

**[Latest Release](https://github.com/WisprWine/Chahal-RCM-Store/releases/latest)** · **[Features](#what-it-handles)** · **[Architecture](#how-its-organized)** · **[Setup](#building-and-sync-setup)**

</div>

---

Running a retail counter on slow mobile data with paper khata notebooks and half-broken billing apps gets painful fast. You need to ring up bills instantly even when the connection drops, track creditor balances cleanly, capture product photos on the spot, and keep owner records separate from staff phones.

**Chahal RCM Store** handles the daily counter workflow locally first using Room, then syncs both ways across store phones via Supabase whenever connectivity is available.

---

## What It Handles

| Area | What It Does |
| :--- | :--- |
| **Counter & Billing** | Fast item lookup, cart sheets, and bill history designed for one-handed phone use at the counter. |
| **Creditors & Khata** | Clean ledger pages tracking dues and payment history per customer. |
| **To-Buy Restock List** | Tracks low-stock items and lets you snap restock photos straight from the camera sheet. |
| **Owner Vault** | Role-isolated admin section protected by `OwnerLockManager` and Supabase Row-Level Security. |
| **2-Way Multi-Phone Sync** | Offline-first Room database synced two ways with Supabase tables and Storage media buckets. |
| **UI & Motion** | Custom dark/light theme morph overlay with particle effects, crisp Geist typography, and haptics. |

---

## How It's Organized

```text
chahal-rcm-store/
├── app/src/main/java/com/ledgerops/counter/
│   ├── core/
│   │   ├── auth/            # Supabase authentication client
│   │   ├── backdrop/        # Runtime shaders and glass/backdrop modifiers
│   │   ├── database/        # Room entities, DAOs, and database setup
│   │   ├── designsystem/    # Theme, typography, icons, controls, particle engine
│   │   ├── media/           # Camera capture sheet and local photo storage
│   │   ├── prefs/           # Store preferences
│   │   └── security/        # Owner lock protection
│   ├── data/
│   │   ├── StoreRepository.kt
│   │   └── sync/            # Two-way Supabase sync engine
│   └── ui/
│       ├── counter/         # Counter screen and bottom sheets
│       ├── bills/           # Bill history
│       ├── tobuy/           # Restock list
│       ├── owner/           # Admin-only vault and item editor
│       ├── onboarding/      # Startup splash and sign-in flow
│       └── settings/        # Unified settings screen
├── supabase/
│   └── schema.sql           # Database schema, role helpers, and RLS policies
├── design-showcase/         # Interactive HTML design prototype
└── .github/workflows/       # Automated Android APK build and release workflow
```

---

## Building and Sync Setup

### Requirements
- Android Studio or Gradle with JDK compatible with Android SDK 34 to 36
- A Supabase project if you want multi-phone sync and photo storage

### 1. Set Up Supabase (For Sync)
1. Create a Supabase project.
2. Run [`supabase/schema.sql`](./supabase/schema.sql) in the SQL Editor to create tables, `store_members`, role helpers (`current_store_code`, `is_store_admin`), and Row-Level Security policies.
3. Configure your app build/environment with your Supabase project URL and anon key.

### 2. Build the APK
```bash
git clone https://github.com/WisprWine/Chahal-RCM-Store.git
cd Chahal-RCM-Store
./gradlew assembleDebug
```

Prebuilt signed APKs are also published automatically via GitHub Actions on the **[Releases](https://github.com/WisprWine/Chahal-RCM-Store/releases/latest)** page.

---

## Privacy & Access Control

Admin-only tables are isolated at the database level with Supabase Row-Level Security. Staff phones only see store data allowed by their `store_members` role (`staff` vs `admin`).
