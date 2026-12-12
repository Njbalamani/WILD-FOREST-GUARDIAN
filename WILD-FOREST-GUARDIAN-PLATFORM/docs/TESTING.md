# Testing

## Automated tests (source)
- Backend: no `backend/src/test` tests found.
- Frontend: no `*.test.*`/`*.spec.*` files found.
- AI service: no automated tests found.

## Validation executed (this workspace)
| Check | Command | Result |
|---|---|---|
| Frontend production build | `cd frontend && npm run build` | PASS (Vite build succeeded) |
| Backend compile/package | `mvn -DskipTests package` (backend) | PASS (BUILD SUCCESS) |
| Static scan for TODO/FIXME | source scan | No TODO/FIXME markers found in app source |
| Runtime smoke (services) | HTTP checks to 8095/8096 during inspection | Not running at inspection time (stale `.tmp` logs/pids only) |

## Recommended manual smoke test
1. Start PostGIS/Redis, AI, backend, frontend.
2. Login with a demo user (local demo only).
3. Open Dashboard, Map, Satellite, Biodiversity, Fire, Incidents pages.
4. Upload a sample image and run analysis.
5. Create/update an incident and confirm audit entry.

## Gaps
- No unit/integration/security/AI evaluation tests committed.
- No CI workflow in repository.


