# Frontend

React + TypeScript + Vite UI for Wild-Forest-Guardian.

## Run
```bash
npm install
npm run dev
```
Dev server: `http://localhost:5190` (proxies `/api` to backend on `8095`).

## Build
```bash
npm run build
```

## Structure
- `src/api.ts` - API client (JWT attach, JSON/form upload, blob download)
- `src/auth.tsx` - auth state
- `src/App.tsx` - routes/guards
- `src/pages/*` - dashboard, map, satellite, biodiversity, fire, ecology, restoration, incidents, admin

See root `README.md` and `docs/` for full system details.
