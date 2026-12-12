# API Documentation

Base URL (local): `http://localhost:8095`  
Auth: `Authorization: Bearer <JWT>` for protected endpoints.  
Interactive docs: `/swagger-ui.html`, OpenAPI: `/v3/api-docs`.

## Auth
| Method | Path | Auth | Notes |
|---|---|---:|---|
| POST | `/api/auth/login` | No | Returns JWT + user |
| GET | `/api/auth/me` | Yes | Current profile |

## Dashboard / Meta
| Method | Path | Auth |
|---|---|---:|
| GET | `/api/dashboard/summary` | Yes |
| GET | `/api/meta/*` | No (public by security config) |

## Forest / GIS
| Method | Path | Auth |
|---|---|---:|
| GET/POST | `/api/forests` | Yes |
| GET/PUT/DELETE | `/api/forests/{id}` | Yes |
| GET/POST | `/api/zones` | Yes |
| GET/PUT/DELETE | `/api/zones/{id}` | Yes |
| GET/POST | `/api/observation-points` | Yes |
| GET/PUT/DELETE | `/api/observation-points/{id}` | Yes |
| GET | `/api/map/overview` | Yes |
| GET | `/api/map/zone/{id}/geojson` | Yes |

## Satellite / Change Detection
| Method | Path | Auth | Notes |
|---|---|---:|---|
| GET/POST | `/api/satellite-images` | Yes | POST multipart upload |
| GET | `/api/satellite-images/{id}` | Yes | |
| GET | `/api/satellite-images/{id}/content` | Yes | file/bytes |
| POST | `/api/satellite-images/{id}/analyze` | Yes | land-cover analysis via AI |
| GET | `/api/analyses` | Yes | |
| GET | `/api/change-detections` | Yes | |
| POST | `/api/satellite-images/change-detection` | Yes | before/after analysis |

## Biodiversity / Wildlife
| Method | Path | Auth |
|---|---|---:|
| GET/POST | `/api/species` | Yes |
| GET/PUT/DELETE | `/api/species/{id}` | Yes |
| GET/POST | `/api/observations` | Yes |
| GET/DELETE | `/api/observations/{id}` | Yes |
| POST | `/api/observations/{id}/image` | Yes |
| POST | `/api/observations/{id}/classify` | Yes |
| GET | `/api/camera-traps` | Yes |
| POST | `/api/camera-traps` | Yes |
| POST | `/api/camera-traps/{id}/upload` | Yes |
| POST | `/api/ai/biodiversity-trend` | Yes |

## Fire / Ecology / AI helpers
| Method | Path | Auth |
|---|---|---:|
| GET/POST | `/api/fire-risk` | Yes |
| POST | `/api/fire-risk/estimate` | Yes |
| GET/POST | `/api/fire-actions` | Yes |
| GET/POST | `/api/metrics` | Yes |
| POST | `/api/ai/vegetation-anomaly` | Yes |
| POST | `/api/ai/fire-risk-estimate` | Yes |

## Restoration / Field Ops
| Method | Path | Auth |
|---|---|---:|
| GET/POST | `/api/restoration/projects` | Yes |
| GET/PUT | `/api/restoration/projects/{id}` | Yes |
| POST | `/api/restoration/projects/{id}/activities` | Yes |
| GET/POST | `/api/field-operations` | Yes |
| PUT | `/api/field-operations/{id}` | Yes |

## Incidents
| Method | Path | Auth |
|---|---|---:|
| GET/POST | `/api/incidents` | Yes |
| GET/PUT | `/api/incidents/{id}` | Yes |
| POST | `/api/incidents/{id}/status` | Yes |
| POST | `/api/incidents/{id}/notes` | Yes |
| POST | `/api/incidents/{id}/evidence` | Yes |
| GET | `/api/incidents/{id}/evidence/{evidenceId}/content` | Yes |

## Admin / Audit
| Method | Path | Auth |
|---|---|---:|
| GET/POST | `/api/users` | Yes (admin) |
| PUT | `/api/users/{id}` | Yes (admin) |
| GET | `/api/audit` | Yes (admin/auditor) |

## Errors
- `401` JSON when unauthenticated.
- `403` JSON when forbidden.
- Validation/service errors return Spring/API error responses (message included).
