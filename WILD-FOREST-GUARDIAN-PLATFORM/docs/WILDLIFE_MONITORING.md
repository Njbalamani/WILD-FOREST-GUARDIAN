# Wildlife Monitoring

## Implemented in code
- **Species catalog**: CRUD/list via `/api/species` and UI page.
- **Observations**: create/list/delete observations with species, zone, point, source, count, notes, coordinates/time.
- **Sensitive location masking**: non-privileged roles receive masked/grid coordinates for sensitive species observations (service-layer policy).
- **Observation images**: upload image and run AI classification endpoint (`/api/observations/{id}/image`, `/classify`).
- **Camera traps**: register/list traps and upload captures (`/api/camera-traps*`).
- **Biodiversity trend**: trend analysis endpoint/UI using observation series.

## Partially / demo-only behavior
- Wildlife "classification" is filename/EXIF/token heuristic, not computer-vision species detection.
- Camera/sensor integrations are represented as API records/uploads, not live device connectors.

## Not implemented
- Real-time camera trap streaming.
- Automated poacher/animal detection from video.
- Verified species recognition model.
- Field alert push notifications.

## Data handling
Use sample/synthetic media for testing. Avoid uploading real sensitive wildlife location data.

