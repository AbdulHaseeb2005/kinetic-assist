# AI Project Context — Kinetic Assist

> **Persistent handover document for AI coding agents.**
> Read this file completely before changing code. It describes the project as it actually exists on
> disk, not an aspirational design. When this document and the source code disagree, **trust the source
> code**, then correct this document.

| Field | Value |
|-------|-------|
| Project | Kinetic Assist |
| Project root | `D:\MAD PROJECT` |
| Document version | 1.0 |
| Last updated | 2026-12-12 |
| Repository state | **No Git repository exists** (`git log`/`git status` unavailable) |
| Current runtime state at handoff | PostgreSQL 18 service running; Spring Boot and Android emulator stopped after testing |
| App debug package | `com.kineticassist.app.debug` |
| App release package | `com.kineticassist.app` |
| Backend base URL | `http://localhost:8080/api` |
| Android API URL | `http://127.0.0.1:8080/` (emulator via `adb reverse`) |

---

## 1. Project Overview

### 1.1 Purpose

Kinetic Assist is a roadside-assistance platform. A stranded customer can register/login, add
vehicles, request assistance, share a breakdown location, watch dispatch status, and review the
completed service. Service providers receive matching requests, accept/decline them, update status,
confirm cash payments, manage which services they offer, and view paid earnings. Administrators
manage customers, providers, service categories, requests, provider assignment, and payments from a
mobile admin interface.

### 1.2 Roles

| Role | Description | Entry point |
|------|-------------|-------------|
| `CUSTOMER` | Vehicle owner requesting assistance | Customer login |
| `PROVIDER` | Roadside technician / captain | Captain login |
| `ADMIN` | Platform administrator | Admin login |

Role separation is enforced twice: Spring Security URL rules in `SecurityConfig` and
`@PreAuthorize` on controller classes, plus `BaseActivity.requireRole()` in Android.

### 1.3 Architecture

```
┌──────────────────────────────────────┐
│ Android app (Java + XML, Material 3) │
│ 29 screen activities, Retrofit       │
│ EncryptedSharedPreferences JWT       │
└───────────────┬──────────────────────┘
                │ HTTP/JSON + Bearer JWT
                ▼
┌──────────────────────────────────────┐
│ Spring Boot 3.4.5 backend (:8080)    │
│ Controller -> Service -> Repository  │
│ Spring Security + JWT + BCrypt       │
└───────────────┬──────────────────────┘
                │ JPA / Hibernate
                ▼
┌──────────────────────────────────────┐
│ PostgreSQL 18 database               │
│ kinetic_assist                       │
└──────────────────────────────────────┘
```

### 1.4 Technology stack

| Layer | Technology |
|-------|------------|
| Android language | Java (source/target 17) |
| Android UI | XML layouts, Material Design 3, AppCompat, RecyclerView, ViewBinding **enabled** |
| Android build | AGP `9.4.1`, Gradle `9.9.1` |
| Android SDK | `compileSdk 37`, `targetSdk 37`, `minSdk 24`, build-tools `36.0.0` |
| Networking | Retrofit `2.11.0`, Gson converter, OkHttp logging `4.12.0` |
| Token storage | `androidx.security:security-crypto:1.1.0` (EncryptedSharedPreferences) |
| Maps | osmdroid `6.1.18` + OpenStreetMap tiles (no Google Maps key) |
| Backend | Java 21 target, Spring Boot `3.4.5`, Spring Web, Data JPA, Security, Validation |
| JWT | JJWT `0.12.6` (HS256) |
| Passwords | BCrypt via Spring Security `PasswordEncoder` |
| Database | PostgreSQL 18 (`kinetic_assist`) |
| Build | Maven 3.10.1 + Maven wrapper |
| Tests | JUnit 5, Spring Boot Test, MockMvc, H2 (`test` profile) |
| Documentation | Markdown |
| Scripts | Windows PowerShell 5.1 |

### 1.5 Development environment observed

| Item | Observed value |
|------|----------------|
| OS | Windows (`win32`) |
| Backend runtime | Java `23.0.2`; compiled with `--release 21` |
| Android Gradle JDK | Android Studio JBR at `D:\Android Studio\jbr` (Java 25.0.3) |
| Android SDK | `C:\Users\92333\AppData\Local\Android\Sdk` |
| ADB | `%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe` |
| Emulator | `emulator.exe` 37.1.11, API 37.2 (`sdk_gphone16k_x86_64`) |
| AVD | `kinetic_pixel`, stored at `D:\AndroidAvd` (`ANDROID_AVD_HOME`) with 4 GB userdata |
| PostgreSQL | Windows service `postgresql-x64-18`, PostgreSQL 18.6, port 5432 |
| Maven | `~/.m2/wrapper/dists/apache-maven-3.10.1/.../bin/mvn.cmd` |
| Git | **Not a Git repository** |

### 1.6 Completion status

The project is a **working MVP** and all three mobile roles were exercised on an emulator against the
live PostgreSQL backend. It is not production-complete (no real payment gateway, no push
notifications, no physical-device test, no release signing). See Sections 6, 7 and 12.

---

## 2. Complete Project Structure

### 2.1 Root

```
D:\MAD PROJECT\
├── .gitignore
├── .env.example                       <- optional overrides for docker compose (demo defaults)
├── docker-compose.yml                 <- one-command local PostgreSQL + backend stack
├── render.yaml                        <- Render free Docker web service blueprint
├── README.md
├── PROGRESS.md
├── AI_PROJECT_CONTEXT.md              <- this document
├── .idea\                             <- IDE metadata (not application source)
├── screens\                           <- ORIGINAL DESIGN REFERENCES (READ-ONLY)
│   ├── 1._splash_screen\{code.html,screen.png}
│   ├── ... (30 design folders total)
│   └── 26._service_request_management_mobile\{code.html,screen.png}
├── kinetic_assist\
│   └── DESIGN.md                      <- original design system (READ-ONLY)
├── android-app\                       <- native Android application
├── backend\                           <- Spring Boot REST API
├── database\                          <- database creation script + notes
├── documentation\                     <- handover/setup/API/verification docs
└── scripts\                           <- run and verification scripts
```

**Important:** the numbered design folders were moved under `screens\`. Some older documentation
still refers to them as if they were at the project root. The actual read-only location is
`D:\MAD PROJECT\screens\`. Never edit/delete `code.html`, `screen.png`, or `DESIGN.md`.

### 2.2 Android application structure

```
android-app\
├── settings.gradle
├── build.gradle                       <- AGP 9.4.1 plugin
├── gradle.properties                  <- API base URL: http://127.0.0.1:8080/
├── local.properties                   <- sdk.dir (gitignored)
├── gradlew / gradlew.bat
├── gradle\wrapper\...
└── app\
    ├── build.gradle                   <- compileSdk 37, viewBinding/buildConfig enabled
    └── src\main\
        ├── AndroidManifest.xml
        ├── java\com\kineticassist\app\
        │   ├── KineticAssistApp.java  <- Application; Retrofit + osmdroid init
        │   ├── BaseActivity.java      <- role guard, header, loading, errors, permission, logout
        │   ├── SplashActivity.java
        │   ├── auth\                   LoginActivity, RegisterActivity, ProviderLoginActivity,
        │   │                           AdminLoginActivity, TokenManager
        │   ├── customer\               CustomerHome, Vehicles, VehicleForm, SelectService,
        │   │                           RequestDetails, ConfirmLocation, FindingAssistance,
        │   │                           TrackRequest, RequestHistory, CustomerProfile, RateReview
        │   ├── provider\               ProviderDashboard, IncomingRequests,
        │   │                           ProviderRequestDetails, CustomerLocation,
        │   │                           ManageServices, ProviderProfile, ProviderEarnings
        │   ├── admin\                  AdminDashboard, AdminUsers, AdminServices,
        │   │                           AdminRequests, AdminRequestDetails, AdminProfile
        │   ├── api\                    ApiClient, AuthApi, CustomerApi, ProviderApi, AdminApi,
        │   │                           repositories, BaseRepository, ApiCallback
        │   ├── models\                 request/response DTO mirrors
        │   ├── adapters\               7 RecyclerView adapters
        │   └── util\                   RoleHome, LocationHelper, ImageUtils, DateUtils,
        │                               UiUtils, IconMapper, RequestDraft
        └── res\
            ├── layout\                 42 XML files (29 activity, 7 item, 6 reusable)
            ├── drawable\               44 vector icons/backgrounds
            ├── menu\                   menu_customer.xml, menu_provider.xml, menu_admin.xml
            ├── color\nav_item_color.xml
            └── values\                 colors.xml, dimens.xml, strings.xml, themes.xml
```

**Missing file note:** `app/build.gradle` references `proguard-rules.pro` in the release build type,
but that file does not currently exist. Debug builds work; a release build has not been verified
(see KB-25).

### 2.3 Backend structure

```
backend\
├── pom.xml
├── Dockerfile                       <- multi-stage Java 21 build for Render
├── .dockerignore
├── mvnw / mvnw.cmd
├── .mvn\wrapper\...
├── .env.example                      <- variable names only; no real secrets
├── .env                              <- LOCAL SECRETS (gitignored; never commit/print)
├── target\                           <- build output (gitignored)
└── src\
    ├── main\java\com\kineticassist\backend\
    │   ├── KineticAssistApplication.java
    │   ├── config\        SecurityConfig, DataSeeder
    │   ├── controller\    Auth, Customer, Provider, Admin, ServiceCatalog
    │   ├── service\       AuthService, CustomerService, ProviderOperationsService,
    │   │                  AdminService, RequestStatusService, PaymentService, DtoMapper
    │   ├── repository\    10 Spring Data JPA repositories
    │   ├── entity\        User, Vehicle, ServiceCategory, ProviderProfile,
    │   │                  ProviderAvailability, ProviderService, ServiceRequest,
    │   │                  RequestStatusHistory, Review, Payment
    │   ├── enums\         Role, RequestStatus, PaymentStatus, PaymentMethod, ProblemType
    │   ├── dto\           auth, user, vehicle, service, request, review, payment,
    │   │                  dashboard, admin, error
    │   ├── security\      JwtService, JwtAuthFilter, CustomUserDetailsService,
    │   │                  SecurityErrorWriter, SecurityUtils
    │   └── exception\     ApiException + concrete exceptions, GlobalExceptionHandler
    ├── main\resources\application.yml
    └── test\
        ├── java\com\kineticassist\backend\KineticAssistApiTest.java
        ├── java\com\kineticassist\backend\DemoDataSeederTest.java
        └── resources\application-test.yml
```

### 2.4 Database, docs and scripts

```
database\
├── create_database.sql   <- creates ONLY the database; idempotent
└── README.md             <- order of operations; no table DDL

documentation\
├── SETUP.md
├── DEPLOY_FREE.md        <- Render + Neon free deployment guide
├── API.md
├── DB_SCHEMA.md
├── SCREEN_INVENTORY.md
├── DEMO_ACCOUNTS.md
├── VERIFICATION.md
└── verification\         <- 6 emulator screenshots

