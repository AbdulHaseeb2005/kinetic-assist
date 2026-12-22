# Kinetic Assist

Native Android roadside-assistance application with a Spring Boot + PostgreSQL backend.

- **Android:** Java 17 source compatibility, XML layouts, Material Design 3, ViewBinding, RecyclerView, Retrofit, EncryptedSharedPreferences, OpenStreetMap tiles (osmdroid).
- **Backend:** Java 21, Spring Boot 3.4.5, Spring Web, Spring Data JPA, Spring Security + JWT, Bean Validation, PostgreSQL, Maven.
- **Roles:** Customer, Service Provider, Admin — all on mobile screens.

## Quick start

1. **Database** — verify PostgreSQL is running (default `localhost:5432`), then create the database if it does not exist:
   ```powershell
   & "C:\Program Files\PostgreSQL\18\bin\psql.exe" -U postgres -f database\create_database.sql
   ```
2. **Backend** — copy `backend\.env.example` to `backend\.env` and fill `DB_PASSWORD` and `DEMO_PASSWORD`, then:
   ```powershell
   .\scripts\run-backend.ps1
   ```
   Tables are created by JPA on first start. Demo rows are inserted only when `APP_SEED_ENABLED=true` and the database is empty.
3. **Android** — open `android-app\` in Android Studio, or build from CLI:
   ```powershell
   cd android-app
   .\gradlew.bat assembleDebug
   ```
   The default API base URL is `http://127.0.0.1:8080/` with an ADB reverse tunnel. Before launching the
   emulator app, run:
   ```powershell
   & "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" reverse tcp:8080 tcp:8080
   ```
   For a physical device, set `apiBaseUrl` to your PC's LAN IP in `android-app\gradle.properties` and rebuild.

## Project layout

```
android-app\      Native Java/XML Android app (AGP 9.4.1, Gradle 9.9.1)
backend\          Spring Boot 3.4.5 REST API + JUnit/MockMvc tests
database\         create_database.sql (database only) + setup notes
documentation\    SETUP, API, DB_SCHEMA, SCREEN_INVENTORY, DEMO_ACCOUNTS, VERIFICATION
scripts\          run-backend.ps1, test-api.ps1, test-crud.ps1
PROGRESS.md       build/test status and verification results
```

## Verified workflow

Backend tests (5/5), live API smoke test (27 assertions), CRUD verification (9 assertions), Android
`assembleDebug`, and an emulator walkthrough of customer → provider → admin were completed against
PostgreSQL 18. See `documentation\VERIFICATION.md` and the screenshots in `documentation\verification\`.

## Documentation

- `documentation\SETUP.md` — full setup and troubleshooting
- `documentation\API.md` — REST endpoints, roles, status rules
- `documentation\DB_SCHEMA.md` — tables and relationships
- `documentation\SCREEN_INVENTORY.md` — design inventory and Android mapping
- `documentation\DEMO_ACCOUNTS.md` — demo accounts (password comes from `DEMO_PASSWORD`)
- `PROGRESS.md` — current build/test status

The original design folders (`1._splash_screen` … `26._service_request_management_mobile`, `kinetic_assist\DESIGN.md`) are read-only references and are never modified.
