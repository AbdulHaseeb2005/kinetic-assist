# Database setup

The project uses PostgreSQL 18 on `localhost:5432`.

## Order of operations (do not skip checks)

1. **Verify the server is running**
   ```powershell
   Get-Service postgresql-x64-18
   ```
2. **Check whether the database already exists**
   ```powershell
   & "C:\Program Files\PostgreSQL\18\bin\psql.exe" -U postgres -lqt | findstr /i kinetic_assist
   ```
3. **Create it only if missing** (the script is idempotent and never drops data)
   ```powershell
   & "C:\Program Files\PostgreSQL\18\bin\psql.exe" -U postgres -f database\create_database.sql
   ```
4. **Start the backend** — JPA creates/updates all tables (`ddl-auto=update`):
   ```powershell
   .\scripts\run-backend.ps1
   ```
5. **Seed demo data** — set `APP_SEED_ENABLED=true` and `DEMO_PASSWORD` in `backend\.env`.
   Seeding runs only when `users` is empty; it never overwrites existing data.
6. **Verify**
   ```powershell
   & "C:\Program Files\PostgreSQL\18\bin\psql.exe" -U postgres -d kinetic_assist -c "\dt"
   ```

`create_database.sql` deliberately contains no `CREATE TABLE` statements — table ownership
belongs to JPA. Demo rows are owned by `DataSeeder`, not by SQL scripts.
