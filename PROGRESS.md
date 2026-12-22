# Kinetic Assist — Progress

Status: **complete** — customer, provider and admin mobile apps + Spring Boot/PostgreSQL backend,
built and verified on an emulator.

## Environment

| Tool | Status | Notes |
|------|--------|-------|
| Java | DONE | Java 23 runtime; backend compiles with `--release 21` |
| Maven | DONE | `backend/mvnw.cmd` (wrapper) + cached 3.10.1 |
| Gradle | DONE | 9.9.1 wrapper |
| Android SDK | DONE | platform 37, build-tools 36.0.0 |
| AVD | DONE | `kinetic_pixel` (API 37.2), data AVD at `D:\AndroidAvd`, 4 GB userdata |
| adb | DONE | used for install + `adb reverse` |
| PostgreSQL 18 | DONE | `kinetic_assist` database created; seeded demo data |
| Secrets | DONE | `.env` (gitignored) holds DB/JWT/demo values; no secrets in source |

## Phases

- [x] Phase 0 — Inventory and scaffolding
- [x] Phase 1 — Backend foundation
- [x] Phase 2 — Android foundation
- [x] Phase 3 — Customer screens
- [x] Phase 4 — Provider screens
- [x] Phase 5 — Admin mobile screens
- [x] Phase 6 — Integration (live PostgreSQL + emulator walkthrough)
- [x] Phase 7 — Quality and documentation

## Build/test results

| Check | Result |
|-------|--------|
| Backend `mvn test` | **PASS** — 5/5 tests (auth/roles, full workflow, race safety, provider-service filtering, demo seeder/earnings) |
| Live API smoke test (`scripts/test-api.ps1`) | **PASS** — 27 assertions |
| CRUD verification (`scripts/test-crud.ps1`) | **PASS** — 9 assertions |
| Android `assembleDebug` | **PASS** |
| APK install + launch | **PASS** |
| Emulator customer flow | **PASS** — home → service → details → GPS location → submit → finding → track → completed → review |
| Emulator provider flow | **PASS** — dashboard, matching requests, earnings (paid-only), profile, manage services |
| Emulator admin flow | **PASS** — dashboard stats, users, services, requests, profile |
| Runtime crashes | none observed |
| Data persistence | verified in PostgreSQL; app restart retained session and history |

Full details and screenshots: `documentation\VERIFICATION.md` and `documentation\verification\`.

## Issues found and fixed during verification

1. H2 rejected the `year` column (reserved word) → renamed to `model_year`.
2. `/api/auth/me` returned 500 because the JWT filter skipped `/api/auth/**` → filter now processes auth
   paths but simply passes through requests without a token.
3. Selecting a service after the vehicle loaded left Continue disabled → `updateContinueState()` now runs
   from the service selection listener.
4. Tomcat bound IPv6-only, timing out emulator IPv4 traffic → `SERVER_ADDRESS=0.0.0.0`.
5. Firewall blocks emulator → host port 8080 and admin rights are unavailable → app uses
   `127.0.0.1` + `adb reverse tcp:8080 tcp:8080`.
6. Emulator could not allocate its 12 GB userdata on C: → AVD moved to D: with a 4 GB partition.

## Free deployment

Prepared for Render (free Docker web service) + Neon (free PostgreSQL):

- `backend/Dockerfile`, `backend/.dockerignore`, `render.yaml` (Blueprint)
- Public `GET /api/health` health check; backend binds `$PORT` on Render
- Android OkHttp timeouts raised to 90 s read / 60 s write for Render cold starts
- Step-by-step guide: `documentation\DEPLOY_FREE.md`

Status: files ready, backend tests pass; push to GitHub and create the Neon/Render services to go live.

## Easy setup for anyone (public repo)

- `docker compose up --build -d` starts PostgreSQL + backend with seeded demo data and health check.
- `README.md` rewritten: one-command Docker start, manual setup, Android build/per-device API URL,
  free cloud deploy pointer, demo accounts, configuration, API overview, troubleshooting.
- `backend/.env.example` / root `.env.example` document all settings; root `.env` is gitignored.

## Notes

- Provider earnings count only COMPLETED + PAID requests; pending values are shown separately.
- Demo password lives only in `backend\.env` (`DEMO_PASSWORD`); it is not in source code.
- Maps use OpenStreetMap/osmdroid; no Google Maps key is required.
