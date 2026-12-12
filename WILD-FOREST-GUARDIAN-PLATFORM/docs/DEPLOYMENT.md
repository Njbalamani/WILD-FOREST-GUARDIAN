# Deployment

## Local (development)
1. Copy `.env.example` values into your environment (or set `WFG_*` vars). Do not commit secrets.
2. Start DB/Redis:
   ```bash
   docker compose -f infra/docker-compose.yml up -d
   ```
3. Start AI service (port 8096):
   ```bash
   cd ai-service
   pip install -r requirements.txt
   uvicorn app.main:app --host 127.0.0.1 --port 8096
   ```
4. Start backend (port 8095):
   ```bash
   cd backend
   mvn spring-boot:run
   ```
5. Start frontend (port 5190):
   ```bash
   cd frontend
   npm install
   npm run dev
   ```

## Environment variables (main)
- Backend: `WFG_DB_URL`, `WFG_DB_USER`, `WFG_DB_PASSWORD`, `WFG_REDIS_HOST`, `WFG_REDIS_PORT`, `WFG_JWT_SECRET`, `WFG_STORAGE_DIR`, `WFG_AI_URL`, `WFG_CORS_ORIGINS`, `WFG_DEMO_SEED`.
- Frontend: Vite proxy is used in dev; configure deployment reverse proxy for `/api`.

## Production notes (minimum)
- Set strong `WFG_JWT_SECRET` and disable demo seed.
- Use managed Postgres/Redis with TLS and backups.
- Run backend/AI behind HTTPS reverse proxy; do not expose AI publicly unless protected.
- Store uploads on durable private storage; enforce file scanning/validation as needed.
- Set least-privilege DB credentials and restrict CORS origins.

