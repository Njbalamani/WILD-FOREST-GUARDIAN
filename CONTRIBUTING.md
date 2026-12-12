# Contributing

## Scope
This repository contains the Wild-Forest-Guardian demo platform (Spring Boot backend, FastAPI AI service, React frontend). Contributions should preserve existing behavior unless a bug fix is intentional and documented.

## Local setup
1. Copy `.env.example` values into your environment (do not commit secrets).
2. Start infrastructure: `docker compose -f infra/docker-compose.yml up -d`
3. Start AI service: `cd ai-service && pip install -r requirements.txt && uvicorn app.main:app --host 127.0.0.1 --port 8096`
4. Start backend: `cd backend && mvn spring-boot:run` (or run the packaged jar)
5. Start frontend: `cd frontend && npm install && npm run dev`

## Development guidelines
- Keep changes small and verifiable.
- Do not commit credentials, private location data, or generated runtime data (`data/`, `.tmp/`, `.tools/`).
- Prefer existing code style and libraries.
- Add/update documentation when behavior or configuration changes.
- Run relevant checks before submitting (frontend build, backend package/tests).

## Reporting issues
Include: steps to reproduce, expected vs actual behavior, logs (redacted), OS/runtime versions, and affected module.
