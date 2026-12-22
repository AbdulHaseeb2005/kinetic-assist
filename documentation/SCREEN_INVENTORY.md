# Screen inventory

Inspected on 2026-12-11 from `D:\MAD PROJECT`. Every numbered folder contains `code.html`
(mobile Tailwind mockup) and `screen.png` (visual reference). None of these files were modified.

**30 folders / 26 unique mobile designs / 4 duplicate or desktop-only groups.**

| # | Folder | Screen | Variant decision | Android implementation |
|---|--------|--------|------------------|------------------------|
| 1 | `1._splash_screen` | Splash / onboarding | primary | `SplashActivity` |
| 2 | `2._login_screen` | Customer login | primary | `LoginActivity` |
| 3 | `3._registration_screen` | Customer registration | primary | `RegisterActivity` |
| 4 | `4._customer_home` | Customer home | primary | `CustomerHomeActivity` |
| 5 | `5._my_vehicles_1` | My vehicles (list) | primary | `VehiclesActivity` |
| 5 | `5._my_vehicles_2` | My vehicles (alternate state) | duplicate → empty/alternate reference | reused by `VehiclesActivity` |
| 6 | `6._add_vehicle` | Add / edit vehicle | primary | `VehicleFormActivity` |
| 7 | `7._select_service` | Select service | primary | `SelectServiceActivity` |
| 8 | `8._request_details` | Incident briefing | primary | `RequestDetailsActivity` |
| 9 | `9._confirm_location` | Confirm location | primary | `ConfirmLocationActivity` |
| 10 | `10._finding_assistance` | Searching for provider | primary | `FindingAssistanceActivity` |
| 11 | `11._track_your_request` | Live tracking | primary | `TrackRequestActivity` |
| 12 | `12._request_history` | Request history | primary | `RequestHistoryActivity` |
| 13 | `13._my_profile` | Customer profile | primary | `CustomerProfileActivity` |
| 14 | `14._rate_your_experience` | Rate & review | primary | `RateReviewActivity` |
| 15 | `15._provider_login` | Provider login | primary | `ProviderLoginActivity` |
| 16 | `16._provider_dashboard` | Provider dashboard | primary | `ProviderDashboardActivity` |
| 17 | `17._incoming_requests` | Incoming requests | primary | `IncomingRequestsActivity` |
| 18 | `18._request_details` | Provider request details | primary | `ProviderRequestDetailsActivity` |
| 19 | `19._customer_location` | Customer location map | primary | `CustomerLocationActivity` |
| 20 | `20._manage_service` | Provider manage services | primary | `ManageServicesActivity` |
| 21 | `21._provider_profile` | Provider profile | primary | `ProviderProfileActivity` |
| 22 | `22._admin_login` | Admin login (desktop-styled card) | **ignored** — not mobile | — |
| 22 | `22._admin_login_mobile` | Admin login | primary (mobile) | `AdminLoginActivity` |
| 23 | `23._admin_dashboard` | Admin dashboard (wide/desktop) | **ignored** — not mobile | — |
| 23 | `23._admin_dashboard_mobile` | Admin dashboard | primary (mobile) | `AdminDashboardActivity` |
| 24 | `24._user_provider_management` | User management (desktop table) | **ignored** — not mobile | — |
| 24 | `24._user_provider_management_mobile` | Users & providers | primary (mobile) | `AdminUsersActivity` |
| 25 | `25._service_management_mobile` | Service catalog management | primary (mobile only) | `AdminServicesActivity` |
| 26 | `26._service_request_management_mobile` | Request management | primary (mobile only) | `AdminRequestsActivity`, `AdminRequestDetailsActivity` |
| — | `kinetic_assist/DESIGN.md` | Design system | reference | `res/values/colors.xml`, `themes.xml`, `dimens.xml`, `styles.xml` |
| — | — | Provider earnings (shown as a tab, no screen design) | built to match the design system | `ProviderEarningsActivity` |
| — | — | Admin profile (tab exists in admin nav, no dedicated design) | built to match profile pattern | `AdminProfileActivity` |

## Design tokens applied

- Primary/CTA `#FFB400`, on-primary `#17181A`
- Secondary `#2F6FED`, teal `#14A3A3`, success `#1FA463`, error `#E5484D`
- Canvas `#FFFFFF`, secondary surface `#F5F7FA`, borders `#E5E7EB`, muted text `#6B7280`
- Cards 16dp radius, inputs 12dp, CTA height 52dp, secondary buttons 48dp, touch targets ≥ 48dp
- Inter typography scale: display 40/32, headline 26/20/18, body 16/14/12, labels 15/12/11
