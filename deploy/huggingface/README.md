---
title: Kinetic Assist Backend
emoji: 🚗
colorFrom: yellow
colorTo: blue
sdk: docker
app_port: 8080
pinned: false
---

# Kinetic Assist Backend

Spring Boot 3.4.5 REST API for the Kinetic Assist roadside-assistance app.

- `GET /api/health` — public health check (`{"status":"UP"}`)
- `/api/auth/**`, `/api/customer/**`, `/api/provider/**`, `/api/admin/**` — REST API

## Required settings

Add these in **Settings → Variables and secrets**:

Secrets: `DB_URL` (Neon JDBC URL), `DB_USERNAME`, `DB_PASSWORD`, `DEMO_PASSWORD`, `JWT_SECRET`.

Variables: `APP_SEED_ENABLED=true`, `DDL_AUTO=update`, `JWT_EXPIRATION_HOURS=24`.

Source repository: https://github.com/AbdulHaseeb2005/kinetic-assist