scripts\
├── run-backend.ps1       <- loads backend/.env, runs Maven spring-boot:run
├── test-api.ps1          <- 27-assertion live API workflow test
└── test-crud.ps1         <- 9-assertion CRUD test
```

### 2.5 Generated / ignored

`.gitignore` excludes `backend/.env`, `backend/run.log`, `backend/target/`, `local.properties`,
Gradle build output, APKs and IDE-specific Android files. The APK is produced at
`android-app\app\build\outputs\apk\debug\app-debug.apk`.

---

## 3. Android Application Documentation

### 3.1 Architecture and patterns

- **One Activity per screen**, explicit `Intent` navigation. No Navigation Component, no Compose, no Kotlin.
- `BaseActivity` provides:
  - `requireRole("CUSTOMER" | "PROVIDER" | "ADMIN")` with redirect to login/role home.
  - Header setup (`view_app_header.xml`), avatar -> profile, notification icon hidden.
  - Loading overlay, Toast errors, 401 -> clear session + login.
  - Runtime location permission launcher.
  - Logout confirmation.
- `TokenManager` saves the JWT and user summary; `ApiClient` attaches it as `Authorization: Bearer`.
- UI uses `findViewById` throughout. **ViewBinding is enabled in `app/build.gradle` but generated
  binding classes are not currently referenced by activities.** This is a documented deviation.
- All app screens are `android:exported="false"` except `SplashActivity` (launcher).

### 3.2 All 29 screen activities

| # | Screen | Activity | XML Layout | Role | Backend API used | Verified status |
|---|--------|----------|------------|------|------------------|-----------------|
| 1 | Splash | `SplashActivity` | `activity_splash.xml` | Any | none | VERIFIED (launch → login/session route) |
| 2 | Login | `auth.LoginActivity` | `activity_login.xml` | Any | `POST /api/auth/login` | VERIFIED (emulator) |
| 3 | Registration | `auth.RegisterActivity` | `activity_register.xml` | Customer | `POST /api/auth/register` | IMPLEMENTED; API test passed; UI not manually exercised |
| 4 | Customer home | `customer.CustomerHomeActivity` | `activity_customer_home.xml` | Customer | `GET /api/customer/dashboard`, `/customer/vehicles`, `/services` | VERIFIED (emulator) |
| 5 | My vehicles | `customer.VehiclesActivity` | `activity_vehicles.xml` | Customer | `GET/DELETE /api/customer/vehicles`, `PUT /vehicles/{id}` | VERIFIED (list/default); delete UI not clicked |
| 6 | Add/edit vehicle | `customer.VehicleFormActivity` | `activity_vehicle_form.xml` | Customer | `POST /api/customer/vehicles`, `PUT /vehicles/{id}` | IMPLEMENTED; API CRUD passed; UI not manually exercised |
| 7 | Select service | `customer.SelectServiceActivity` | `activity_select_service.xml` | Customer | `GET /services`, `GET /customer/vehicles` | VERIFIED (emulator; state bug fixed) |
| 8 | Incident briefing | `customer.RequestDetailsActivity` | `activity_request_details.xml` | Customer | none (draft) | VERIFIED (description/chips); photo picker not exercised |
| 9 | Confirm location | `customer.ConfirmLocationActivity` | `activity_confirm_location.xml` | Customer | `POST /customer/requests` | VERIFIED (GPS + submit) |
| 10 | Finding assistance | `customer.FindingAssistanceActivity` | `activity_finding_assistance.xml` | Customer | `GET /customer/requests/{id}`, `POST .../cancel` | VERIFIED (polling/navigation); cancel not clicked |
| 11 | Track request | `customer.TrackRequestActivity` | `activity_track_request.xml` | Customer | `GET /customer/requests/{id}`, cancel, pay, review nav | VERIFIED (map, timeline, provider, completion, payment) |
| 12 | Request history | `customer.RequestHistoryActivity` | `activity_request_history.xml` | Customer | `GET /customer/requests` | VERIFIED (emulator) |
| 13 | Customer profile | `customer.CustomerProfileActivity` | `activity_customer_profile.xml` | Customer | `GET/PUT /customer/profile` | VERIFIED display; update not UI-tested |
| 14 | Rate/review | `customer.RateReviewActivity` | `activity_rate_review.xml` | Customer | `GET /customer/requests/{id}`, `POST .../review` | Screen opened; API review test passed; submit not UI-clicked |
| 15 | Provider login | `auth.ProviderLoginActivity` | `activity_provider_login.xml` | Provider | `POST /api/auth/provider/login` | VERIFIED (emulator) |
| 16 | Provider dashboard | `provider.ProviderDashboardActivity` | `activity_provider_dashboard.xml` | Provider | `GET /provider/dashboard`, `/profile`, accept/reject | VERIFIED (emulator) |
| 17 | Incoming requests | `provider.IncomingRequestsActivity` | `activity_incoming_requests.xml` | Provider | `GET /provider/requests/available`, accept/reject | VERIFIED list; accept API tested |
| 18 | Provider request details | `provider.ProviderRequestDetailsActivity` | `activity_provider_request_details.xml` | Provider | `GET /provider/requests/{id}`, accept/reject/status/payment | IMPLEMENTED; API paths tested; UI not manually exercised |
| 19 | Customer location | `provider.CustomerLocationActivity` | `activity_customer_location.xml` | Provider | none (extras from request DTO) | IMPLEMENTED; not manually exercised |
| 20 | Manage services | `provider.ManageServicesActivity` | `activity_manage_services.xml` | Provider | `GET/PUT /provider/services` | VERIFIED (emulator; toggle API tested) |
| 21 | Provider profile | `provider.ProviderProfileActivity` | `activity_provider_profile.xml` | Provider | `GET/PUT /provider/profile`, `GET /provider/services` | VERIFIED display; save not UI-tested |
| 22 | Provider earnings | `provider.ProviderEarningsActivity` | `activity_provider_earnings.xml` | Provider | `GET /provider/earnings`, `POST .../payment/confirm` | VERIFIED (emulator; paid-only rule) |
| 23 | Admin login | `auth.AdminLoginActivity` | `activity_admin_login.xml` | Admin | `POST /api/auth/admin/login` | VERIFIED (emulator) |
| 24 | Admin dashboard | `admin.AdminDashboardActivity` | `activity_admin_dashboard.xml` | Admin | `GET /admin/dashboard` | VERIFIED (emulator) |
| 25 | Users & providers | `admin.AdminUsersActivity` | `activity_admin_users.xml` | Admin | `GET /admin/users`, `PUT /users/{id}/status` | VERIFIED list; suspend API tested |
| 26 | Services | `admin.AdminServicesActivity` | `activity_admin_services.xml` | Admin | `GET/POST/PUT/DELETE /admin/services` | VERIFIED list; CRUD API passed; dialog not UI-tested |
| 27 | Requests | `admin.AdminRequestsActivity` | `activity_admin_requests.xml` | Admin | `GET /admin/requests` | VERIFIED (emulator) |
| 28 | Admin request details | `admin.AdminRequestDetailsActivity` | `activity_admin_request_details.xml` | Admin | `GET /admin/requests/{id}`, assign/status/payment | IMPLEMENTED; assign API passed; UI not manually exercised |
| 29 | Admin profile | `admin.AdminProfileActivity` | `activity_admin_profile.xml` | Admin | `GET/PUT /admin/profile` | VERIFIED display; save not UI-tested |

`BaseActivity` is abstract infrastructure, not a screen. `KineticAssistApp` is the Application class.

### 3.3 Original designs and duplicates

There are **30 design folders / 26 unique mobile designs**. Actual read-only path: `screens\`.

| Design folder(s) | Decision | Android screen |
|------------------|----------|----------------|
| `5._my_vehicles_1` / `5._my_vehicles_2` | Same screen; `_1` primary, `_2` alternate state | `VehiclesActivity` |
| `22._admin_login` desktop card / `22._admin_login_mobile` | Use `_mobile`; ignore desktop | `AdminLoginActivity` |
| `23._admin_dashboard` wide / `23._admin_dashboard_mobile` | Use `_mobile`; ignore wide | `AdminDashboardActivity` |
| `24._user_provider_management` table / `_mobile` | Use `_mobile`; ignore desktop table | `AdminUsersActivity` |
| `25._service_management_mobile` | Mobile only | `AdminServicesActivity` |
| `26._service_request_management_mobile` | Mobile only; detail preview became a screen | `AdminRequestsActivity` + `AdminRequestDetailsActivity` |
| No design | Provider earnings tab had no screen design | `ProviderEarningsActivity` built in the design language |
| No design | Admin profile tab had no dedicated design | `AdminProfileActivity` built in the profile pattern |

### 3.4 Navigation and entry points

- Launcher: `SplashActivity` (only exported activity).
- Token absent → `LoginActivity`.
- Token present → `RoleHome.start()` routes by stored role:
  - CUSTOMER → `CustomerHomeActivity`
  - PROVIDER → `ProviderDashboardActivity`
  - ADMIN → `AdminDashboardActivity`
- Bottom navigation is included per top-level screen and reopens top-level activities with
  `FLAG_ACTIVITY_REORDER_TO_FRONT` (`RoleHome.setupCustomerNav/ProviderNav/AdminNav`).
- Detail screens are normal `Intent` pushes; back returns to the caller.
- Role mismatch in `requireRole` routes to the correct role home instead of showing the screen.
- Logout clears encrypted prefs and clears the back stack to `LoginActivity`.

### 3.5 Layouts and reusable components

Reusable layouts:

| File | Purpose |
|------|---------|
| `view_app_header.xml` | Logo, title/subtitle, back, hidden notifications, avatar |
| `view_bottom_nav_customer.xml` | Home / Vehicles / History / Profile |
| `view_bottom_nav_provider.xml` | Dashboard / Requests / Earnings / Profile |
| `view_bottom_nav_admin.xml` | Dashboard / Users / Services / Requests / Profile |
| `view_loading.xml` | Full-screen dimmed loading overlay (`loadingOverlay`, `loadingText`) |
| `view_empty_state.xml` | Empty icon/title/message (`emptyState` and children) |

Item layouts: `item_service.xml`, `item_vehicle.xml`, `item_request.xml`,
`item_provider_service.xml`, `item_admin_user.xml`, `item_admin_service.xml`, `item_payment.xml`.

### 3.6 Design system actually implemented

Source: `res\values\colors.xml`, `dimens.xml`, `themes.xml`; original specification:
`kinetic_assist\DESIGN.md`.

| Token | Value |
|-------|-------|
| Ink / primary text | `#17181A` |
| Primary CTA | `#FFB400` |
| Primary soft | `#FFF4D6` |
| Secondary blue | `#2F6FED` |
| Secondary soft | `#E8EFFF` |
| Teal / en route | `#14A3A3` |
| Success / completed | `#1FA463` |
| Error / destructive | `#E5484D` |
| Surface | `#FFFFFF` |
| Secondary surface | `#F5F7FA` |
| Border | `#E5E7EB` |
| Muted text | `#6B7280` |
| Card radius | `16dp` |
| Input radius | `12dp` |
| Primary button height | `52dp` |
| Secondary button height | `48dp` |
| Screen margin | `16dp` / `24dp` large |
| Header height | `64dp` |
| Touch target | `48dp` |

