# Kinetic Assist

Roadside-assistance platform for customers, service providers and admins.

- **Customers** register/login, add vehicles, request assistance with a live location, track the
  provider on a map, pay (cash or demo online) and leave a review.
- **Providers** log in, manage offered services and prices, go online, see matching nearby requests,
  accept/decline, update status (on the way → arrived → completed), confirm cash payments and view
  earnings.
- **Admins** manage users/providers, service categories, all requests, provider assignment and
  payments from a mobile admin panel.

Android app: **Java + XML, Material 3, Retrofit, OpenStreetMap (osmdroid)** — no Google Maps key needed.
Backend: **Spring Boot 3.4.5 + Spring Security (JWT) + PostgreSQL**.

## Screenshots

| Customer tracking | Provider dashboard | Admin dashboard |
|---|---|---|
| ![Customer tracking](documentation/verification/customer-tracking.png) | ![Provider dashboard](documentation/verification/provider-dashboard.png) | ![Admin dashboard](documentation/verification/admin-dashboard.png) |

More screenshots: `documentation/verification/`.

## Project structure

```
android-app/      Native Android app (AGP 9.4.1, Gradle 9.9.1, compileSdk 37, minSdk 24)
backend/          Spring Boot 3.4.5 REST API (Java 21) + Dockerfile + JUnit tests
database/         Database creation script and notes
documentation/    SETUP, API, DB_SCHEMA, DEMO_ACCOUNTS, DEPLOY_FREE, VERIFICATION
scripts/          Local run/test PowerShell scripts
docker-compose.yml  One-command local backend + PostgreSQL stack
render.yaml       Render Blueprint for free cloud deployment
screens/          Original UI design references (read-only)
```

## Quick start (Docker — recommended)

