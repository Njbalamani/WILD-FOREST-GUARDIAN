# Forest Conservation Workflow

## Implemented workflow
```mermaid
flowchart TD
  A[Define forest regions/zones/points] --> B[Collect observations & metrics]
  B --> C[Upload satellite/drone images]
  C --> D[Run AI-assisted analysis]
  B --> E[Create incidents / fire risk records]
  D --> E
  E --> F[Assign field operations / response actions]
  F --> G[Track restoration activities]
  G --> H[Review dashboard, map, audit logs]
```

## Modules supporting the workflow
- **Forest/GIS**: manage regions, zones, observation points; map overview.
- **Satellite**: upload imagery, analyze land cover, run change detection.
- **Ecology**: record environmental metrics; vegetation anomaly analysis.
- **Fire**: create risk assessments, estimate risk via AI, log response actions.
- **Restoration**: manage projects and activities with progress/status.
- **Incidents**: report incidents, update status, add notes/evidence.
- **Audit**: review recorded actions.

## Not implemented (future)
- Automated satellite ingestion pipelines.
- Real sensor telemetry ingestion.
- Automated dispatch/notification workflows.