Typography (actual styles in `themes.xml`): Display 32sp bold, Headline 20sp bold, Title 16sp bold,
Body 14sp, BodySmall 12sp muted, Label 13sp bold. Font family is system `sans-serif` (the design
specified Inter; no bundled Inter font). Theme parent is `Theme.Material3.Light.NoActionBar`, light
theme only, white status/navigation bars with dark icons.

### 3.7 Adapters, models, API layer, utilities

**Adapters** (`com.kineticassist.app.adapters`):
`ServiceAdapter`, `VehicleAdapter`, `RequestAdapter` (reused for customer history, provider lists and
admin lists), `ProviderServiceAdapter`, `AdminUserAdapter`, `AdminServiceAdapter`,
`PaymentAdapter` (optional `onMarkPaid` listener for provider pending cash).

**Models** (`com.kineticassist.app.models`): `UserDto`, `LoginResponse`, `LoginRequest`,
`RegisterRequest`, `VehicleDto`, `VehicleRequest`, `ServiceCategoryDto`, `ProviderServiceDto`,
`ServiceRequestDto`, `ContactDto`, `StatusHistoryDto`, `ReviewDto`, `PaymentDto`,
`ProviderProfileDto`, `CustomerDashboardDto`, `ProviderDashboardDto`, `AdminDashboardDto`,
`EarningsDto`, `AdminUserDto`, `ApiError`, plus request bodies (`CreateServiceRequestBody`,
`ReviewRequestBody`, `StatusUpdateBody`, `AvailabilityBody`, `ProfileUpdateBody`,
`ProviderProfileUpdateBody`, `ProviderServiceUpdateBody`, `ServiceCategoryBody`, `UserStatusBody`,
`AssignProviderBody`, `PaymentStatusBody`). Models use public fields for simple Gson mapping.

**API layer**:
- `ApiClient` — singleton Retrofit; base URL from `BuildConfig.API_BASE_URL`; 30s timeouts; auth
  interceptor; BASIC logging only in debug.
- Interfaces: `AuthApi`, `CustomerApi`, `ProviderApi`, `AdminApi`.
- Repositories: `AuthRepository`, `CustomerRepository`, `ProviderRepository`, `AdminRepository`
  extend `BaseRepository`; `BaseRepository.enqueue()` maps HTTP errors and network failures to
  `ApiCallback<T>.onError(message, statusCode)`.
- `TokenManager` — JWT in EncryptedSharedPreferences (`AES256_SIV` keys, `AES256_GCM` values);
  falls back to private SharedPreferences only if the Android Keystore setup fails.
- The JWT is **never** logged or stored in plain text; passwords are never stored.

### 3.8 Permissions, location, maps, images

`AndroidManifest.xml` permissions:

```
INTERNET
ACCESS_NETWORK_STATE
ACCESS_FINE_LOCATION
ACCESS_COARSE_LOCATION
```

No camera/storage permissions (photo picker uses the system `GetContent` contract).

**Location** (`util.LocationHelper`):
- Uses `LocationManager` (GPS/NETWORK), `getLastKnownLocation`, then `requestSingleUpdate` with a
  15-second timeout. No Play Services/FusedLocation dependency.
- `BaseActivity.withLocationPermission()` requests fine+coarse at runtime.
- If permission/fix is unavailable, the customer must type the address; coordinates are never
  invented by app code.
- Reverse geocoding uses `Geocoder` on a background thread; fallback is `"lat, lng"`.
- In `ConfirmLocationActivity`, tapping the OSM map sets the pin; this is user-selected, not invented.

**Maps** (`osmdroid`):
- `MapView` + `TileSourceFactory.MAPNIK`, internet tiles, attribution inherent to osmdroid.
- Used in Confirm Location, Track Request, Provider Dashboard, Provider Request Details,
  Customer Location.
- `KineticAssistApp` sets the osmdroid user agent to the package name.
- No Google Maps API key is used.
- Observed: the Confirm Location map can show a blank/grid background for a few seconds while tiles
  download; Track Request loaded tiles correctly.

**Photo attachment**:
- `RequestDetailsActivity` uses `ActivityResultContracts.GetContent("image/*")`.
- `ImageUtils.uriToBase64` downsamples to max 1000 px and JPEG quality 60, Base64 `NO_WRAP`.
- Backend rejects images larger than ~1.5 million Base64 characters (roughly 1 MB).
- Stored in `service_requests.image_base64` (`TEXT`) and returned in `ServiceRequestDto`.
- Optional; no photo is required to submit.

### 3.9 Polling and UI states

| Screen | Refresh behavior |
|--------|------------------|
| `FindingAssistanceActivity` | `GET request` every 4 seconds while started; navigates to Track when status ≠ PENDING |
| `TrackRequestActivity` | `GET request` every 5 seconds while started; stops in `onStop` |
| `IncomingRequestsActivity` | `GET available` every 10 seconds while started |
| Admin requests | No timer; reloads on `onResume` and after actions |
| Provider dashboard | Reloads on `onResume` and after availability/accept/reject |
| Customer home | Reloads on `onResume` |

**Known inefficiency:** several screens trigger an immediate API load in `onCreate` and again from
`onResume`/the polling `onStart`, producing duplicate requests.

UI states implemented across screens: full-screen loading overlay (`view_loading`), empty states
(`view_empty_state` where lists exist), Toast errors from `BaseActivity.handleApiError`, and
success/error HTTP status mapping in `BaseRepository`.

---

## 4. Backend Documentation

### 4.1 Build and runtime

- Spring Boot `3.4.5` (parent), Java release `21`, JJWT `0.12.6`.
- Dependencies: Web, Data JPA, Security, Validation, PostgreSQL runtime, JJWT, Test,
  Spring Security Test, H2 (test).
- Maven wrapper included (`mvnw.cmd`); `scripts/run-backend.ps1` also locates cached Maven 3.10.1.
- Server defaults: address `0.0.0.0`, port `8080`.
- JPA `ddl-auto` from `DDL_AUTO` (default `update`); `open-in-view=false`; UTC JDBC timezone.
- Jackson writes dates as ISO strings.

### 4.2 Package responsibilities

| Package | Responsibility |
|---------|----------------|
| `controller` | HTTP mapping and auth principal injection |
| `service` | Business rules, transactions, DTO mapping |
| `repository` | Spring Data JPA queries and locking |
| `entity` | JPA entities |
| `dto` | Request/response records with validation |
| `security` | JWT creation/filter, user details, 401/403 JSON, current user |
| `config` | Security chain, CORS, demo seeder |
| `exception` | Typed API exceptions + global JSON error handler |
| `enums` | Role, RequestStatus, PaymentStatus, PaymentMethod, ProblemType |

### 4.3 API reference (actual controller mappings)

All endpoints are JSON under `/api`. Authentication is Bearer JWT unless noted.

#### Health — `HealthController`

| Method | Path | Auth | Result |
|--------|------|------|--------|
| GET | `/api/health` | public | `{"status":"UP"}` (used by Render health check) |

#### Authentication — `AuthController`

| Method | Path | Auth | Body | Result |
|--------|------|------|------|--------|
| POST | `/api/auth/register` | public | fullName, email, phone, password | 201 + `LoginResponse` (CUSTOMER only) |
| POST | `/api/auth/login` | public | email, password | 200 + token (any role) |
| POST | `/api/auth/provider/login` | public | email, password | 200; provider role required |
| POST | `/api/auth/admin/login` | public | email, password | 200; admin role required |
| GET | `/api/auth/me` | token | — | current `UserDto` |
| PUT | `/api/auth/me` | token | fullName, phone | updated `UserDto` |

`LoginResponse`: `{ token, role, user: UserDto }`.

#### Customer — `CustomerController` (`ROLE_CUSTOMER`)

| Method | Path | Purpose |
|--------|------|---------|
| GET/PUT | `/api/customer/profile` | Read/update own profile |
| GET | `/api/customer/vehicles` | Own vehicles, default first |
| POST | `/api/customer/vehicles` | Add vehicle (plate unique across app) |
| PUT | `/api/customer/vehicles/{id}` | Update own vehicle |
| DELETE | `/api/customer/vehicles/{id}` | Delete own vehicle; promotes another default |
| GET | `/api/services` | Active service categories (any authenticated role) |
| POST | `/api/customer/requests` | Create request (PENDING) |
| GET | `/api/customer/requests?status=` | Own requests, newest first |
| GET | `/api/customer/requests/{id}` | Own request detail + history/review/payment |
| POST | `/api/customer/requests/{id}/cancel` | Cancel PENDING/ACCEPTED |
| POST | `/api/customer/requests/{id}/review` | One review, COMPLETED only |
| POST | `/api/customer/requests/{id}/payment/pay` | Demo online payment (ONLINE_DEMO only) |
| GET | `/api/customer/dashboard` | Counts + active request + 5 recent |

#### Provider — `ProviderController` (`ROLE_PROVIDER`)

| Method | Path | Purpose |
|--------|------|---------|
| GET/PUT | `/api/provider/profile` | Profile + offered services |
| PUT | `/api/provider/availability` | `online`, optional latitude/longitude |
| GET | `/api/provider/dashboard` | Counts, earnings, available + recent |
| GET | `/api/provider/services` | `provider_services` list |
| PUT | `/api/provider/services/{categoryId}` | Active toggle + optional custom price |
| GET | `/api/provider/requests/available` | PENDING unassigned requests matching offered services |
| GET | `/api/provider/requests/assigned?status=` | Assigned requests |
| GET | `/api/provider/requests/{id}` | Assigned detail, or unassigned PENDING |
| POST | `/api/provider/requests/{id}/accept` | Race-safe accept |
| POST | `/api/provider/requests/{id}/reject` | Decline a PENDING request |
| PUT | `/api/provider/requests/{id}/status` | ON_THE_WAY / ARRIVED / COMPLETED |
| POST | `/api/provider/requests/{id}/payment/confirm` | Mark CASH payment PAID |
| GET | `/api/provider/earnings` | Paid + pending payments (paid-only totals) |

#### Admin — `AdminController` (`ROLE_ADMIN`)

| Method | Path | Purpose |
|--------|------|---------|
| GET | `/api/admin/dashboard` | Platform statistics + recent requests |
| GET | `/api/admin/users?role=&active=&q=` | Customer/provider directory |
| PUT | `/api/admin/users/{id}/status` | Activate/suspend; self-suspend blocked |
| GET | `/api/admin/providers?online=` | Provider accounts |
| GET | `/api/admin/provider-profiles` | Profiles incl. offered services (assignment UI) |
| GET | `/api/admin/services` | All categories, including inactive |
| POST | `/api/admin/services` | Create category |
| PUT | `/api/admin/services/{id}` | Update category |
| DELETE | `/api/admin/services/{id}` | Soft-deactivate (never hard-deletes) |
| GET | `/api/admin/requests?status=` | All requests |
| GET | `/api/admin/requests/{id}` | Request detail |
| POST | `/api/admin/requests/{id}/assign` | Assign eligible provider; PENDING only |
| PUT | `/api/admin/requests/{id}/status` | Authorised status transition |
| GET | `/api/admin/payments` | Payment list |
| PUT | `/api/admin/payments/{id}/status` | PAID or CANCELLED only |
| GET/PUT | `/api/admin/profile` | Admin account |