Requirements: [Docker Desktop](https://www.docker.com/products/docker-desktop/) (includes `docker compose`).

```bash
docker compose up --build -d
```

That starts:

- **PostgreSQL** on `localhost:5432` (database `kinetic_assist`, user `kinetic`)
- **Backend API** on `http://localhost:8080/api`

On first start Hibernate creates all tables and the seeder inserts demo data (accounts, services,
vehicles, requests, payments). Verify:

```bash
curl http://localhost:8080/api/health
# {"status":"UP"}
```

Demo login (password is `DEMO_PASSWORD`, default `demo1234`):

```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"haseeb@example.com","password":"demo1234"}'
```

Useful commands:

```bash
docker compose logs -f backend   # watch API logs
docker compose down              # stop (data stays in the kinetic_pgdata volume)
docker compose down -v           # stop and wipe the database
```

To change the demo password or JWT secret, copy `.env.example` to `.env` and edit it before starting.
Never use the demo defaults for a public deployment.

## Run the Android app

Requirements: Android Studio (with Android SDK Platform 37 and Build-tools 36.0.0) or the Android SDK
command-line tools, plus JDK 17+.

### 1. Build the APK

Windows:

```powershell
cd android-app
.\gradlew.bat assembleDebug
```

macOS/Linux:

```bash
cd android-app
./gradlew assembleDebug
```

APK: `android-app/app/build/outputs/apk/debug/app-debug.apk`. You can also open `android-app/` in
Android Studio and press Run.

### 2. Point the app at your backend

The API URL comes from `apiBaseUrl` in `android-app/gradle.properties` (default
`http://127.0.0.1:8080/`). Pick the option that matches your device; you can pass an override on the
command line without editing the file:

| Device | Backend URL | How to connect |
|---|---|---|
| Android emulator (standard) | `http://10.0.2.2:8080/` | `.\gradlew.bat assembleDebug -PapiBaseUrl=http://10.0.2.2:8080/` |
| Emulator or phone over USB | `http://127.0.0.1:8080/` (default) | Run `adb reverse tcp:8080 tcp:8080`, then build as-is |
| Physical phone on same Wi-Fi | `http://<PC-LAN-IP>:8080/` | `.\gradlew.bat assembleDebug -PapiBaseUrl=http://192.168.1.20:8080/` |
| Cloud deployment | `https://<your-service>.onrender.com/` | See `documentation/DEPLOY_FREE.md` |

Notes: `adb reverse` is lost when you unplug the cable — re-run it after reconnecting. For Wi-Fi,
allow inbound TCP 8080 through your PC firewall and keep the backend on `0.0.0.0` (the default).

### 3. Install and launch

```bash
adb install -r android-app/app/build/outputs/apk/debug/app-debug.apk
```

Open the app, choose Customer / Provider / Admin login, and sign in with a demo account.

## Manual setup (without Docker)

Tested on Windows with PostgreSQL 18 and JDK 23; works on any OS with JDK 21+ and PostgreSQL 15+.

1. **Create the database** (only if missing):
   ```powershell
   & "C:\Program Files\PostgreSQL\18\bin\psql.exe" -U postgres -f database\create_database.sql
   ```
2. **Configure the backend**: copy `backend/.env.example` to `backend/.env` and set `DB_PASSWORD`,
   `DEMO_PASSWORD`, and a random `JWT_SECRET` (at least 32 chars). Generate one:
   ```powershell
   [Convert]::ToBase64String((1..48 | ForEach-Object { Get-Random -Max 256 }))
   ```
3. **Start the backend**:
   ```powershell
   .\scripts\run-backend.ps1
   ```
   or cross-platform:
   ```bash
   cd backend
   ./mvnw spring-boot:run
   ```
   Hibernate creates the tables, and the seeder inserts demo data when `users` is empty and
   `APP_SEED_ENABLED=true`.

Detailed manual steps and troubleshooting: `documentation/SETUP.md`.

## Deploy the backend + database for free (Neon + container host)

Host the backend in the cloud so any phone can use the app over the internet:

1. Push this repo to GitHub.
2. Create a free PostgreSQL database at [Neon](https://neon.tech) (no card).
3. Run the backend on a free Docker host — **Back4App Containers** (no card, deploys the root
   `Dockerfile` from GitHub) or **Render** (`render.yaml` Blueprint; Render may require card
   verification).
4. Set the backend URL in the Android app (e.g. `https://<your-container-url>/`) and rebuild.

Full walkthrough, environment variables and troubleshooting: **`documentation/DEPLOY_FREE.md`**.

## Demo accounts

All seeded accounts share the `DEMO_PASSWORD` (default `demo1234` when using Docker Compose).

| Role | Email |
|---|---|
| Admin | `admin.dispatch@roadside-assist.pk` |
| Customer | `haseeb@example.com` |
| Customer | `ahmed@example.com` |
| Customer | `ayesha@example.com` |
| Provider | `ali.raza@provider.quickassist.pk` |
| Provider | `bilal.ahmed@provider.quickassist.pk` |
| Provider | `usman.malik@provider.quickassist.pk` |

Registration in the app creates customer accounts only; providers/admins come from the seeder.
Details: `documentation/DEMO_ACCOUNTS.md`.

## Configuration reference

| Variable | Default | Meaning |
|---|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/kinetic_assist` | JDBC connection URL |
| `DB_USERNAME` | `postgres` | Database user |
| `DB_PASSWORD` | _(empty)_ | Database password |
| `JWT_SECRET` | _(random per start if blank)_ | HS256 signing key, 32+ chars |
| `JWT_EXPIRATION_HOURS` | `24` | Token lifetime |
| `APP_SEED_ENABLED` | `false` | Insert demo data when `users` is empty |
| `DEMO_PASSWORD` | _(empty)_ | Password for seeded demo accounts |
| `SERVER_PORT` | `8080` | HTTP port (`PORT` overrides it on cloud hosts) |
| `SERVER_ADDRESS` | `0.0.0.0` | Bind address |
| `DDL_AUTO` | `update` | Hibernate schema mode |

## API overview

Base path `/api`; all endpoints return JSON; authenticated calls use `Authorization: Bearer <token>`.

| Area | Examples |
|---|---|
| Public | `GET /api/health`, `POST /api/auth/register`, `POST /api/auth/login`, `/auth/provider/login`, `/auth/admin/login` |
| Customer | `GET /customer/dashboard`, `GET/POST/PUT/DELETE /customer/vehicles`, `POST /customer/requests`, `GET /customer/requests/{id}`, `POST .../cancel`, `POST .../payment/pay`, `POST .../review` |
| Provider | `GET/PUT /provider/profile`, `PUT /provider/availability`, `GET /provider/requests/available`, `POST /provider/requests/{id}/accept`, `PUT /provider/requests/{id}/status`, `POST .../payment/confirm`, `GET /provider/earnings` |
| Admin | `GET /admin/dashboard`, `GET /admin/users`, `GET/POST/PUT/DELETE /admin/services`, `GET /admin/requests`, `POST /admin/requests/{id}/assign`, `GET /admin/payments` |

Full endpoint list, request/response shapes and status rules: `documentation/API.md`.

## Tests

```bash
# Backend integration tests (JUnit 5 + H2)
cd backend
./mvnw test

# With the backend running and backend/.env loaded (Windows PowerShell):
./scripts/test-api.ps1
./scripts/test-crud.ps1
```

## Troubleshooting

| Problem | Fix |
|---|---|
| App shows connection/timeout errors | Backend not running, or `apiBaseUrl` doesn't match your device (see table above) |
| Emulator can't reach `10.0.2.2` | Use the default `127.0.0.1` + `adb reverse tcp:8080 tcp:8080` |
| `docker compose up` fails on port 5432/8080 | Another PostgreSQL/backend is already using the port; stop it or change the host port |
| Backend exits with `password authentication failed` | Check `DB_PASSWORD` in `.env` / `backend/.env` |
| No demo data after manual start | Set `APP_SEED_ENABLED=true` and `DEMO_PASSWORD`, and make sure the `users` table is empty |
| Map tiles are blank | Needs internet; OpenStreetMap tiles load over the network |
| `JWT_SECRET must be at least 32 characters` | Use a longer random secret |
| Gradle can't find Java | Set `JAVA_HOME` to Android Studio's `jbr` folder (or any JDK 17+) |

## Documentation

- `documentation/SETUP.md` — manual setup and troubleshooting
- `documentation/DEPLOY_FREE.md` — free Render + Neon deployment
- `documentation/API.md` — REST API reference
- `documentation/DB_SCHEMA.md` — tables and relationships
- `documentation/DEMO_ACCOUNTS.md` — demo data and accounts
- `documentation/VERIFICATION.md` — verification history
- `AI_PROJECT_CONTEXT.md` — full technical handover document

## Notes and limitations

- Payments are demo-only (cash confirmation or an on-device "online demo" button) — no real gateway.
- Live updates use polling (every few seconds), not push notifications.
- Maps use OpenStreetMap tiles via osmdroid; no API key is required.
- This project was built for learning/demo purposes and has not been hardened for production
  (no token revocation/refresh, no pagination, no migrations, cleartext HTTP allowed for local use).
