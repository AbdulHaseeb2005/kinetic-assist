# Demo accounts

All demo accounts share the password stored in `DEMO_PASSWORD` inside `backend\.env`.
No password is hardcoded in source code.

| Role | Name | Email | Notes |
|------|------|-------|-------|
| ADMIN | Haseeb Admin | `admin.dispatch@roadside-assist.pk` | admin mobile screens |
| CUSTOMER | Haseeb Yasir | `haseeb@example.com` | Toyota Corolla LEA-1234, completed + paid request |
| CUSTOMER | Ahmed Khan | `ahmed@example.com` | Honda Civic ICT-5678, completed pending cash + arrived request |
| CUSTOMER | Ayesha Malik | `ayesha@example.com` | Suzuki Alto ICT-9012, pending request |
| PROVIDER | Ali Raza | `ali.raza@provider.quickassist.pk` | Mechanic, Battery, Fuel |
| PROVIDER | Bilal Ahmed | `bilal.ahmed@provider.quickassist.pk` | Towing, Flat Tyre |
| PROVIDER | Usman Malik | `usman.malik@provider.quickassist.pk` | Mechanic, Flat Tyre |

## Demo data includes

- 5 service categories with base prices.
- `provider_services` links so providers only see matching requests.
- One COMPLETED + PAID service (appears in earnings).
- One COMPLETED + PENDING cash service (does **not** appear in earnings).
- One unassigned PENDING request (provider accept or admin assign).
- One ACCEPTED request and one ARRIVED request.
- One 5-star review.
- Availability records with real-looking demo coordinates used only as seeded demo data.

## Important

- Registration creates **customer** accounts only. Provider/admin accounts come from the seeder.
- Set `APP_SEED_ENABLED=false` after the first successful start if you do not want demo rows re-created
  in an empty database. Seeding never runs against a non-empty `users` table.
