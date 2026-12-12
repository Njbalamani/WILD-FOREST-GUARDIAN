export type Role = 'ADMIN'|'CONSERVATION_OFFICER'|'RESEARCHER'|'FIELD_WORKER'|'AUDITOR';
export interface User { id:string; username:string; displayName:string; email:string; role:Role; active:boolean; sensitiveLocationAccess:boolean; permissions:string[]; }
export interface LoginResponse { token:string; tokenType:string; expiresInSeconds:number; user:User; }
export interface Forest { id:string; name:string; description?:string; regionType:string; areaHectares?:number; geometry:any; dataSource?:string; createdAt?:string; zoneCount?:number; }
export interface Zone { id:string; name:string; forestRegionId:string; forestRegionName?:string; zoneType:string; protectionLevel?:string; geometry:any; createdAt?:string; }
export interface ObservationPoint { id:string; name:string; forestRegionId:string; forestRegionName?:string; habitatType?:string; elevationM?:number; location:any; createdAt?:string; }
export interface ImageItem { id:string; title:string; sourceType:string; captureDate:string; cloudCoverPct?:number; sensor?:string; footprint:any; sizeBytes?:number; width?:number; height?:number; checksumSha256?:string; uploadedBy?:string; dataSource?:string; createdAt?:string; }
export interface ChangeItem { id:string; beforeImage:any; afterImage:any; detectedAt:string; changeType:string; confidence:number; affectedAreaHa:number; severity:string; geometry:any; algorithm?:string; summary?:string; status:string; reviewedBy?:string; reviewedAt?:string; reviewNote?:string; createdAt?:string; }
export interface Species { id:string; scientificName:string; commonName:string; iucnStatus:string; threatened:boolean; habitatNotes?:string; conservationPriority?:string; observationCount:number; }
export interface Observation { id:string; species:any; observedAt:string; count:number; method:string; confidence?:number; verified:boolean; verifiedBy?:string; notes?:string; observedBy?:string; location:any; locationObscured?:boolean; createdAt?:string; }
export interface CameraTrap { id:string; name:string; forestRegionId:string; forestRegionName?:string; installedAt?:string; active:boolean; location:any; locationObscured?:boolean; sensitive:boolean; classifiedLabel?:string; classificationConfidence?:number; classificationStatus?:string; classifiedSpecies?:any; hasImage:boolean; imageCapturedAt?:string; updatedAt?:string; }
export interface FireAssessment { id:string; zoneId:string; zoneName:string; assessedAt:string; riskLevel:string; riskScore:number; temperatureC?:number; humidityPct?:number; windSpeedKph?:number; vegetationMoisturePct?:number; droughtIndex?:number; factors:any; recommendations?:string; modelSource?:string; status:string; createdBy?:string; createdAt?:string; responseActionCount?:number; }
export interface FireAction { id:string; assessmentId:string; action:string; notes?:string; performedBy:string; performedAt:string; actionStatus:string; }
export interface Incident { id:string; referenceCode:string; category:string; title:string; description:string; severity:string; status:string; reportedBy:string; assignedTo?:string; zoneId?:string; zoneName?:string; location:any; locationObscured?:boolean; reportedAt:string; resolvedAt?:string; resolutionNotes?:string; confidential:boolean; createdAt?:string; updatedAt?:string; noteCount:number; evidenceCount:number; }
export interface IncidentNote { id:string; note:string; author:string; createdAt:string; }
export interface Evidence { id:string; originalName?:string; contentType?:string; sizeBytes?:number; checksumSha256?:string; description?:string; uploadedBy:string; uploadedAt:string; fileAvailable:boolean; }
export interface Project { id:string; name:string; forestRegionId:string; forestRegionName?:string; zoneId?:string; zoneName?:string; startDate:string; endDate?:string; targetAreaHa:number; areaPlantedHa?:number; speciesPlanted?:string; status:string; leadName?:string; targetSurvivalRate?:number; currentSurvivalRate?:number; description?:string; geometry:any; activityCount:number; totalSeedlings:number; progressPct:number; createdAt?:string; }
export interface Activity { id:string; projectId:string; activityType:string; performedAt:string; team?:string; seedlingsPlanted?:number; survivalCount?:number; notes?:string; evidenceAvailable:boolean; createdAt?:string; }
export interface FieldOp { id:string; code:string; title:string; operationType:string; scheduledDate:string; completedDate?:string; status:string; assignedTeam?:string; teamSize?:number; leadName?:string; zoneId?:string; zoneName?:string; notes?:string; createdAt?:string; }
export interface DashboardSummary {
  forestRegions:number; conservationZones:number; observations:number; observationsLast30Days:number;
  threatenedSpecies:number; unverifiedObservations:number; pendingChanges:number; highRiskZones:number;
  openIncidents:number; activeRestorationProjects:number; activeCameraTraps:number; aiServiceStatus:string;
  latestAverageNdvi?:number; recentChanges:any[]; recentIncidents:any[]; recentRisk:any[]; observationTrend:any[];
  demoData:boolean; riskDisclaimer:string;
}
export interface MapFeatureCollection { type:'FeatureCollection'; features:any[]; }
export interface AuditEntry { id:number; entityType:string; entityId?:string; action:string; actorUsername:string; actorRole:string; summary:string; detailsJson?:string; ipAddress?:string; occurredAt:string; recordHash?:string; prevHash?:string; }
export interface AuditPage { items:AuditEntry[]; page:number; size:number; totalElements:number; totalPages:number; }
