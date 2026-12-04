# OliveConnect — Report Notes

## 1. Embed vs Reference Decisions
| Relation | Choice | Justification |
|---|---|---|
| `verger` → `historique`, `derniereMaturite`, `rendementActuel` | **Embed** | Always read with the orchard; bounded size |
| `declaration` → `verger`/`agriculteur` snapshot, `historiqueStatuts` | **Embed** (snapshot) | Queue/list views need no join; status history belongs to declaration |
| `tournee` → `ressources`, `vergerConcerne`, `chefEquipe` | **Embed** snapshot + ids | Plan stays readable even if resource changes later; ids kept for indexed queries |
| `verger` → `agriculteur` | **Reference** (`agriculteurId`) | Many orchards per farmer; farmer profile changes independently |
| `profils` / `administrateurs` → `utilisateur` | **Reference** (`utilisateurId`) | Separates auth credentials from role-specific data |
| `reception` → `tournee` | **Reference** (`tourneeId`) | Independent press-side lifecycle |
| `notification` → `destinataire` | **Reference** (`destinataireId`) | Unbounded growth, queried by recipient |

## 2. Indexes Declared
| Collection | Index | Purpose |
|---|---|---|
| `utilisateurs` | `email` (unique) | Login & duplicate check |
| `profils_agriculteurs` | `utilisateurId` (unique) | Current farmer lookup |
| `profils_responsables` | `utilisateurId` (unique); `(role, zoneAffectee)` | Profile lookup & zone RC routing |
| `administrateurs` | `utilisateurId` (unique) | Admin lookup |
| `vergers` | `localisation` (`2dsphere`); `agriculteurId`; `(zone, statutRecolte)`; `variete` | Public map `$nearSphere`, owner list, filters |
| `declarations_collecte` | `(agriculteur.id, statutActuel)`; `(verger.zone, statutActuel)`; `verger.id`; `tourneeId` | Farmer list, RC queue, tournee linking |
| `ressources` | `(type, statut)`; `gestionnaireId` | Availability search |
| `tournees` | `(statut, dateDebut)`; `chefEquipeId`; `vergerConcerne.id`; `ressources.ressourceId` | Calendar, chef view, double-booking check |
| `receptions_pressoir` | `tourneeId` (unique); `dateReception` | One reception per tournee, period filter |
| `kpis` | `(periode, typeKPI, zone)` | Cached KPI lookup |
| `notifications` | `(destinataireId, lue, dateCreation desc)` | User inbox |

## 3. Class → NoSQL Transformation Rules
1. Each persistent class maps to one lowercase plural French collection.
2. Inheritance (`Utilisateur` roles, `Ressource` subtypes, `ProfilResponsable`) uses a single collection + discriminator (`role` / `type`) with nullable subtype fields.
3. Composition (`historique`, `historiqueStatuts`, `ressources` snapshot in `tournees`) is embedded.
4. Associations with independent lifecycles use `_id` references, with lightweight snapshots where list views display names/zones.
5. Bounded 1–N are embedded; unbounded 1–N (`declarations_collecte`, `receptions_pressoir`, `notifications`) are separate collections.
6. Enums are stored as strings; coordinates as GeoJSON `Point` (`[longitude, latitude]`).
7. Derived KPIs are computed via `MongoTemplate` aggregations/queries and optionally cached in `kpis`.

## 4. Persistence API Justification
- `MongoRepository` handles standard CRUD and derived queries (`findByEmail`, `findByAgriculteurId`, `findByTourneeId`).
- `MongoTemplate` handles dynamic multi-criteria filters (`PublicVergerController`), `2dsphere` geospatial queries (`nearSphere`), atomic `$inc` capacity updates (`findAndModify` in `PressoirService`), and aggregation pipelines (`KpiService`).
- `MongoTransactionManager` ensures multi-document atomicity for tournée planning/start/finish/cancel and pressoir reception + capacity decrement.

## 5. Test Suite Summary
- `PlatformApplicationTests`: Spring context loads offline.
- `HealthCheckControllerTest`: `GET /api/health` returns 200.
- `MongoTestGuardTest`: Atlas URI (`mongodb.net`) and non-test DB rejected; `oliveconnect_test` accepted.
- `AuthControllerExceptionTest`: Duplicate email → 409; invalid payload → 400 with `fieldErrors`.
- `JwtSecurityTest`: Missing/invalid JWT → 401 JSON; valid JWT → 200; wrong role → 403 JSON.
- `AuthAndAdminTest`: Public register forces `AGRICULTEUR` + `EN_ATTENTE`; `EN_ATTENTE` login blocked (403); admin activation; non-admin → 403.
- `SeedDataLoaderTest` & `SeedDataLoaderIT`: Role/BCrypt injection, non-empty collection skip, `V1` + `2dsphere` index check.
- `VergerServiceTest`: Farmer isolation, other farmer → 403, delete with open declaration → 409, public DTO projection.
- `DeclarationServiceTest`: Validation transition, invalid transition → 409, other farmer's verger → 403, modify during `EN_COURS` → 409, `URGENTE` sorting.
- `MaturityAndNotificationTest`: `OPTIMALE` flips `EN_PRODUCTION → PRET_A_RECOLTER` and notifies RC; other user notification → 403.
- `RessourceServiceTest`: `BENNE` without capacity → 400; delete `AFFECTEE` → 409; non-logistics write → 403.
- `TourneeServiceTest`: Already assigned resource → 409; creation marks `AFFECTEE` + `PLANIFIEE`; finish frees resources; cancel when `EN_COURS` → 409; other chef → 403.
- `PressoirServiceTest`: Reception decrements capacity; weight > capacity → 409; duplicate reception → 409.
- `KpiServiceTest` & `KpiAggregationIT`: `RENDEMENT` aggregation, empty period → `[]`.
- `ExternalImportServiceTest`: Valid item imported, invalid skipped, `/api/admin/import` admin-only (403).
