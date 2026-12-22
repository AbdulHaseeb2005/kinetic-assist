# Free Deployment — Render + Neon

Deploy the Spring Boot backend and PostgreSQL database at no cost:

- **Neon** — free managed PostgreSQL (0.5 GB storage, no expiry, no credit card)
- **Render** — free Docker web service (512 MB RAM, no credit card, sleeps after 15 min idle)

> Free-tier caveats: Render's free instance spins down when idle, so the first request after a
> pause takes ~30-50 seconds to wake up (the Android client timeouts are set to 90 s to cover this).
> Data lives in Neon, not Render, so sleeping/restarting the service does not lose data.

## Files added for deployment

| File | Purpose |
|------|---------|
| `Dockerfile` | Root Dockerfile for hosts that deploy the repo as-is (e.g. Back4App); builds `backend/` |
| `.dockerignore` | Keeps the root build context small (excludes Android, screens, docs, secrets) |
| `backend/Dockerfile` | Multi-stage Java 21 build for Render / `docker compose` |
| `backend/.dockerignore` | Keeps `target/`, `.env` and logs out of the image |
| `render.yaml` | Render Blueprint: Docker web service, health check, env var wiring |
| `GET /api/health` | Public health endpoint (`HealthController`) |

> **Note:** Render now asks new accounts to add a card for verification, and Hugging Face requires
> PRO for Docker Spaces. For a no-card option use **Back4App Containers** below.

## Back4App Containers (free, no credit card)

Back4App Containers has a free tier (0.25 shared CPU, 256 MB RAM, 100 GB transfer) that deploys a
Dockerfile straight from GitHub and does not ask for a credit card. The root `Dockerfile` builds the
backend so no build settings are needed.

1. Sign up at https://containers.back4app.com (GitHub sign-in, no card).
2. Create a container and connect the GitHub repo `AbdulHaseeb2005/kinetic-assist`, branch `main`
   (the Dockerfile is at the repo root).
3. Add the environment variables from `render-env.txt`:

   | Key | Value |
   |-----|-------|
   | `DB_URL` | `jdbc:postgresql://<neon-host>/neondb?sslmode=require` |
   | `DB_USERNAME` | Neon user |
   | `DB_PASSWORD` | Neon password |
   | `DEMO_PASSWORD` | e.g. `demo1234` |
   | `JWT_SECRET` | 32+ char random string |
   | `APP_SEED_ENABLED` | `true` |
   | `DDL_AUTO` | `update` |
   | `JWT_EXPIRATION_HOURS` | `24` |

4. Deploy and open the container URL shown in the dashboard. Verify
   `https://<container-url>/api/health` returns `{"status":"UP"}`.
5. Set the Android app's `apiBaseUrl` to `https://<container-url>/` and rebuild.

Free instances may sleep after inactivity; the first request wakes the container. The app's 90 s
read timeout covers this.

## Zero-account fallback: Cloudflare Quick Tunnel

Works with no signup and no card while your PC is on:

```powershell
# backend running locally on 8080 (docker compose up -d or scripts\run-backend.ps1)
winget install --id Cloudflare.cloudflared   # once
cloudflared tunnel --url http://localhost:8080
```

Use the printed `https://<random>.trycloudflare.com` URL as `apiBaseUrl`. The URL changes every time
the tunnel restarts and the PC must stay online.

The backend now binds to `$PORT` when the host provides it (`port: ${PORT:${SERVER_PORT:8080}}` in
`application.yml`), keeping `SERVER_PORT=8080` for local runs.

## Step 1 — Put the project on GitHub

Render deploys from a Git repository. The project currently has no Git repository.

```powershell
Set-Location "D:\MAD PROJECT"
git init
git add .
git commit -m "Kinetic Assist - initial commit"
# create an empty repo on GitHub, then:
git remote add origin https://github.com/<your-username>/kinetic-assist.git
git branch -M main
git push -u origin main
```

`.gitignore` already excludes `backend/.env`, `backend/target/`, APKs and Gradle output. Double-check
with `git status` that `backend/.env` is **not** staged before committing.

## Step 2 — Create the Neon database

1. Sign up at https://neon.tech (free plan) and create a project (pick the region closest to you,
   e.g. Singapore).
2. In the Neon dashboard open **Connection Details** and copy the pieces:
   - Host (e.g. `ep-cool-name-123456.ap-southeast-1.aws.neon.tech`)
   - Database name (default `neondb`)
   - User (default `neondb_owner`)
   - Password
3. You do **not** need to run `database/create_database.sql` — Hibernate creates all 10 tables on
   first startup (`ddl-auto=update`). Demo data is inserted automatically when
   `APP_SEED_ENABLED=true`, `DEMO_PASSWORD` is set, and `users` is empty.

The JDBC URL you will use on Render:

```
jdbc:postgresql://<host>/<database>?sslmode=require
```

Neon's copy-paste string looks like `postgresql://user:pass@host/db?sslmode=require&channel_binding=require`.
Split it: put `user` in `DB_USERNAME`, `pass` in `DB_PASSWORD`, and build `DB_URL` as above
(`jdbc:postgresql://...`). If the driver complains about `channel_binding`, remove that parameter.

## Step 3 — Deploy on Render

1. Sign up at https://render.com and connect your GitHub account.
2. **New → Blueprint**, select the `kinetic-assist` repo. Render reads `render.yaml` and creates the
   `kinetic-assist-backend` Docker web service on the free plan.
3. When prompted, fill the `sync: false` environment variables:

   | Variable | Value |
   |----------|-------|
   | `DB_URL` | `jdbc:postgresql://<neon-host>/<neondb>?sslmode=require` |
   | `DB_USERNAME` | Neon user (e.g. `neondb_owner`) |
   | `DB_PASSWORD` | Neon password |
   | `DEMO_PASSWORD` | password for the seeded demo accounts (your choice) |

   `JWT_SECRET` is generated automatically by the Blueprint. `APP_SEED_ENABLED=true`,
   `DDL_AUTO=update` and `JWT_EXPIRATION_HOURS=24` are already set in `render.yaml`.
4. Click **Apply / Create** and wait for the first build and deploy. The log should end with
   `Started KineticAssistApplication` and `Tomcat started on port` (Render's `$PORT`).
5. Copy the service URL, e.g. `https://kinetic-assist-backend.onrender.com`.

If you prefer manual setup instead of the Blueprint: create a **Web Service**, choose **Docker**,
set Root Directory `backend`, Dockerfile Path `backend/Dockerfile` (relative to repo root) and add
the same environment variables.

## Step 4 — Verify the live backend

```powershell
# Health check (no auth)
curl https://<your-service>.onrender.com/api/health
# -> {"status":"UP"}

# Demo login (uses the DEMO_PASSWORD you set)
curl -X POST https://<your-service>.onrender.com/api/auth/login `
  -H "Content-Type: application/json" `
  -d '{"email":"<demo-customer-email>","password":"<DEMO_PASSWORD>"}'
```

Demo account emails are listed in `documentation/DEMO_ACCOUNTS.md`. If login fails right after the
first deploy, wait for the deploy to finish and check the Render logs for seeding or DB errors.

## Step 5 — Point the Android app at the deployed backend

1. Edit `android-app/gradle.properties`:

   ```properties
   apiBaseUrl=https://<your-service>.onrender.com/
   ```

2. Rebuild the APK:

   ```powershell
   $env:JAVA_HOME = "D:\Android Studio\jbr"
   Set-Location "D:\MAD PROJECT\android-app"
   .\gradlew.bat assembleDebug
   ```

3. Install `android-app\app\build\outputs\apk\debug\app-debug.apk` on the phone. No `adb reverse`
   tunnel is needed anymore — the backend is reachable over the internet via HTTPS.

The app already allows network access; HTTPS needs no cleartext exception. The 30 s OkHttp timeouts
were raised to read 90 s / write 60 s so a sleeping Render instance can wake up during login.

## Day-to-day

- **Code changes:** push to GitHub → Render redeploys automatically (or click **Manual Deploy**).
- **Database:** inspect/query from the Neon SQL editor; backups are included in Neon's free plan.
- **Keep it free:** stay within Neon's 0.5 GB storage and Render's free service limits. Request
  photos are stored as Base64 inside `service_requests.image_base64`, so prefer small photos.
- **Local development is unchanged:** `.\scripts\run-backend.ps1` still works with `backend\.env`
  and local PostgreSQL, because Render-only variables (`PORT`, `DB_URL`, etc.) are all read from
  environment with local defaults.

## Troubleshooting

| Symptom | Cause / fix |
|---------|-------------|
| Build fails: `Could not resolve` / Maven errors | Check the Render build log; `backend/Dockerfile` builds with `mvn -DskipTests package` |
| App logs `Connection refused` or `password authentication failed` | Re-check `DB_URL` (`jdbc:` prefix), `DB_USERNAME`, `DB_PASSWORD`; test the same values from `psql` |
| `The connection attempt failed` / SSL error | Ensure `?sslmode=require` is in `DB_URL`; remove `channel_binding=require` if present |
| Deploy marked unhealthy | Confirm `GET /api/health` returns 200; check the service bound to Render's `PORT` |
| First request times out | Render free instance was asleep; retry — wake-up takes ~30-50 s |
| Login works but requests fail with 401 after redeploy | `JWT_SECRET` changed between deploys; log out and log in again on the phone |
| Demo data missing | Seeding runs only when `users` is empty; set `DEMO_PASSWORD` and `APP_SEED_ENABLED=true`, then restart the service |
