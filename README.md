# PanamTrack

Universal UPI & SMS expense tracker for India. (*Panam* = money)

**One dashboard. All your spending. Less manual work.**

Offline-first capture on Android (notification listener + optional SMS), sync to a Spring Boot API, and manage everything from a React web dashboard.

## Stack

| Layer | Tech |
| --- | --- |
| Android collector | Kotlin, NotificationListenerService, Room, OkHttp |
| API | Java 21, Spring Boot 3, JWT auth, Flyway, PostgreSQL (prod) / H2 (dev) |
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
- Single-user JWT login for personal deploys

## Security principles

- Explicit notification access only
- Parse on-device first; sync transaction fields only
- No Accessibility Service scraping
- Never collect UPI PINs, OTPs, or banking credentials
- API requires Bearer JWT (except `/api/health` and `/api/auth/login`)

## Cloud deploy (Netlify + Render)

Dashboard on **Netlify**, API + DB on **Render** (Postgres via Neon). Android uses the Render HTTPS URL — no LAN/firewall setup.

See **[DEPLOY.md](DEPLOY.md)** for step-by-step.

## Production deploy (Docker)

Personal single-user stack: Postgres + API + nginx web UI.

```bash
cp .env.example .env
# edit .env — set DB_PASSWORD, SPENDWISE_PASSWORD, JWT_SECRET (32+ chars)

docker compose up --build -d
```

Open [http://localhost:8088](http://localhost:8088) and sign in with `SPENDWISE_USERNAME` / `SPENDWISE_PASSWORD`.

- Postgres is **not** published to the host
- Terminate TLS at your reverse proxy / host if exposing publicly
- Change all secrets before any real use

Useful checks:

```bash
curl http://localhost:8088/api/health
curl -i http://localhost:8088/api/transactions   # expect 401
curl -X POST http://localhost:8088/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"your-password"}'
```

## Local development

### 1. API (dev profile, H2 + seed data)

```bash
cd backend
mvn spring-boot:run
```

Defaults: username `admin`, password `changeme`, JWT secret from `application.yml`.

API: [http://localhost:8080/api/health](http://localhost:8080/api/health)

### 2. Web dashboard

```bash
cd web
npm install
npm run dev
```

Open [http://localhost:5173](http://localhost:5173) — Vite proxies `/api` to the backend.

### 3. Android app

Open `android/` in Android Studio, sync Gradle, run on an emulator/device.

1. Grant **notification access** for PanamTrack
2. Optionally grant SMS (Play Store distribution needs policy eligibility)
3. Pay via a supported UPI app → local Room row
4. Tap **Sync now** (emulator uses `http://10.0.2.2:8080`)

Android JWT sync against the secured API is a follow-up; use a logged-in session / token when wiring it.

## API overview

Public:

- `GET /api/health`
- `POST /api/auth/login` → `{ token, expiresAt }`

Authenticated (`Authorization: Bearer <token>`):

- `GET /api/dashboard?month=YYYY-MM`
- `GET /api/transactions`
- `POST /api/transactions/manual`
- `POST /api/transactions/sync`
- `POST /api/transactions/ingest/notification`
- `POST /api/transactions/ingest/sms`
- `POST /api/transactions/{id}/review`
- `GET/POST /api/budgets`
- `GET /api/export/csv|excel`

## Project layout

```
spendwise/
  android/             # offline collector
  backend/             # Spring Boot API
  web/                 # React dashboard + nginx.conf
  docker-compose.yml   # prod stack
  .env.example
```

## Note on capture completeness

Android can only read notifications the user authorizes. Some UPI apps hide, group, or omit details — PanamTrack does **not** promise 100% capture. Unparsed items go to **Needs review**.