Error body shape: `{ timestamp, status, error, message, path }`.

### 4.4 Services and business logic

| Service | Responsibilities |
|---------|------------------|
| `AuthService` | Register customer, login with optional expected role, current user, profile update |
| `CustomerService` | Profile, vehicle ownership CRUD, request creation, ownership-filtered lists/detail, cancel, review, demo pay, dashboard |
| `ProviderOperationsService` | Profile/availability, offered services, matching, accept/reject, assigned status, cash confirm, earnings, dashboard |
| `AdminService` | Dashboard, user search/status, provider list/profiles, category CRUD/deactivate, request list/detail/assign/status, payments, profile |
| `RequestStatusService` | Single validated transition point; writes history; timestamps; creates payment on completion; cancels payment on cancel/reject; increments provider jobs |
| `PaymentService` | Creates PENDING payment on completion; PAID only after COMPLETED; cancel pending payment |
| `DtoMapper` | Entity → DTO mapping; includes status history, review, payment, provider rating |
| `DataSeeder` | Demo data, gated and idempotent-by-empty-users |

### 4.5 Repositories

`UserRepository`, `VehicleRepository`, `ServiceCategoryRepository`, `ProviderProfileRepository`,
`ProviderAvailabilityRepository`, `ProviderServiceRepository`, `ServiceRequestRepository`,
`RequestStatusHistoryRepository`, `ReviewRepository`, `PaymentRepository`.

Notable queries:
- `ServiceRequestRepository.findByIdForUpdate` uses `@Lock(PESSIMISTIC_WRITE)`.
- `findAvailableForProvider(categoryIds)` selects PENDING, unassigned requests in those categories.
- `RequestStatusHistoryRepository.findByRequestIdOrderByCreatedAtAscIdAsc`.
- `ReviewRepository.averageRatingForProvider`.
- `PaymentRepository.findEarnedByProvider`, `findPendingForProvider`, `sumEarnedByProvider`,
  `sumEarnedByProviderSince`, `sumAllPaid`.

### 4.6 Entities and relationships

| Entity | Table | Key relationships |
|--------|-------|-------------------|
| `User` | `users` | implements `UserDetails`; 1-N vehicles (customer); 1-1 profile/availability (provider); provider on requests |
| `Vehicle` | `vehicles` | N-1 customer |
| `ServiceCategory` | `service_categories` | 1-N provider_services, requests |
| `ProviderProfile` | `provider_profiles` | 1-1 user (provider) |
| `ProviderAvailability` | `provider_availability` | 1-1 user (provider) |
| `ProviderService` | `provider_services` | N-1 provider user, N-1 category; unique pair |
| `ServiceRequest` | `service_requests` | N-1 customer/vehicle/category/provider; `@Version` |
| `RequestStatusHistory` | `request_status_history` | N-1 request, optional actor |
| `Review` | `reviews` | 1-1 request; N-1 customer/provider |
| `Payment` | `payments` | 1-1 request |

### 4.7 Validation

Bean Validation is used on request DTOs (`@NotBlank`, `@Email`, `@Size`, `@Min/@Max`,
`@DecimalMin`, `@NotNull`, `@Pattern`). Examples:
- Register password 8–72 characters; phone pattern.
- Vehicle make/model/plate required; year 1950–2100.
- Service category price non-negative, ETA 5–240 minutes.
- Request description required, max 1000; coordinates validated ranges.
- Review rating 1–5; comment max 500.
- Image size is enforced in `CustomerService` (max ~1.5M Base64 chars).

`GlobalExceptionHandler` converts validation, bad input, typed API exceptions, access denied and
unexpected errors into the JSON error shape.

### 4.8 Security, JWT, roles

- Stateless sessions; CSRF disabled; CORS allows all origins/methods (development posture).
- `/api/auth/**` is currently configured as `permitAll` for **all methods**; `/api/customer/**`
  requires CUSTOMER; `/api/provider/**` requires PROVIDER; `/api/admin/**` requires ADMIN; other
  requests authenticated. The broad auth matcher causes KB-02.
- `JwtAuthFilter` runs on every request; absent/invalid token leaves the context unauthenticated.
- JWT: HS256, 24-hour default expiry, claims `sub` (email), `uid`, `role`. Secret from `JWT_SECRET`;
  if blank at startup a random dev key is generated (tokens invalidate on restart and a warning is
  logged). Production must set `JWT_SECRET`.
- Passwords: BCrypt (`BCryptPasswordEncoder`), hashes only in DB.
- 401/403 responses are JSON via `SecurityErrorWriter`.
- Data ownership checks are in services: customer requests/vehicles filtered by customer ID;
  provider request updates require assignment; admin has global access.
- **Known security gap:** `/api/auth/me` and `PUT /api/auth/me` are under `permitAll`, so an
  unauthenticated `GET /api/auth/me` reaches the controller with `null` principal and currently
  produces a 500 instead of 401. See Issues KB-02. Tokens also cannot be revoked before expiry
  (logout is client-side only).

### 4.9 Request status workflow

Validated in `RequestStatusService` using `RequestStatus.allowedNextStatuses()`:

```
PENDING    -> ACCEPTED | CANCELLED | REJECTED
ACCEPTED   -> ON_THE_WAY | CANCELLED
ON_THE_WAY -> ARRIVED | COMPLETED
ARRIVED    -> COMPLETED
COMPLETED / CANCELLED / REJECTED -> terminal
```

Additional role rules:
- Providers can set only ON_THE_WAY, ARRIVED, COMPLETED; completion requires ARRIVED.
- Customers can cancel PENDING/ACCEPTED only.
- Admin can drive the same transition graph (used for force cancel/complete).
- Every successful transition inserts `request_status_history` with actor and note.
- ACCEPTED requires a provider already assigned.

### 4.10 Provider-service matching

- `provider_services` links providers to categories, with `active` and optional `custom_price`.
- Available requests are PENDING + unassigned + category in the provider's active links.
- Provider accept validates the same active link.
- Admin assignment validates the link and active provider account.
- Estimated price: provider custom price when assigned, otherwise category base price.
- New providers are created with links to all active categories if none exist.
- **Known bug:** availability/online state is not part of the matching query; an offline provider
  can still list and accept requests (KB-01).

### 4.11 Race-safe acceptance

`acceptRequest` calls `findByIdForUpdate` (pessimistic write lock), rejects if status is not PENDING
or a provider is already assigned, then assigns and transitions to ACCEPTED. `ServiceRequest` also
has an optimistic `@Version` column. The second-provider 409 case is covered by
`KineticAssistApiTest.secondProviderCannotAcceptSameRequest`.

### 4.12 Payments and earnings

- COMPLETED request → one `Payment` with status PENDING (amount = final/estimated, method from request).
- CASH → provider `POST /payment/confirm` (or admin mark paid).
- ONLINE_DEMO → customer `POST /customer/requests/{id}/payment/pay` or admin mark paid.
- PAID requires request COMPLETED; PAID cannot be cancelled; PENDING can be cancelled.
- Earnings totals/list include only request.status COMPLETED and payment.status PAID.
- Pending payments are listed separately and excluded from totals.
- "This month" uses paidAt >= first day of the current UTC month.
- No real payment gateway is connected; `PaymentDto.demoNotice` explains this.

### 4.13 Database seeding

`DataSeeder` (ApplicationRunner) runs only when **all** are true:
1. `APP_SEED_ENABLED=true`
2. `DEMO_PASSWORD` is non-blank
3. `users` table is empty

It creates: 1 admin, 3 customers, 3 providers, 5 categories, provider links, 3 vehicles,
5 requests (PENDING, ACCEPTED, ARRIVED, COMPLETED+PENDING cash, COMPLETED+PAID online), history,
1 review, 2 payments. All demo accounts share `DEMO_PASSWORD`; no password is hardcoded.

---

## 5. Database Documentation

### 5.1 Identity and configuration

| Item | Value |
|------|-------|
| Engine | PostgreSQL 18.6 |
| Database | `kinetic_assist` |
| Host/port | `localhost:5432` |
| Service | `postgresql-x64-18` |
| Tables | 10, managed by JPA (`ddl-auto=update`) |
| Creation script | `database\create_database.sql` (database only, idempotent) |
| Table DDL | None in SQL files; Hibernate creates/updates |
| Demo data | `DataSeeder` only (no seed SQL) |

Credentials are read from `backend\.env` (`DB_URL`, `DB_USERNAME`, `DB_PASSWORD`). This document
does not contain the password or JWT secret.

### 5.2 Tables and columns (live-inspected)

**`users`**

| Column | Type | Constraints |
|--------|------|-------------|
| id | bigint | PK, identity |
| full_name | varchar(120) | NOT NULL |
| email | varchar(160) | NOT NULL, UNIQUE |
| phone | varchar(40) | NULL |
| password_hash | varchar(100) | NOT NULL (BCrypt) |
| role | varchar(20) | NOT NULL, CHECK role |
| active | boolean | NOT NULL |
| created_at | timestamptz | NOT NULL |

**`vehicles`**

| Column | Type | Constraints |
|--------|------|-------------|
| id | bigint | PK |
| customer_id | bigint | NOT NULL, FK users(id) |
| make | varchar(60) | NOT NULL |
| model | varchar(60) | NOT NULL |
| model_year | integer | NULL (renamed from reserved `year`) |
| plate_number | varchar(30) | NOT NULL, UNIQUE |
| color | varchar(40) | NULL |
| is_default | boolean | NOT NULL |
| created_at | timestamptz | NOT NULL |

**`service_categories`**

| Column | Type | Constraints |
|--------|------|-------------|
| id | bigint | PK |
| name | varchar(80) | NOT NULL, UNIQUE |
| description | varchar(500) | NULL |
| base_price | numeric(10,2) | NOT NULL |
| eta_minutes | integer | NOT NULL |
| icon_key | varchar(40) | NULL |
| active | boolean | NOT NULL |
| created_at | timestamptz | NOT NULL |

**`provider_profiles`**

| Column | Type | Constraints |
|--------|------|-------------|
| id | bigint | PK |
| user_id | bigint | NOT NULL, UNIQUE, FK users(id) |
| skills | varchar(300) | NULL |
| bio | varchar(500) | NULL |
| rating | double precision | NOT NULL |
| total_jobs | integer | NOT NULL |
| verified | boolean | NOT NULL |
| created_at | timestamptz | NOT NULL |

**`provider_availability`**

| Column | Type | Constraints |
|--------|------|-------------|
| id | bigint | PK |
| user_id | bigint | NOT NULL, UNIQUE, FK users(id) |
| is_online | boolean | NOT NULL |
| latitude | double precision | NULL |
| longitude | double precision | NULL |
| updated_at | timestamptz | NOT NULL |

**`provider_services`**

| Column | Type | Constraints |
|--------|------|-------------|
| id | bigint | PK |
| provider_id | bigint | NOT NULL, FK users(id) |
| service_category_id | bigint | NOT NULL, FK service_categories(id) |
| active | boolean | NOT NULL |
| custom_price | numeric(10,2) | NULL |

