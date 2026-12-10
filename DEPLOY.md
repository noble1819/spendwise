# Deploy PanamTrack (Netlify + Render)

Netlify serves the dashboard. Render runs the API + Postgres. Android talks to the Render API URL over HTTPS.

```text
Phone  ──HTTPS──►  Render API  ──►  Postgres
Browser ─HTTPS──►  Netlify  ──/api proxy──►  Render API
```

## 1. Push latest code to GitHub

```bash
git add -A
git commit -m "Add Netlify + Render deploy config"
git push origin main
```

Repo: https://github.com/noble1819/spendwise

## 2. Free Postgres (Neon)

1. Open [https://console.neon.tech](https://console.neon.tech) → create a project
2. Copy the connection string (`postgresql://...?...sslmode=require`)

## 3. Deploy API on Render

Render must use **Docker**, not Node (root `package.json` is only for Neon CLI).

### Option A — Blueprint
1. [dashboard.render.com](https://dashboard.render.com) → **New** → **Blueprint** → `noble1819/spendwise`
2. Apply `render.yaml`

### Option B — Manual Docker web service
1. **New** → **Web Service** → connect repo  
2. **Language:** Docker  
3. **Root Directory:** `backend`  
4. **Dockerfile path:** `./Dockerfile`  
5. **Docker Build Context Directory:** `.` (relative to root directory)  
6. **Start Command:** leave **empty** (image runs `java -jar /app/app.jar`)

### Env vars
- `DATABASE_URL` = Neon connection string from step 2  
- `SPRING_PROFILES_ACTIVE` = `prod`  
- `SPENDWISE_USERNAME` = `admin`  
- `SPENDWISE_PASSWORD` = (set a strong password)  
- `JWT_SECRET` = (32+ random characters)  
- `CORS_ORIGINS` = your Netlify URL once you have it  

Copy the API URL, e.g. `https://spendwise-api-xxxx.onrender.com`

Health check: `https://YOUR-API.onrender.com/api/health`

> Free web services spin down after idle; first request may take ~30–60s.

## 4. Deploy web on Netlify

1. Open [https://app.netlify.com](https://app.netlify.com)
2. **Add new site** → **Import from Git** → `noble1819/spendwise`
3. Settings (or use `netlify.toml`):
   - **Build command:** `npm --prefix web ci && npm --prefix web run build`
   - **Publish directory:** `web/dist`
4. **Site environment variables:**
   - `API_ORIGIN` = `https://spendwise-api-xxxx.onrender.com` (no trailing slash)
5. Deploy
6. Copy the Netlify URL (e.g. `https://spendwise-xxxx.netlify.app`)
7. Go back to Render → set `CORS_ORIGINS` to that Netlify URL → **Manual Deploy** / restart API

Open the Netlify site → sign in with Render’s `SPENDWISE_USERNAME` / `SPENDWISE_PASSWORD`.

## 5. Connect Android

In the PanamTrack app:

| Field | Value |
| --- | --- |
| Server URL | `https://spendwise-api-xxxx.onrender.com` |
| Username | `admin` (or your `SPENDWISE_USERNAME`) |
| Password | value from Render env `SPENDWISE_PASSWORD` |

Then **Sign in to server** → enable notification access → **Sync now**.

No firewall or LAN IP needed.

## Local Docker (unchanged)

```bash
cp .env.example .env
docker compose up --build -d
```

Open http://localhost:8088
