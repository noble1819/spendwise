# SpendWise

Universal UPI & SMS expense tracker for India.

**One dashboard. All your spending. Less manual work.**

Offline-first capture on Android (notification listener + optional SMS), sync to a Spring Boot API, and manage everything from a React web dashboard.

## Stack

| Layer | Tech |
| --- | --- |
| Android collector | Kotlin, NotificationListenerService, Room, OkHttp |
| API | Java 21, Spring Boot 3, JPA (H2 by default / PostgreSQL optional) |
| Web dashboard | React + Vite + TypeScript + Recharts |

## MVP features

- Capture notifications from Google Pay, PhonePe, Paytm, BHIM, Amazon Pay, CRED
- Import bank SMS (Play policy–sensitive; explicit user grant)
- Debit / credit detection
- Fingerprint-based deduplication (UPI vs bank SMS)
- Auto-categorization (Food, Fuel, Shopping, …)
- Manual cash expenses
- Monthly income / expense dashboard + charts
- Budget limits per category
- CSV / Excel export
- **Needs review** queue for unrecognized payloads

## Security principles

- Explicit notification access only
- Parse on-device first; sync transaction fields only
- No Accessibility Service scraping
- Never collect UPI PINs, OTPs, or banking credentials

## Quick start

### 1. API

```bash
cd backend
mvn spring-boot:run
```

API: [http://localhost:8080/api/health](http://localhost:8080/api/health)

Uses embedded H2 file DB by default (`backend/data/spendwise`). Seed data loads on first boot.

Optional PostgreSQL:

```bash
docker compose up -d
```

```bash
# Windows PowerShell
$env:DB_URL="jdbc:postgresql://localhost:5432/spendwise"
$env:DB_USER="spendwise"
$env:DB_PASSWORD="spendwise"
$env:DB_DRIVER="org.postgresql.Driver"
cd backend
mvn spring-boot:run
```

### 2. Web dashboard

```bash
cd web
npm install
npm run dev
```

Open [http://localhost:5173](http://localhost:5173)

### 3. Android app

Open `android/` in Android Studio, sync Gradle, run on an emulator/device.

1. Grant **notification access** for SpendWise
2. Optionally grant SMS (Play Store distribution needs policy eligibility)
3. Pay via a supported UPI app → local Room row
4. Tap **Sync now** (emulator uses `http://10.0.2.2:8080`)

## API overview

- `GET /api/dashboard?month=YYYY-MM`
- `GET /api/transactions`
- `POST /api/transactions/manual`
- `POST /api/transactions/sync` — offline batch from Android
- `POST /api/transactions/ingest/notification`
- `POST /api/transactions/ingest/sms`
- `POST /api/transactions/{id}/review`
- `GET/POST /api/budgets`
- `GET /api/export/csv|excel`

## Project layout

```
spendwise/
  android/     # offline collector
  backend/     # Spring Boot API
  web/         # React dashboard
  docker-compose.yml
```

## Note on capture completeness

Android can only read notifications the user authorizes. Some UPI apps hide, group, or omit details — SpendWise does **not** promise 100% capture. Unparsed items go to **Needs review**.