Unique: `(provider_id, service_category_id)` (`uk_provider_service`).

**`service_requests`**

| Column | Type | Constraints |
|--------|------|-------------|
| id | bigint | PK |
| customer_id | bigint | NOT NULL, FK users(id) |
| vehicle_id | bigint | NOT NULL, FK vehicles(id) |
| service_category_id | bigint | NOT NULL, FK service_categories(id) |
| provider_id | bigint | NULL, FK users(id) |
| status | varchar(20) | NOT NULL, CHECK status |
| problem_type | varchar(30) | NOT NULL, CHECK problem type |
| payment_method | varchar(20) | NOT NULL, CHECK CASH/ONLINE_DEMO |
| description | varchar(1000) | NOT NULL |
| landmark | varchar(200) | NULL |
| address | varchar(300) | NULL |
| latitude | double precision | NULL |
| longitude | double precision | NULL |
| image_base64 | text | NULL |
| estimated_price | numeric(10,2) | NULL |
| final_price | numeric(10,2) | NULL |
| created_at | timestamptz | NOT NULL |
| accepted_at | timestamptz | NULL |
| completed_at | timestamptz | NULL |
| cancelled_at | timestamptz | NULL |
| version | bigint | NOT NULL (optimistic lock) |

**`request_status_history`**

| Column | Type | Constraints |
|--------|------|-------------|
| id | bigint | PK |
| request_id | bigint | NOT NULL, FK service_requests(id) |
| status | varchar(20) | NOT NULL, CHECK status |
| changed_by_user_id | bigint | NULL, FK users(id) |
| note | varchar(300) | NULL |
| created_at | timestamptz | NOT NULL |

**`reviews`**

| Column | Type | Constraints |
|--------|------|-------------|
| id | bigint | PK |
| request_id | bigint | NOT NULL, UNIQUE, FK service_requests(id) |
| customer_id | bigint | NOT NULL, FK users(id) |
| provider_id | bigint | NOT NULL, FK users(id) |
| rating | integer | NOT NULL |
| comment | varchar(500) | NULL |
| tags | varchar(300) | NULL |
| created_at | timestamptz | NOT NULL |

**`payments`**

| Column | Type | Constraints |
|--------|------|-------------|
| id | bigint | PK |
| request_id | bigint | NOT NULL, UNIQUE, FK service_requests(id) |
| amount | numeric(10,2) | NOT NULL |
| method | varchar(20) | NOT NULL, CHECK method |
| status | varchar(20) | NOT NULL, CHECK status |
| paid_at | timestamptz | NULL |
| created_at | timestamptz | NOT NULL |

### 5.3 Indexes and constraints

Live inspection found 18 indexes:

- Primary keys on all 10 tables.
- Unique: `users.email`, `vehicles.plate_number`, `service_categories.name`,
  `provider_profiles.user_id`, `provider_availability.user_id`,
  `provider_services(provider_id, service_category_id)`, `reviews.request_id`,
  `payments.request_id`.
- No explicit non-unique indexes on foreign keys (`customer_id`, `provider_id`, `request_id`,
  `status`, `created_at`). PostgreSQL does not auto-index FK columns. Add indexes before scale.
- Foreign keys exist for all entity relationships shown above.
- Enum values are enforced by Hibernate-generated CHECK constraints on role/status/method/problem.

### 5.4 Current demo row counts (2026-12-12)

| Table | Rows |
|-------|------|
| users | 7 |
| vehicles | 3 |
| service_categories | 5 |
| provider_profiles | 3 |
| provider_availability | 3 |
| provider_services | 7 |
| service_requests | 10 (includes requests created during verification) |
| request_status_history | 31 |
| reviews | 2 |
| payments | 4 |

Demo/test requests `#8` and `#10` were created during API/UI verification and intentionally remain
as realistic history. Temporary CRUD vehicles/categories were removed.

### 5.5 How to start, connect, inspect, preserve

```powershell
# service (run as administrator if starting/stopping is required)
Get-Service postgresql-x64-18
Start-Service postgresql-x64-18

# inspect database/table list (password read from environment or prompted)
& "C:\Program Files\PostgreSQL\18\bin\psql.exe" -U postgres -d kinetic_assist -c "\dt"
```

Preserve data:

```powershell
# backup before schema or seed changes
& "C:\Program Files\PostgreSQL\18\bin\pg_dump.exe" -U postgres -d kinetic_assist -F c -f "D:\backup\kinetic_assist.dump"
```

Never drop/recreate the schema just to reseed. `DataSeeder` refuses to run when `users` is non-empty.
Create the database only through `database\create_database.sql`, which checks existence first.

### 5.6 Database limitations

- No Flyway/Liquibase migrations; schema is Hibernate `update`/`validate` based.
- No unique constraint preventing two default vehicles per customer.
- No phone uniqueness; email is the login identity.
- No soft-delete flag on users/vehicles/requests (categories use `active`).
- No notification table, password-reset table, provider-verification history table, or audit table
  beyond request status history.
- Images live in `service_requests.image_base64` as TEXT, returned in DTOs.
- No payment gateway/transaction reference fields.

---

## 6. Current Functional Status

Legend: **IMPLEMENTED AND VERIFIED** = evidence from automated tests and/or emulator walkthrough;
**IMPLEMENTED BUT NOT FULLY TESTED** = code exists/compiles but was not exercised end-to-end;
**PARTIALLY IMPLEMENTED** = some sub-feature missing; **NOT IMPLEMENTED** = absent;
**KNOWN BUG** = confirmed defect/limitation.

### 6.1 Customer

| Feature | Status | Evidence/notes |
|---------|--------|----------------|
| Splash and session routing | IMPLEMENTED AND VERIFIED | Emulator launch routed to login/session home |
| Login | IMPLEMENTED AND VERIFIED | Emulator + API test |
| Registration | IMPLEMENTED AND VERIFIED (API); UI not exercised | `POST /auth/register` test passed |
| Home dashboard | IMPLEMENTED AND VERIFIED | Emulator |
| Vehicle list/default vehicle | IMPLEMENTED AND VERIFIED | Emulator + API CRUD test |
| Add/edit/delete vehicle | IMPLEMENTED AND VERIFIED (API); form/delete UI not exercised | CRUD script passed |
| Select service | IMPLEMENTED AND VERIFIED | Emulator; Continue state bug fixed |
| Problem description/payment method | IMPLEMENTED AND VERIFIED | Emulator |
| Optional photo attachment | IMPLEMENTED BUT NOT FULLY TESTED | Code exists; not exercised |
| Current location + reverse geocode | IMPLEMENTED AND VERIFIED | Emulator GPS fix + address |
| Submit request | IMPLEMENTED AND VERIFIED | Request created and visible cross-role |
| Finding assistance + polling | IMPLEMENTED AND VERIFIED | Auto-navigation to tracking |
| Live tracking/status timeline | IMPLEMENTED AND VERIFIED | Emulator |
| Cancel request | IMPLEMENTED BUT NOT FULLY TESTED | Endpoint/UI exist; not clicked |
| Request history | IMPLEMENTED AND VERIFIED | Emulator |
| Profile view | IMPLEMENTED AND VERIFIED | Emulator |
| Profile update | IMPLEMENTED BUT NOT FULLY TESTED | Endpoint/UI exist; not exercised |
| Review submission | IMPLEMENTED AND VERIFIED (API); submit UI not clicked | API 5-star review passed; screen opened |
| Online demo payment | IMPLEMENTED BUT NOT FULLY TESTED | Endpoint/UI exist; cash path tested instead |
| Push/in-app notification center | NOT IMPLEMENTED | Status polling only; notification icon hidden |

### 6.2 Provider

| Feature | Status | Evidence/notes |
|---------|--------|----------------|
| Provider login | IMPLEMENTED AND VERIFIED | Emulator + API |
| Dashboard counts/requests/recent | IMPLEMENTED AND VERIFIED | Emulator |
| Availability toggle | IMPLEMENTED (API + UI; offline enforcement tested) | Providers must be online to see available requests and to accept them (KB-01 fixed) |
| Matching available requests | IMPLEMENTED AND VERIFIED | UI + API + automated test |
| Accept request | IMPLEMENTED AND VERIFIED | API + race test; listing UI |
| Reject request | IMPLEMENTED BUT NOT FULLY TESTED | Endpoint/UI exist; no success test |
| Request details | IMPLEMENTED BUT NOT FULLY TESTED | Screen exists/compiles; not opened manually |
| Customer location map | IMPLEMENTED BUT NOT FULLY TESTED | Screen exists; not opened manually |
| Status updates ON_THE_WAY/ARRIVED/COMPLETED | IMPLEMENTED AND VERIFIED (API); UI buttons not clicked | API transitions tested |
| Cash payment confirmation | IMPLEMENTED AND VERIFIED | API tested; earnings updated |
| Manage offered services + custom price | IMPLEMENTED AND VERIFIED | Emulator + CRUD API toggle |
| Provider profile | IMPLEMENTED AND VERIFIED (display); save not UI-tested | Emulator |
| Earnings paid/pending split | IMPLEMENTED AND VERIFIED | Emulator + API |
| Call/message customer | IMPLEMENTED BUT NOT FULLY TESTED | `ACTION_DIAL`/`ACTION_SENDTO`; not exercised in emulator |
| Provider registration/verification workflow | IMPLEMENTED (API + UI built, not emulator-tested) | Self-register (`POST /api/auth/provider/register`) creates inactive/unverified provider; email verification link required; admin "Verify & Activate" (`POST /api/admin/providers/{id}/verify`) |

### 6.3 Admin

| Feature | Status | Evidence/notes |
|---------|--------|----------------|
| Admin login | IMPLEMENTED AND VERIFIED | Emulator + API |
| Dashboard statistics/pipeline/revenue | IMPLEMENTED AND VERIFIED | Emulator |
| Users/providers list/search/filter | IMPLEMENTED AND VERIFIED | Emulator + API |
| Suspend/reactivate account | IMPLEMENTED AND VERIFIED (API); UI dialog not clicked | CRUD script passed |
| Services list | IMPLEMENTED AND VERIFIED | Emulator |
| Service create/update/deactivate | IMPLEMENTED AND VERIFIED (API); dialog UI not exercised | CRUD script passed |
| All requests list/filter | IMPLEMENTED AND VERIFIED | Emulator |
| Request detail | IMPLEMENTED BUT NOT FULLY TESTED | Screen exists; not opened manually |
| Assign provider | IMPLEMENTED AND VERIFIED (API); no UI click | API test passed; eligibility rules tested |
| Force request status | IMPLEMENTED BUT NOT FULLY TESTED | Endpoint exists; no automated success test |
| Payments list | IMPLEMENTED BUT NOT FULLY TESTED | Endpoint/list UI exist; not viewed manually |
| Mark payment PAID/CANCELLED | IMPLEMENTED BUT NOT FULLY TESTED | Endpoint exists; no direct test |
| Admin profile | IMPLEMENTED AND VERIFIED (display); save not UI-tested | Emulator |
| Create users/providers | IMPLEMENTED (API + UI built, not emulator-tested) | Admin "Add New Provider" dialog (`POST /api/admin/providers`); admin verify/activate button for pending providers |
| Provider verification queue/approve | NOT IMPLEMENTED | Design screen not built |
| Reports/analytics | NOT IMPLEMENTED | Dashboard counts only |

