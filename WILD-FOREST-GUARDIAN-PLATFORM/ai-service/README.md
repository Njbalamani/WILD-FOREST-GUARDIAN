# AI Service

FastAPI service providing deterministic/heuristic analytics used by the backend.

## Endpoints
- `GET /health`
- `POST /v1/landcover/classify`
- `POST /v1/change-detection/analyze`
- `POST /v1/wildlife/classify`
- `POST /v1/vegetation/anomaly`
- `POST /v1/fire-risk/estimate`
- `POST /v1/biodiversity/trend`

## Run
```bash
pip install -r requirements.txt
uvicorn app.main:app --host 127.0.0.1 --port 8096
```

## Important limitation
This service uses illustrative heuristics (not trained/validated ML models). Responses include limitation text; do not treat outputs as real-world detection or safety decisions.
