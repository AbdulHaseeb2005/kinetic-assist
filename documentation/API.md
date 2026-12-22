# Kinetic Assist — API

Base URL: `http://localhost:8080/api`
Authentication: `Authorization: Bearer <JWT>` on every endpoint except register/login.
All bodies are JSON. Errors use `{ "timestamp", "status", "error", "message", "path" }`.

## Roles

`CUSTOMER`, `PROVIDER`, `ADMIN`. URL rules enforce separation:
customers cannot call `/api/provider/**` or `/api/admin/**`, providers cannot call `/api/admin/**`, etc.

## Authentication

| Method | Path | Body | Result |
|--------|------|------|--------|
| POST | `/auth/register` | fullName, email, phone, password | 201 + token (CUSTOMER) |
| POST | `/auth/login` | email, password | 200 + token (any role) |
| POST | `/auth/provider/login` | email, password | 200 + token (PROVIDER only) |
| POST | `/auth/admin/login` | email, password | 200 + token (ADMIN only) |
| GET | `/auth/me` | – | current user |
| PUT | `/auth/me` | fullName, phone | updated user |

Login response: `{ "token": "...", "role": "CUSTOMER", "user": { ... } }`

## Customer

| Method | Path | Purpose |
|--------|------|---------|
| GET/PUT | `/customer/profile` | read / update own profile |
| GET | `/customer/vehicles` | own vehicles |
| POST | `/customer/vehicles` | add vehicle |
| PUT | `/customer/vehicles/{id}` | update vehicle |
| DELETE | `/customer/vehicles/{id}` | delete vehicle |
| GET | `/services` | active service categories (any authenticated role) |
| POST | `/customer/requests` | create request |
| GET | `/customer/requests?status=` | own requests (optional status filter) |
| GET | `/customer/requests/{id}` | detail + status history + review + payment |
| POST | `/customer/requests/{id}/cancel` | cancel while PENDING/ACCEPTED |
| POST | `/customer/requests/{id}/review` | rating 1–5 once, after COMPLETED |
| POST | `/customer/requests/{id}/payment/pay` | demo online payment (ONLINE_DEMO only) |
| GET | `/customer/dashboard` | stats + active request + recent requests |

Create request body:
```json
{
  "vehicleId": 1,
  "serviceCategoryId": 1,
  "problemType": "ENGINE_PROBLEM",
  "paymentMethod": "CASH",
  "description": "Engine will not start after a short drive.",
  "landmark": "Near F-10 Markaz",
  "address": "F-10 Markaz, Islamabad",
  "latitude": 33.6938,
  "longitude": 73.0651,
  "imageBase64": "<optional>"
}
```

## Provider

| Method | Path | Purpose |
|--------|------|---------|
| GET/PUT | `/provider/profile` | profile + offered services |
| PUT | `/provider/availability` | online flag + optional lat/lng |
| GET | `/provider/dashboard` | counts, earnings, available + recent |
| GET | `/provider/services` | offered services (provider_services) |
| PUT | `/provider/services/{categoryId}` | active toggle + custom price |
| GET | `/provider/requests/available` | pending requests matching offered services |
| GET | `/provider/requests/assigned?status=` | assigned requests |
| GET | `/provider/requests/{id}` | assigned or unassigned PENDING detail |
| POST | `/provider/requests/{id}/accept` | accept (race-safe) |
| POST | `/provider/requests/{id}/reject` | decline a pending request |
| PUT | `/provider/requests/{id}/status` | `ON_THE_WAY`, `ARRIVED`, `COMPLETED` |
| POST | `/provider/requests/{id}/payment/confirm` | mark a CASH payment PAID |
| GET | `/provider/earnings` | paid vs pending payments |

## Admin

| Method | Path | Purpose |
|--------|------|---------|
| GET | `/admin/dashboard` | platform statistics + recent requests |
| GET | `/admin/users?role=&active=&q=` | customer/provider directory |
| PUT | `/admin/users/{id}/status` | activate / suspend |
| GET | `/admin/providers?online=` | providers list |
| GET | `/admin/provider-profiles` | profiles incl. offered services (assign dialog) |
| GET | `/admin/services` | all categories |
| POST/PUT/DELETE | `/admin/services[/{id}]` | create / edit / deactivate |
| GET | `/admin/requests?status=` | all requests |
| GET | `/admin/requests/{id}` | request detail |
| POST | `/admin/requests/{id}/assign` | assign a provider who offers the category |
| PUT | `/admin/requests/{id}/status` | authorised status changes |
| GET | `/admin/payments` | payment list |
| PUT | `/admin/payments/{id}/status` | mark PAID / CANCELLED |
| GET/PUT | `/admin/profile` | admin account |

## Business rules

### Request status machine
```
PENDING   -> ACCEPTED | CANCELLED | REJECTED
ACCEPTED  -> ON_THE_WAY | CANCELLED
ON_THE_WAY-> ARRIVED | COMPLETED
ARRIVED   -> COMPLETED
COMPLETED -> (terminal)
CANCELLED / REJECTED -> (terminal)
```
Every transition is written to `request_status_history`. Invalid transitions return **409**.
Accepting uses a pessimistic row lock, so two providers cannot accept the same request.

### Payments and earnings
1. Completing a request creates a `Payment` with status **PENDING**; it is never auto-paid.
2. CASH → paid only when the assigned provider confirms cash receipt (or an admin marks paid).
3. ONLINE_DEMO → paid only through the clearly labelled demo action (customer or admin).
4. A payment can only become PAID after the request is COMPLETED.
5. Provider earnings include **only** COMPLETED requests with PAID payments; pending amounts are
   returned separately and are not counted.

### Provider services
A provider can only see, accept or be assigned requests for categories linked in
`provider_services` with `active = true`. Admin assignment validates the same rule.