### 6.4 Cross-cutting

| Feature | Status |
|---------|--------|
| JWT authentication + roles | IMPLEMENTED AND VERIFIED (403 role tests) |
| Email verification link | IMPLEMENTED (API tested; SMTP send requires `MAIL_*` env config, otherwise link is logged) |
| Customer data ownership | IMPLEMENTED AND VERIFIED by API/ownership logic; no dedicated negative test for every endpoint |
| Provider assignment ownership | IMPLEMENTED AND VERIFIED by API tests |
| Race-safe accept | IMPLEMENTED AND VERIFIED (automated) |
| Status history | IMPLEMENTED AND VERIFIED |
| Provider-service matching | IMPLEMENTED AND VERIFIED (automated + UI) |
| Payments/earnings rule | IMPLEMENTED AND VERIFIED (automated + UI) |
| PostgreSQL persistence | IMPLEMENTED AND VERIFIED |
| OpenStreetMap display | IMPLEMENTED AND VERIFIED (tracking; confirm map initially blank while tiles load) |
| Offline/FCM notifications | NOT IMPLEMENTED (polling only) |
| Real payment gateway | NOT IMPLEMENTED (demo by design) |

---

## 7. Known Bugs and Limitations

| ID | Issue | Affected Component | Severity | Status | Recommended Fix |
|----|-------|--------------------|----------|--------|-----------------|
| KB-01 | Provider online/offline state is not enforced: offline providers still see available requests and can accept them. | `ProviderOperationsService.availableRequests/dashboard/acceptRequest` | High | Fixed 2026-12-23 (online check in matching/accept + test) | Offline providers receive no available requests and get 409 on accept; `offlineProvidersCannotSeeOrAcceptRequests` test added |
| KB-02 | Unauthenticated `GET /api/auth/me` (and PUT) is permitted by `/api/auth/**` and reaches a null principal, producing HTTP 500 instead of 401. | `SecurityConfig`, `AuthController.me`, `AuthService.me` | Medium | Fixed 2026-12-23 | SecurityConfig permits only public auth POSTs/verify/reset; `/api/auth/me` now requires auth (test asserts 401) |
| KB-03 | ViewBinding is enabled but not used; all screens use `findViewById`. | Android UI | Low (requirement deviation) | Known limitation | Convert activities to generated bindings incrementally; keep behavior/tests |
| KB-04 | No token revocation/refresh; logout clears the client only, so a JWT stays valid until expiry. | `TokenManager`, JWT design | Medium (security) | Known limitation | Short expiry + refresh tokens/denylist for production |
| KB-05 | Cleartext HTTP is globally allowed (`usesCleartextTraffic=true`). | Android manifest | Medium (security) | Known limitation | Restrict to debug/network-security-config; use HTTPS in production |
| KB-06 | Emulator cannot reach `10.0.2.2:8080` on this machine due to the Windows firewall; app defaults to `127.0.0.1` + `adb reverse`. | Environment/config | Low | Known environment constraint | Keep adb reverse; or add firewall rule with admin |
| KB-07 | Physical Android device path was never tested. | Android runtime | High (verification gap) | Unverified | Test on a phone with LAN API URL and firewall permission |
| KB-08 | OSM map may show a blank tile grid for several seconds; requires internet. | osmdroid screens | Low (UX) | Observed | Add tile-loading/placeholder indicator; cache tiles |
| KB-09 | Design features not implemented: forgot password, social/sign-in with Google, add user, provider approval/verification queue, reports. | Android/admin | Medium (feature gap) | Not implemented | Prioritize per roadmap; do not add fake UI |
| KB-10 | Header notification icon is hidden; no notification center or FCM. | Android header | Low (feature gap) | Known limitation | Add in-app notification list then FCM |
| KB-11 | No Android instrumentation/UI tests; verification is manual adb/emulator only. | Android testing | Medium | Known gap | Add Espresso tests for login, request flow, role guards |
| KB-12 | `ServiceRequestDto` includes `imageBase64` in every request object, including list responses. | Backend DTO/lists | Medium (bandwidth/performance) | Known limitation | Omit image in list DTOs; add image endpoint/thumbnail |
| KB-13 | No pagination; lists load all records. Admin user search/filter is performed in Java after `findAll()`. | Backend/Android lists | Medium (scale) | Known limitation | Add Spring `Pageable`, list-specific DTOs, DB indexes |
| KB-14 | No non-unique indexes on foreign keys/status/created_at. | PostgreSQL | Medium (scale) | Known limitation | Add indexes for common filters/joins |
| KB-15 | Customer/Provider home and polling screens perform duplicate initial API calls (`onCreate` + `onResume`/`onStart`). | Android activities | Low (performance) | Fixed 2026-12-23 | Removed duplicate onCreate loads; pollers now start with postDelayed after the initial load |
| KB-16 | `ProviderOperationsService.getRequest` allows a provider to read any unassigned PENDING request by ID even if they do not offer its category (accept still validates category). | Backend authorization | Low/Medium (data exposure) | Fixed 2026-12-23 | Detail lookup now requires an active provider service link for unassigned PENDING requests |
| KB-17 | Admin category deletion is a soft deactivation but the UI wording/action can imply deletion; inactive categories remain in the admin list. | `AdminServicesActivity`, `AdminService.deleteCategory` | Low (UX/behavior) | Known/documented | Keep soft delete; label it "Deactivate" consistently |
| KB-18 | No migrations; Hibernate `ddl-auto=update` can drift; no production profile enforcing `validate`. | Backend/DB | Medium (maintainability) | Known limitation | Introduce Flyway/Liquibase and profiles |
| KB-19 | No Git repository; change history is documentation-based only. | Project process | Medium (traceability) | Known | Initialize Git and commit reviewed milestones (only when user asks) |
| KB-20 | Verification left requests #8/#10 and demo rows in PostgreSQL; this is demo/test data, not real user data. | Demo database | Low | Documented | Keep for demo or remove with user approval |
| KB-21 | Service category share/reporting and admin "Add User" from design are absent. | Admin | Low/Medium | Not implemented | Add only if required by product |
| KB-22 | Profile updates, review submission via UI, cancel/reject, availability toggle, payment actions in admin UI, and photo attachment were not manually exercised. | Various screens | Low (verification gap) | Unverified | Add UI tests/manual checklist |
| KB-23 | Android minSdk 24 is declared but only API 37 emulator was tested. | Android compatibility | Medium | Unverified | Test on API 24/29/33 devices/emulators |
| KB-24 | Demo provider profile `total_jobs`/ratings are seeded approximations; completion increments jobs but seeded values are not derived from the actual request history. | Demo data/UI | Low | Known demo limitation | Recompute stats from real data if used beyond demo |
| KB-25 | `app/build.gradle` references `proguard-rules.pro` in the release build type, but the file does not exist. Debug builds are unaffected; release build/signing is unverified. | Android release build | Medium (release) | Known issue (file inspection) | Create `app/proguard-rules.pro` or remove the reference; verify `assembleRelease` |

Categories with no separate defect identified: **API integration bugs** — none identified beyond
KB-02/KB-16 and environment networking; **database corruption** — none identified; **authentication
bypass** — none identified (role tests passed).

---

## 8. Build and Run Instructions

### 8.1 Start PostgreSQL

```powershell
Get-Service postgresql-x64-18
# If stopped (may require an elevated shell):
Start-Service postgresql-x64-18
```

### 8.2 Backend configuration

Create `backend\.env` from `backend\.env.example`. Required variables:
`DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET`, `JWT_EXPIRATION_HOURS`,
`APP_SEED_ENABLED`, `DEMO_PASSWORD`, `SERVER_PORT`, `SERVER_ADDRESS`, `DDL_AUTO`.
Never commit `.env`; never place real values in source or documentation.

Create the database only if missing:

```powershell
& "C:\Program Files\PostgreSQL\18\bin\psql.exe" -U postgres -lqt | findstr /i kinetic_assist
& "C:\Program Files\PostgreSQL\18\bin\psql.exe" -U postgres -f "D:\MAD PROJECT\database\create_database.sql"
```

### 8.3 Start backend

```powershell
Set-Location "D:\MAD PROJECT"
.\scripts\run-backend.ps1
```

Alternative:

```powershell
Set-Location "D:\MAD PROJECT\backend"
.\mvnw.cmd spring-boot:run
```

Wait for `Tomcat started on port 8080` and `Started KineticAssistApplication`.

### 8.4 Backend tests

```powershell
Set-Location "D:\MAD PROJECT\backend"
.\mvnw.cmd test
```

Latest evidence: `target\surefire-reports\...KineticAssistApiTest.txt` = 4/4;
`...DemoDataSeederTest.txt` = 1/1.

### 8.5 API and CRUD scripts

Start the backend first; the scripts load `backend\.env` and use the demo password.

```powershell
Set-Location "D:\MAD PROJECT"
powershell -NoProfile -ExecutionPolicy Bypass -File .\scripts\test-api.ps1
powershell -NoProfile -ExecutionPolicy Bypass -File .\scripts\test-crud.ps1
```

### 8.6 Build the Android APK

```powershell
$env:JAVA_HOME = "D:\Android Studio\jbr"
Set-Location "D:\MAD PROJECT\android-app"
.\gradlew.bat assembleDebug
```

APK: `D:\MAD PROJECT\android-app\app\build\outputs\apk\debug\app-debug.apk`.

### 8.7 Emulator run (current environment)

```powershell
$sdk = "$env:LOCALAPPDATA\Android\Sdk"
$env:ANDROID_AVD_HOME = "D:\AndroidAvd"      # AVD created there because C: lacks 12 GB
& "$sdk\emulator\emulator.exe" -avd kinetic_pixel -no-window -no-audio -no-boot-anim -no-snapshot -gpu swiftshader_indirect
& "$sdk\platform-tools\adb.exe" wait-for-device
& "$sdk\platform-tools\adb.exe" reverse tcp:8080 tcp:8080
& "$sdk\platform-tools\adb.exe" install -r "D:\MAD PROJECT\android-app\app\build\outputs\apk\debug\app-debug.apk"
& "$sdk\platform-tools\adb.exe" shell monkey -p com.kineticassist.app.debug -c android.intent.category.LAUNCHER 1
```

`adb reverse` is mandatory with the default `127.0.0.1` base URL. Only `SplashActivity` is exported,
so use monkey/launcher rather than `am start` for other activities.

### 8.8 Physical device

**USB (current, recommended — no Wi-Fi or firewall dependency).** `apiBaseUrl` is
`http://127.0.0.1:8080/` and the phone's localhost is tunneled to this PC with `adb reverse`.

1. Connect the phone by USB, enable Developer options → USB debugging, accept the RSA prompt.
   `adb devices` must show the serial as `device` (not `offline`).
