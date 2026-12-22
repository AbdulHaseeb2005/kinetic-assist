-- Kinetic Assist - database creation only.
-- Tables are created/updated by Spring Boot (Hibernate/JPA) at application start.
-- This script is idempotent: if kinetic_assist already exists, nothing happens.
-- Run with psql, for example:
--   & "C:\Program Files\PostgreSQL\18\bin\psql.exe" -U postgres -f create_database.sql

SELECT 'CREATE DATABASE kinetic_assist'
WHERE NOT EXISTS (SELECT FROM pg_database WHERE datname = 'kinetic_assist')\gexec
