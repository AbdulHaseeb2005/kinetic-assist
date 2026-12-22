# Kinetic Assist — Database schema

PostgreSQL 18. Tables are owned by JPA (`spring.jpa.hibernate.ddl-auto=update` in `dev`).
`database/create_database.sql` only creates the database; it contains no table DDL.

## Tables

### `users`
| Column | Type | Notes |
|--------|------|-------|
| id | bigint PK | |
| full_name | varchar(120) | |
| email | varchar(160) UNIQUE | login identity |
| phone | varchar(40) | |
| password_hash | varchar(100) | BCrypt only |
| role | varchar(20) | CUSTOMER / PROVIDER / ADMIN |
| active | boolean | suspension flag |
| created_at | timestamptz | |

### `vehicles`
| Column | Type | Notes |
|--------|------|-------|
| id | bigint PK | |
| customer_id | FK users | owner |
| make, model | varchar(60) | |
| model_year | integer | renamed from `year` to avoid reserved SQL keyword |
| plate_number | varchar(30) UNIQUE | |
| color | varchar(40) | |
| is_default | boolean | one preferred vehicle |
| created_at | timestamptz | |

### `service_categories`
| Column | Type | Notes |
|--------|------|-------|
| id | bigint PK | |
| name | varchar(80) UNIQUE | |
| description | varchar(500) | |
| base_price | numeric(10,2) | |
| eta_minutes | integer | |
| icon_key | varchar(40) | mobile icon mapping |
| active | boolean | inactive categories cannot be requested |
| created_at | timestamptz | |

### `provider_profiles`
| Column | Type | Notes |
|--------|------|-------|
| id | bigint PK | |
| user_id | FK users UNIQUE | provider |
| skills | varchar(300) | display |
| bio | varchar(500) | display |
| rating | double | average review rating |
| total_jobs | integer | incremented on completion + seeded history |
| verified | boolean | |
| created_at | timestamptz | |

### `provider_availability`
| Column | Type | Notes |
|--------|------|-------|
| id | bigint PK | |
| user_id | FK users UNIQUE | provider |
| is_online | boolean | |
| latitude, longitude | double | last real device location |
| updated_at | timestamptz | |

### `provider_services` (provider ↔ service link)
| Column | Type | Notes |
|--------|------|-------|
| id | bigint PK | |
| provider_id | FK users | |
| service_category_id | FK service_categories | |
| active | boolean | provider can deactivate a service |
| custom_price | numeric(10,2), nullable | overrides category base price |

Unique `(provider_id, service_category_id)`. Drives Manage Services, available-request
filtering and admin assignment validation.

### `service_requests`
| Column | Type | Notes |
|--------|------|-------|
| id | bigint PK | |
| customer_id | FK users | |
| vehicle_id | FK vehicles | |
| service_category_id | FK service_categories | |
| provider_id | FK users, nullable | assigned provider |
| status | varchar(20) | PENDING / ACCEPTED / ON_THE_WAY / ARRIVED / COMPLETED / CANCELLED / REJECTED |
| problem_type | varchar(30) | ENGINE_PROBLEM, FLAT_TIRE, BATTERY_DEAD, OVERHEATING, ACCIDENT, OTHER |
| payment_method | varchar(20) | CASH / ONLINE_DEMO |
| description | varchar(1000) | |
| landmark, address | varchar | |
| latitude, longitude | double | only when shared |
| image_base64 | text | optional compressed photo |
| estimated_price, final_price | numeric(10,2) | |
| created_at, accepted_at, completed_at, cancelled_at | timestamptz | |
| version | bigint | optimistic lock; accept also uses a pessimistic lock |

### `request_status_history`
| Column | Type | Notes |
|--------|------|-------|
| id | bigint PK | |
| request_id | FK service_requests | |
| status | varchar(20) | |
| changed_by_user_id | FK users, nullable | null = system |
| note | varchar(300) | |
| created_at | timestamptz | |

### `reviews`
| Column | Type | Notes |
|--------|------|-------|
| id | bigint PK | |
| request_id | FK service_requests UNIQUE | one review per request |
| customer_id, provider_id | FK users | |
| rating | integer 1–5 | |
| comment | varchar(500) | |
| tags | varchar(300) | comma-separated chips |
| created_at | timestamptz | |

### `payments`
| Column | Type | Notes |
|--------|------|-------|
| id | bigint PK | |
| request_id | FK service_requests UNIQUE | |
| amount | numeric(10,2) | |
| method | varchar(20) | CASH / ONLINE_DEMO |
| status | varchar(20) | PENDING / PAID / CANCELLED |
| paid_at | timestamptz, nullable | |
| created_at | timestamptz | |

## Relationships

```
users(customer) 1──N vehicles
users(customer) 1──N service_requests
users(provider) 1──1 provider_profiles
users(provider) 1──1 provider_availability
users(provider) 1──N provider_services N──1 service_categories
service_requests N──1 users(customer)
service_requests N──1 vehicles
service_requests N──1 service_categories
service_requests N──1 users(provider)
service_requests 1──N request_status_history
service_requests 1──1 reviews
service_requests 1──1 payments
```

## Seeding

`DataSeeder` inserts data only when `APP_SEED_ENABLED=true`, `DEMO_PASSWORD` is set and
`users` is empty. It includes one COMPLETED+PAID service (counted in earnings) and one
COMPLETED+PENDING cash service (not counted), so the earnings rule can be verified.