2. Start the backend and wait for `Tomcat started on port 8080`.
3. Rebuild **only if `apiBaseUrl` changed** (it becomes `BuildConfig.API_BASE_URL`), then either run
   the helper script or the commands by hand:

   ```powershell
   Set-Location "D:\MAD PROJECT"
   .\scripts\run-device-usb.ps1            # tunnel + install + launch
   .\scripts\run-device-usb.ps1 -Build     # rebuild first (after apiBaseUrl changes)
   ```

   ```powershell
   $adb = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
   & $adb reverse tcp:8080 tcp:8080   # re-run after every unplug/reconnect or adb server restart
   & $adb reverse --list              # must show UsbFfs tcp:8080 tcp:8080
   & $adb install -r "D:\MAD PROJECT\android-app\app\build\outputs\apk\debug\app-debug.apk"
   ```

   `scripts\run-device-usb.ps1` also reconnects an `offline` device, warns when `apiBaseUrl` is not
   localhost, and clears stale reverse rules before adding the tunnel.
4. `adb reverse` is per-connection; it is lost on unplug, USB debugging toggle, or `adb kill-server`.
5. Grant location permission and test GPS/map; behavior differs from the emulator's synthetic GPS.

**Wi-Fi alternative.** Set `apiBaseUrl=http://<PC-LAN-IP>:8080/`, put phone and PC on the same
network, keep `SERVER_ADDRESS=0.0.0.0`, allow inbound TCP 8080 in Windows Firewall, rebuild, install.
This path proved unreliable on the current machine (LAN/mDNS and firewall interference).

### 8.9 API URL configuration

`android-app\gradle.properties` → `apiBaseUrl` → generated as `BuildConfig.API_BASE_URL` in
`app/build.gradle`. Rebuild after changing. Debug application ID has `.debug` suffix.
Current value: `http://127.0.0.1:8080/` (USB via `adb reverse`).

### 8.10 Troubleshooting

| Symptom | Cause/fix |
|---------|-----------|
| Emulator login times out at `10.0.2.2` | Firewall; use `127.0.0.1` + `adb reverse` |
| `fe_sendauth: no password supplied` | Missing `DB_PASSWORD` in `backend\.env` |
| Backend connects but no data | Seeding disabled or `users` table non-empty |
| Emulator won't create userdata | Move AVD to D: / lower `disk.dataPartition.size` |
| `JWT_SECRET must be at least 32 characters` | Use a longer random secret |
| Blank map | Wait for OSM tiles / check internet |
| Emulator GPS at Ukiah, CA | Emulator default location; set a location in emulator settings for realistic tests |

### 8.11 Free deployment (Render + Neon)

- **Database:** Neon free PostgreSQL (0.5 GB, no expiry). Use `DB_URL` in JDBC form:
  `jdbc:postgresql://<host>/<dbname>?sslmode=require`, with `DB_USERNAME`/`DB_PASSWORD`.
  No SQL script is needed; Hibernate creates tables (`ddl-auto=update`) and `DataSeeder` seeds
  demo rows when `APP_SEED_ENABLED=true`, `DEMO_PASSWORD` is set and `users` is empty.
- **Backend:** Render free Docker web service from `render.yaml` and `backend/Dockerfile`
  (512 MB RAM, sleeps after 15 min idle; first request takes ~30-50 s). The service reads `$PORT`
  (`server.port: ${PORT:${SERVER_PORT:8080}}`) and exposes public `GET /api/health` for Render's
  health check. `JWT_SECRET` is generated by the Blueprint.
- **Android:** set `android-app/gradle.properties` `apiBaseUrl=https://<service>.onrender.com/` and
  rebuild. OkHttp timeouts were raised to connect 30 s / read 90 s / write 60 s to cover cold starts.
- **Full steps, verification and troubleshooting:** `documentation/DEPLOY_FREE.md`.
- **Status:** deployment files prepared and backend tests pass; GitHub push, Neon project and
  Render service still require the user's accounts.

### 8.12 Local one-command setup (Docker Compose)

- `docker-compose.yml` (repo root) runs `postgres:17-alpine` (volume `kinetic_pgdata`, health check)
  and the backend image built from `backend/Dockerfile`; API exposed on `localhost:8080`.
- Defaults: DB user `kinetic`, password `kinetic_demo_password`, `DEMO_PASSWORD=demo1234`,
  `APP_SEED_ENABLED=true`. Root `.env.example` documents optional overrides (root `.env` is
  gitignored). These are local demo values only.
- `README.md` was rewritten as the user-facing entry point: one-command Docker start, manual setup,
  Android build + per-device `apiBaseUrl` options (including `-PapiBaseUrl=...` command-line override),
  free cloud deployment, demo accounts, configuration, API overview, tests and troubleshooting.
- Docker is **not installed** on the current development machine, so the compose file is
  unverified locally; the manual PostgreSQL + Spring Boot path remains the verified workflow.

---

## 9. Testing and Verification History

### 9.1 Automated evidence

| Test | Command | Result | Evidence |
|------|---------|--------|----------|
| Backend integration tests | `backend\mvnw.cmd test` | 5/5 passed | `backend\target\surefire-reports\com.kineticassist.backend.KineticAssistApiTest.txt` (4) + `DemoDataSeederTest.txt` (1) |
| API smoke test | `scripts\test-api.ps1` | 27 assertions passed | `documentation\VERIFICATION.md`; script output observed |
| CRUD verification | `scripts\test-crud.ps1` | 9 assertions passed | `documentation\VERIFICATION.md`; script output observed |
| Android build | `gradlew.bat assembleDebug` | BUILD SUCCESSFUL | APK exists, size ~9.2 MB |
| APK install/launch | `adb install -r` + monkey | Success, no app `FATAL EXCEPTION` | `documentation\VERIFICATION.md` |

Backend test classes:
- `KineticAssistApiTest`: register/login/role protection, full customer→provider workflow,
  second-provider 409, provider-service filtering + admin assignment rejection.
- `DemoDataSeederTest`: 7 users, 5 categories, 7 provider links, 5 seeded requests,
  1 PAID + 1 PENDING payment, earnings rule, BCrypt demo password.

### 9.2 Emulator walkthrough performed

Customer: Splash → login → home → Select Service → incident details → GPS/confirm location → submit
→ Finding Assistance → provider accepted via API → Track Request → ON_THE_WAY → ARRIVED/COMPLETED →
cash PAID → review screen. History, vehicles, profile checked.

Provider: login → dashboard → requests/earnings/profile → manage services. Admin: login → dashboard →
users → services → requests → profile.

### 9.3 Screenshots

