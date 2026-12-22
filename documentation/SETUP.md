# Kinetic Assist — Setup

> **Fastest path:** if you have Docker installed, run `docker compose up --build -d` from the repo
> root and skip to `documentation/DEPLOY_FREE.md` for cloud hosting or straight to the Android build
> below. The steps here cover a manual machine setup without Docker.

## 1. Prerequisites

| Tool | Version used | Notes |
|------|--------------|-------|
| JDK | 21 target | The build also compiles on newer JDKs with `--release 21`. Android Studio's bundled JBR works for Gradle. |
| Maven | 3.10.1 | `mvnw.cmd` is included. `scripts/run-backend.ps1` also finds a cached Maven automatically. |
| PostgreSQL | 18 | Windows service `postgresql-x64-18` on `localhost:5432`. |
| Android SDK | Platform 37, Build-tools 36.0.0 | Android Studio 2026.x or newer. |
| Android device/emulator | API 24+ | Emulator recommended. |

## 2. Database

Check first, then create only if missing:

```powershell
Get-Service postgresql-x64-18
& "C:\Program Files\PostgreSQL\18\bin\psql.exe" -U postgres -lqt | findstr /i kinetic_assist
```

If the database is missing:

```powershell
& "C:\Program Files\PostgreSQL\18\bin\psql.exe" -U postgres -f database\create_database.sql
```

`create_database.sql` only creates the database. **Tables are created by JPA** when the backend starts.
Demo rows are inserted only when seeding is enabled and the database is empty.

## 3. Backend configuration

```powershell
Copy-Item backend\.env.example backend\.env
```

Edit `backend\.env`:

| Variable | Meaning |
|----------|---------|
| `DB_URL` | Default `jdbc:postgresql://localhost:5432/kinetic_assist` |
| `DB_USERNAME` | Default `postgres` |
| `DB_PASSWORD` | **Your PostgreSQL password** (never committed) |
| `JWT_SECRET` | Long random string, at least 32 characters |
| `DEMO_PASSWORD` | Password given to all seeded demo accounts |
| `APP_SEED_ENABLED` | `true` to insert demo data on first start |
| `SERVER_PORT` | Default `8080` |

Generate a strong JWT secret with PowerShell:

```powershell
[Convert]::ToBase64String((1..48 | ForEach-Object { Get-Random -Max 256 }))
```

## 4. Run the backend

```powershell
.\scripts\run-backend.ps1
```

or directly with Maven:

```powershell
cd backend
.\mvnw.cmd test
.\mvnw.cmd spring-boot:run
```

The API is available at `http://localhost:8080/api`. Public health check: `GET http://localhost:8080/api/health` returns `{"status":"UP"}`.

## 5. Demo data

With `APP_SEED_ENABLED=true` and `DEMO_PASSWORD` set, the first start inserts:
admin, 3 customers, 3 providers, 5 service categories, provider-service links, vehicles,
requests in several statuses, status history, reviews and payments.
See `documentation\DEMO_ACCOUNTS.md`. Seeding never overwrites a non-empty `users` table.

To re-seed from scratch only during development:

```powershell
# export/backup anything you need first
& "C:\Program Files\PostgreSQL\18\bin\psql.exe" -U postgres -d kinetic_assist -c "DROP SCHEMA public CASCADE; CREATE SCHEMA public;"
```

## 6. Android app

Open `android-app\` in Android Studio and run the `app` configuration, or build from the command line:

```powershell
cd android-app
$env:JAVA_HOME = "D:\Android Studio\jbr"   # or any JDK 17+
.\gradlew.bat assembleDebug
```

The APK is at `android-app\app\build\outputs\apk\debug\app-debug.apk`.

### API base URL

The default is `http://127.0.0.1:8080/` with an ADB reverse tunnel (works even when the Windows
firewall blocks the emulator's NAT path):

```powershell
& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" reverse tcp:8080 tcp:8080
```

- Standard emulator alternative: set `apiBaseUrl=http://10.0.2.2:8080/` in `android-app\gradle.properties`
  and rebuild (requires the firewall to allow inbound 8080 for Java).
- Physical phone: change `apiBaseUrl` to your PC's LAN IP (e.g. `http://192.168.1.20:8080/`) and rebuild.
  Phone and PC must be on the same network, and the backend must listen on all interfaces
  (`SERVER_ADDRESS=0.0.0.0`, which is the default).

The app uses cleartext HTTP only for local development (`android:usesCleartextTraffic="true"`).
Use HTTPS for any real deployment.

### Location and maps

- Location permission is requested at runtime. If denied, type the breakdown address manually.
- Maps use OpenStreetMap tiles through osmdroid. No Google Maps API key is required.
- Coordinates are only stored when the device (or a tapped map pin) provides them.

### Tokens

The JWT is stored with `EncryptedSharedPreferences` (Android Keystore). Passwords are never stored.

## 7. Emulator (tested workflow)

```powershell
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
& "$env:ANDROID_HOME\cmdline-tools\latest\bin\avdmanager.bat" create avd -n kinetic_pixel -k "system-images;android-37.2;google_apis_ps16k" -d pixel_6
& "$env:ANDROID_HOME\emulator\emulator.exe" -avd kinetic_pixel -no-snapshot -no-boot-anim
& "$env:ANDROID_HOME\platform-tools\adb.exe" install -r android-app\app\build\outputs\apk\debug\app-debug.apk
```

## 8. Troubleshooting

| Problem | Fix |
|---------|-----|
| `Connection refused` in the app | Backend not running, or wrong `apiBaseUrl` (emulator must use `10.0.2.2`). |
| `fe_sendauth: no password supplied` | Fill `DB_PASSWORD` in `backend\.env`. |
| `password authentication failed` | Wrong PostgreSQL password; do not put it in source code. |
| `JWT_SECRET must be at least 32 characters` | Regenerate a longer secret. |
| Gradle cannot find Java | Set `JAVA_HOME` to Android Studio's `jbr` directory. |
| Location stays empty | Grant permission, enable device GPS, or type the address manually. |
| Map tiles are blank | Check internet access; OSM tiling is a network service. |
