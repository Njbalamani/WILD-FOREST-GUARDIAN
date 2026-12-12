# Troubleshooting

## Backend fails with `invalid value for parameter "TimeZone": "Asia/Calcutta"`
Cause: PostgreSQL JDBC session timezone incompatibility on some Windows setups.  
Fix: keep `WFG_DB_URL` / datasource configured with `TimeZone=UTC` (already set in `application.yml`).

## Backend cannot connect to DB
- Ensure Docker services are up: `docker compose -f infra/docker-compose.yml ps`
- Confirm port `55432` and credentials match `WFG_DB_*`.

## AI analysis fails / "AI service unavailable"
- Start AI service on `8096`.
- Confirm `WFG_AI_URL` points to the running service.

## Frontend cannot call API
- Start backend on `8095`.
- In dev, use Vite (`npm run dev`) so `/api` proxy works.

## Login fails on fresh DB
- Ensure `WFG_DEMO_SEED=true` for local demo or create users via admin API/DB.
- Do not use demo defaults outside local development.

## Upload errors
- Check file size (default max 20MB) and `WFG_STORAGE_DIR` permissions.
