# Verification log

Date: 2026-12-12 (Asia/Karachi)
Environment: Windows, PostgreSQL 18 (`postgresql-x64-18`), Java 23 runtime with `--release 21`,
Spring Boot 3.4.5, Android emulator API 37.2 (16 KB page image), AGP 9.4.1 / Gradle 9.9.1.

## Automated checks

| Check | Command | Result |
|-------|---------|--------|
| Backend unit/integration tests | `backend\mvnw.cmd test` | **5/5 passed** (auth & role protection, full request workflow, race safety, provider-service matching, demo seeder/earnings rule) |
| Live API smoke test | `scripts\test-api.ps1` | **27 assertions passed** against PostgreSQL |
| CRUD verification | `scripts\test-crud.ps1` | **9 assertions passed** (vehicle create/update/delete; service create/update/deactivate; user suspend/reactivate; provider-service toggle) |
| Android debug build | `android-app\gradlew.bat assembleDebug` | **BUILD SUCCESSFUL** |
| APK install | `adb install -r app-debug.apk` | Success |
| Runtime crash check | `adb logcat` | No `FATAL EXCEPTION` from the app |

## Emulator walkthrough

1. Splash → Login rendered correctly.
2. Customer login (`haseeb@example.com`) → home loaded dashboard, default vehicle, services,
   recent request and statistics from PostgreSQL.
3. **Select Service** → Mechanic; Continue enabled after selecting a service (fixed a state bug found here).
4. **Request Details** → issue description entered, problem/payment chips, cost summary.
5. **Confirm Location** → runtime permission granted, real emulator GPS fix, reverse-geocoded address.
6. Request submitted → **Finding Assistance** (polling).
7. Provider (Ali Raza) accepted the same request via the API → app automatically moved to **Track Request**.
8. Status updated to **ON_THE_WAY** → Track Request showed the timeline, provider card, call/message and
   live OpenStreetMap tiles.
9. Provider advanced to ARRIVED → COMPLETED and confirmed cash → customer screen showed
   `Service completed`, payment `PAID`, and the review action.
10. Review screen opened from tracking.
11. Provider login (`ali.raza@provider.quickassist.pk`) → dashboard showed 3 matching requests,
    3 completed, Rs. 4,500 paid earnings; Requests, Earnings and Profile screens verified.
12. Manage Services shown with 3 offered services and toggles/custom-price editor.
13. Admin login (`admin.dispatch@roadside-assist.pk`) → dashboard (customers, providers, requests,
    pipeline, revenue), Users & Providers, Services, Requests and Profile screens verified.

## Screenshots

`documentation\verification\`:

- `customer-home.png`
- `customer-tracking.png`
- `provider-dashboard.png`
- `provider-manage-services.png`
- `admin-dashboard.png`
- `admin-users.png`

## Environment-specific notes discovered during testing

- **Firewall/emulator networking:** the Windows firewall blocked the emulator's path to `10.0.2.2:8080`
  (adding a rule required admin). The app therefore defaults to `127.0.0.1:8080` plus
  `adb reverse tcp:8080 tcp:8080`. `10.0.2.2` remains documented as a standard alternative.
- **IPv6-only bind:** Tomcat initially listened on `::` only, so IPv4 emulator traffic timed out.
  `SERVER_ADDRESS=0.0.0.0` is now the default and is set in `.env`.
- **C: disk space:** the emulator needed a 12 GB userdata partition while C: had ~10 GB free.
  The AVD was created on D: with `ANDROID_AVD_HOME=D:\AndroidAvd` and a 4 GB data partition.
- **H2 reserved word:** the vehicle `year` column was renamed `model_year` because `YEAR` is reserved
  in H2 (used by the test profile).
- **Encrypted token storage:** `EncryptedSharedPreferences` initialised successfully on the emulator;
  the fallback path (private prefs) was not needed.

## Data cleanup

Temporary CRUD test vehicles and service categories were removed after verification. Requests #8 and
#10 created during API/UI testing remain as realistic demo history.