`documentation\verification\`:
`customer-home.png`, `customer-tracking.png`, `provider-dashboard.png`,
`provider-manage-services.png`, `admin-dashboard.png`, `admin-users.png`.

### 9.4 Known verification gaps

- Physical device and release build/signing.
- Screens not manually opened: registration, vehicle form, provider request details, customer
  location, admin request details.
- UI actions not clicked: photo attach, profile save, cancel, reject, availability toggle, admin
  suspend dialog, service dialog, assign dialog, payment dialogs, review submit, call/message.
- Token expiry and invalid-token behavior.
- minSdk 24/older Android versions.
- Real payment gateway (intentionally absent).

No test should be marked passed without evidence; the table above is the evidence baseline.

---

## 10. MANDATORY INSTRUCTIONS FOR ALL FUTURE AI CODING AGENTS

1. Read `AI_PROJECT_CONTEXT.md` completely before making any changes.
2. Inspect the actual source code before proposing or implementing changes.
3. Treat this file as the central project context, but **trust actual source code when it differs**
   from outdated documentation; then correct this file.
4. Never assume a feature is missing without checking whether it already exists.
5. Do not rewrite working code unnecessarily.
6. Preserve the existing Java/XML Android architecture.
7. Do not introduce Kotlin, Jetpack Compose, Flutter, React Native, or WebView as the app frontend.
8. Preserve the existing Spring Boot architecture and PostgreSQL database.
9. Follow existing naming conventions and coding patterns.
10. Maintain compatibility between Android API calls and backend endpoints.
11. Do not break existing customer, provider, or admin workflows.
12. Follow existing authentication, authorization, and data-ownership rules.
13. Never hardcode credentials, tokens, passwords, or secrets.
14. Never expose real user data or secrets in documentation, logs, or commits.
15. Do not modify or delete `screens\*`, `code.html`, `screen.png`, or `kinetic_assist\DESIGN.md`.
16. Do not automatically commit or push Git changes.
17. Do not add AI co-author attribution to Git commits.
18. Run relevant tests after every implementation.
19. Check for regressions before declaring a task complete.
20. Update `AI_PROJECT_CONTEXT.md` after every feature, bug fix, architectural change, or
    configuration change.
21. For every project you work on, create/maintain an `AI_PROJECT_CONTEXT.md` at the project root and
    append to its change history; do not replace history with summaries.
22. Before adding a feature, search for an existing implementation; extend instead of duplicating.
23. Do not put the whole application in one Activity or one controller.
24. Do not add TODO/FIXME placeholders for core functionality; finish or report the blocker.
25. Keep backend DTOs/entities separated; never return entities or password hashes from controllers.
26. Keep the status transition rules centralized in `RequestStatusService`; do not bypass them.
27. Keep provider-service matching and payment/earnings rules server-side.
28. Preserve demo behavior labels (payments are demo; maps use OSM; polling is not push).
29. If you change the database schema, add a migration strategy and update this file; do not drop
    user data.
30. After changes: build backend, run tests, build Android, exercise affected screens, and record
    evidence in `PROGRESS.md` and this document.

---

## 11. Change History

> There is **no Git repository**, so this history is reconstructed from `PROGRESS.md`,
> `documentation\VERIFICATION.md`, `AI_PROJECT_CONTEXT.md`, build artifacts, and the implementation
> session. Future agents must append entries instead of deleting prior rows.

| Date | Change | Files/Modules Affected | Tests | Result |
|------|--------|------------------------|-------|--------|
| 2026-12-23 | Full review pass: enforced provider online state for matching/acceptance (KB-01), required authentication for `/api/auth/me` (KB-02), restricted provider request detail to offered categories (KB-16), added admin provider-services dialog, removed duplicate initial loads/polling, and added activity transitions, content fade/slide-in, splash logo animation, loading overlay fade, staggered RecyclerView animations, and password visibility toggles | Backend `ProviderOperationsService`, `SecurityConfig`, `KineticAssistApiTest`; Android `BaseActivity`, `SplashActivity`, `ProviderDashboardActivity`, `CustomerHomeActivity`, `IncomingRequestsActivity`, `FindingAssistanceActivity`, `TrackRequestActivity`, `AdminUsersActivity`, `AdminUserAdapter`, `AdminApi`/`AdminRepository`, anim resources, theme, list layouts, profile layouts | `backend\mvnw.cmd test` 9/9 passed; `gradlew.bat assembleDebug` BUILD SUCCESSFUL | Passed |
| 2026-12-23 | Fixed customer/provider sync bugs: customer home and Select Service refresh services on resume; vehicle "Change" now opens Vehicles in select mode and returns the tapped vehicle; provider Incoming Requests filter chips are generated from the provider's Manage Services list and filter by category id | Android `SelectServiceActivity`, `VehiclesActivity`, `VehicleAdapter`, `CustomerHomeActivity`, `IncomingRequestsActivity`, `activity_incoming_requests.xml` | `gradlew.bat assembleDebug` BUILD SUCCESSFUL | Passed |
| 2026-12-23 | Added forgot-password for all roles: `POST /api/auth/forgot-password` emails a 1-hour reset link; `GET/POST /api/auth/reset-password` renders a browser form and updates the BCrypt password; Android "Forgot password?" link/dialog on customer, provider, and admin login screens | `User`, `UserRepository`, `AuthService`, `AuthController`, `EmailService`, `ForgotPasswordRequest`, Android `BaseActivity`, login activities/layouts, `AuthApi`/`AuthRepository` | `backend\mvnw.cmd test` 8/8 passed; `gradlew.bat assembleDebug` BUILD SUCCESSFUL | Passed |
| 2026-12-23 | Added resend-verification endpoint (`POST /api/auth/resend-verification`), login-screen "Resend" links, and startup mail-config warning; documented Gmail SMTP env variables in `backend/.env.example` | `AuthController`, `AuthService`, `EmailService`, `ResendVerificationRequest`, Android login screens/layouts, `AuthApi`/`AuthRepository` | `backend\mvnw.cmd test` 7/7 passed; `gradlew.bat assembleDebug` BUILD SUCCESSFUL | Passed |
| 2026-12-23 | Admin can create providers and verify/activate self-registered providers; providers self-register (inactive + unverified); new admin-added service categories now sync to existing providers (inactive until chosen); profile screens can edit email and password; email verification link flow (Gmail SMTP config + dev log fallback, `/api/auth/verify-email`, login blocked until verified) | `AdminController`, `AdminService`, `AuthController`, `AuthService`, `EmailService`, `User`, `UserDto`, `AdminUserDto`, `ProviderOperationsService`, `JwtAuthFilter`, `CustomUserDetailsService`, `application.yml`, `pom.xml`, Android `AdminUsersActivity`, `AdminUserAdapter`, `ProviderRegisterActivity`, `RegisterActivity`, profile activities/layouts, `AuthApi`/`AdminApi`/repositories/models | `backend\mvnw.cmd test` 7/7 passed; `gradlew.bat assembleDebug` BUILD SUCCESSFUL | Passed |
| 2026-12-22 | Added no-card deployment path: root `Dockerfile` + `.dockerignore` for Back4App Containers, Back4App/Cloudflare-tunnel sections in `documentation/DEPLOY_FREE.md`; removed abandoned Hugging Face Space files (HF now requires PRO for Docker Spaces) | `Dockerfile`, `.dockerignore`, `documentation/DEPLOY_FREE.md`, `README.md`, `AI_PROJECT_CONTEXT.md` | Syntax/config check only | Prepared |
| 2026-12-22 | Added turnkey local setup for public repo use: `docker-compose.yml` (PostgreSQL 17 + backend), root `.env.example`, `.gitignore` for root `.env`, rewritten user-facing `README.md`, `SETUP.md` notes | `docker-compose.yml`, `.env.example`, `.gitignore`, `README.md`, `documentation/SETUP.md` | Documentation/config only; Docker not installed locally | Prepared |
| 2026-12-22 | Added free deployment setup (Render + Neon): multi-stage Dockerfile, `.dockerignore`, `render.yaml` Blueprint, public `GET /api/health`, `$PORT` binding, Android OkHttp timeouts raised for free-tier cold starts; full guide in `documentation/DEPLOY_FREE.md` | `backend/Dockerfile`, `backend/.dockerignore`, `render.yaml`, `HealthController.java`, `SecurityConfig.java`, `application.yml`, `ApiClient.java`, `documentation/DEPLOY_FREE.md` | `backend\mvnw.cmd test` 5/5 passed | Prepared |
| 2026-12-12 | Physical-device run switched from Wi-Fi LAN IP to USB: `apiBaseUrl` → `http://127.0.0.1:8080/`, `adb reverse tcp:8080 tcp:8080`; APK rebuilt and installed on OnePlus CPH2285; USB tunnel verified end-to-end | `android-app/gradle.properties`, `AI_PROJECT_CONTEXT.md` | `assembleDebug` BUILD SUCCESSFUL; install Success; app launched to LoginActivity, no crash; reverse tunnel reachability test passed | Passed |
| 2026-12-12 | Created persistent AI handover document; inspected actual structure, schema, endpoints, tests; no source changes | `AI_PROJECT_CONTEXT.md` | Documentation inspection only | Complete |
| 2026-12-12 | Emulator verification completed; fixed SelectService Continue state; verified provider/admin screens | Android customer/provider/admin screens; `SelectServiceActivity` | Manual adb walkthrough; backend tests; API smoke/CRUD scripts | Passed |
| 2026-12-12 | Backend bound to `0.0.0.0`; emulator URL switched to `127.0.0.1` + `adb reverse` due firewall/IPv6 | `application.yml`, `gradle.properties`, docs | Live login + API flow | Passed |
| 2026-12-12 | Fixed `/api/auth/me` authentication filter handling; renamed `vehicles.year` to `model_year` for H2 | `JwtAuthFilter`, `Vehicle`, DTO mapper, tests | 5/5 backend tests | Passed |
| 2026-12-12 | Completed PostgreSQL setup, schema creation, demo seed, live API/CRUD verification, screenshots | `database`, `backend`, `scripts`, `documentation` | 27 API assertions + 9 CRUD assertions | Passed |
| 2026-12-11/12 | Implemented backend foundation: entities, repositories, security/JWT, services, controllers, seeder, tests | `backend/**` | 5/5 tests | Passed |
| 2026-12-11/12 | Implemented Android app: 29 activities, 42 layouts, adapters, Retrofit/auth, theme, maps, polling | `android-app/**` | `assembleDebug` | Passed |
| 2026-12-11 | Phase 0 inspected 30 design folders / 26 unique designs; created project structure/docs | `README.md`, `PROGRESS.md`, `documentation`, `screens` references | Inventory review | Complete |

No earlier Git-supported history exists.

---

## 12. Current Development Roadmap

### 12.1 Confirmed outstanding work (required/recommended)

0. **Deploy free backend + DB** — follow `documentation/DEPLOY_FREE.md` (GitHub push → Neon → Render → Android URL).
1. ~~Fix KB-01 — enforce provider online status in matching/acceptance.~~ (fixed 2026-12-23)
2. ~~Fix KB-02 — protect `/api/auth/me`; return 401 for unauthenticated requests.~~ (fixed 2026-12-23)
3. **Physical-device verification** — API URL, firewall, GPS, OSM, call/SMS intents.
4. **Release build/signing** — release APK/AAB, HTTPS, remove global cleartext allowance.
5. **Android UI tests** — Espresso flows for login, request creation, status, role guards.
6. **Manual UI pass** for the 5 unopened screens and the unclicked actions listed in 9.4.
7. **Strict ViewBinding conversion** if the original requirement is enforced.
8. **Add missing admin/product features** only if required: create user/provider, provider
   verification queue, reports.
9. **Update `documentation\SCREEN_INVENTORY.md` paths** to reference `screens\`.
10. **Initialize Git** (only when asked) and record commits going forward.

### 12.2 Known technical debt

- Base64 images in list DTOs; no pagination.
- No DB migrations or secondary indexes.
- In-memory/Java-side filtering for admin users/history.
- Duplicate initial API loads and polling-only updates.
- No token refresh/revocation.
- Demo payment semantics only.
- No FCM/notifications.
- Missing `proguard-rules.pro` (KB-25); release build not verified.

### 12.3 Optional future improvements

- Docker Compose for PostgreSQL; Flyway migrations.
- Object storage/upload endpoint for request photos.
- Refresh tokens, rate limiting, account lockout, password reset.
- Google Maps/OSM tile caching and map UX.
- Provider ratings aggregated in SQL; provider verification history.
- Pagination, indexes, list-specific DTOs.
- In-app notification center then FCM.
- Full accessibility/dark-theme/responsive tablet pass.

### 12.4 Submission preparation (student project)

- Export final APK and keep the source zip.
- Capture screenshots of all 26 design screens vs implementation.
- Document demo accounts (password from `.env` only), API endpoints, ER diagram.
- Prepare a demo script for customer → provider → admin.
- Do not include `.env`, database dumps with real data, or secrets in the submission.
- Run backend tests, API/CRUD scripts, and an emulator walkthrough on the submission machine.

---

## 13. Documentation Maintenance Rules

Whenever a future task is completed:

1. Update the current implementation status (Section 6).
2. Update affected screen/API tables (Sections 3 and 4).
3. Add newly discovered bugs or remove bugs actually fixed (Section 7).
4. Update test results and evidence (Section 9).
5. Update setup/build instructions if configuration changed (Section 8).
6. Append an entry to the change history (Section 11).
7. Update the roadmap (Section 12).
8. Record new limitations or architectural decisions.
9. Preserve all prior history and detail; never replace this document with a short summary.
10. Re-inspect actual files when updating, and reconcile any drift between docs and code.

---

## 14. Unverified / Could Not Be Verified

- **Git history:** no Git repository exists; change history is reconstructed, not commit-based.
- **Physical device:** not tested; emulator-only verification.
- **Release build/signing:** not built or tested.
- **Older Android APIs:** minSdk 24 declared but only API 37 emulator used.
- **Screens not manually opened:** Registration, Vehicle Form, Provider Request Details,
  Customer Location, Admin Request Details.
- **Actions not exercised via UI:** photo attachment, profile save, request cancel, provider reject,
  availability toggle, admin suspend dialog, admin service dialog, admin assign dialog, admin
  payment dialog, review submit, call/message intents.
- **JWT expiry/invalid token behavior:** not tested.
- **Performance at scale:** no load/volume testing; no pagination/indexes.
- **Payments:** demo records only; no gateway integration.
- **Push notifications:** not implemented; only polling.
- **Original design fidelity:** implemented screens approximate the designs; vehicle/profile photos,
  some design chrome, and non-mobile admin designs are intentionally not reproduced.
- **Database row counts** are a snapshot from 2026-12-12 and will change as demo/test requests are
  added.

---

## 15. Quick Reference for the Next Agent

```
Project root:        D:\MAD PROJECT
Android app:         D:\MAD PROJECT\android-app
Backend:             D:\MAD PROJECT\backend
DB script:           D:\MAD PROJECT\database\create_database.sql
Docs:                D:\MAD PROJECT\documentation
Design references:   D:\MAD PROJECT\screens  (READ-ONLY)
Design system:       D:\MAD PROJECT\kinetic_assist\DESIGN.md (READ-ONLY)
Run backend:         .\scripts\run-backend.ps1
Run on phone (USB):  .\scripts\run-device-usb.ps1   (-Build to rebuild)
Backend tests:       cd backend; .\mvnw.cmd test
API smoke test:      .\scripts\test-api.ps1
CRUD test:           .\scripts\test-crud.ps1
Build Android:       $env:JAVA_HOME="D:\Android Studio\jbr"; cd android-app; .\gradlew.bat assembleDebug
Emulator API tunnel: adb reverse tcp:8080 tcp:8080
APK:                 android-app\app\build\outputs\apk\debug\app-debug.apk
```

If you are about to change behavior: read the relevant controller/service/activity, check Section 7
for known constraints, make the smallest change, run the affected tests/build, and update this file.
