# OliveConnect — Agent Build Specification (Java + MongoDB)

> Single source of truth for the coding agent. Read it fully before touching code.
> Scope: **Spring Boot API + MongoDB only**. No frontend, no hosting, no Nginx, no CI/CD.

---

## 0. Golden rules for the agent

1. **Keep it simple.** Follow this design. Do not invent extra modules, patterns, frameworks or abstractions. If something is not described here, choose the simplest option that works and note it in `PROGRESS.md`.
2. **One step = one commit.** Work through the steps of section 11 in order. After each step: run `./mvnw test` → all green → `git add -A` → `git commit` (message convention below). Never batch several steps in one commit. Never commit a red build.
3. **Small tests at every step.** Each step ships with a few focused tests (happy path + one failure case). No need for exhaustive coverage.
4. **Tracking is mandatory.** Maintain `PROGRESS.md` at the repo root: after each step tick the checkbox, add the commit hash and one line of notes. Keep `git status` clean at the end of every step.
5. **Inspect before editing.** Start by reading the existing code (`pom.xml`, `application.properties`, `SecurityConfig`, `JwtService`, `AuthService`, `Utilisateur`, etc.). Detect the real base package and reuse it everywhere. Do not rewrite working code unless a step says so.
6. **Layers are strict:** `Controller → Service → Repository (DAO) → Entity`. Controllers never touch repositories. Entities are never returned by controllers (use DTOs). Constructor injection only (Lombok `@RequiredArgsConstructor`).
7. **No secrets in git.** `MONGODB_URI` and `JWT_SECRET` come from env vars. A local, git-ignored `.env` holds the real values: the agent may load it to run the app but must never print it, copy its values anywhere, or commit it. Verify `.env` is ignored before every commit.
8. **Do not touch** frontend, hosting, reverse proxy, monitoring, CI. Docker Compose is only used for MongoDB.
9. **Ask nothing, decide and document.** If a spec detail is ambiguous, pick the simplest reading, write it in `docs/DECISIONS.md` (one line), move on.
10. **Language:** code, identifiers, endpoints in English-or-French exactly as written in this file (collection/field names are French to match the seed data); messages/comments in English.

### Commit convention (Conventional Commits)
`<type>(<scope>): <short message>` — types: `feat`, `fix`, `test`, `refactor`, `chore`, `docs`.
Examples: `feat(auth): add JWT request filter`, `test(declaration): cover status transitions`.
Commit body (optional): what changed + tests added.

---

## 1. Project context (from the course brief)

Cooperative olive-oil platform for the Sfax region. Farmers declare harvests (planned or urgent) and report orchard maturity; the cooperative plans collection rounds ("tournées") according to maturity and resource availability; field teams update progress; the press ("pressoir") confirms reception (weight + quality) and exposes remaining capacity; an administrator manages accounts. A dashboard shows KPIs computed by **MongoDB aggregation**.

**Evaluation is competitive and checks consistency between: class model ↔ NoSQL schema ↔ Spring Boot API.** Everything you build must match sections 6–8 exactly.

### Features in scope (group's choice)
| Code | Feature | Main actors |
|---|---|---|
| F1 | Collection & orchard management platform (harvest declarations, planning, notifications, maturity reporting) | Agriculteur, Responsable collecte, Chef d'équipe |
| F3 | Resource management (workers, tractors, dumpsters, calendar) | Responsable logistique, Responsable collecte |
| F4 | Interactive map data (orchards, maturity, variety, harvest status — geo queries) | Visiteur, Agriculteur, Responsable collecte |
| F5 | Performance dashboard (yield, collection delay, dumpster fill rate via aggregation) | Responsable collecte, Responsable pressoir, Admin |

**Out of scope:** F2 as a separate "alert module" (no `alertes` collection, no real-time push). Maturity reporting is kept as a simple part of F1 (section 8.3). Also out of scope: weather collection, WebSocket/SSE, email/SMS, file upload, frontend, hosting.

### Quality requirements that affect the backend
- Role-based auth; each farmer sees **only their own** data.
- Map/search queries must stay well under 10 s → proper **indexes** (section 6.3).
- Logging with SLF4J (Logback default is fine; Log4j is optional, do not add it).
- Tests with JUnit 5 (+ Mockito, MockMvc), nominal and alternative scenarios.

---

## 2. Current state of the project (already done — do not redo)

**Stack:** Java 17, Spring Boot `4.1.3`, Spring Data MongoDB, Spring Security, Lombok, Bean Validation, JJWT `0.11.5`. Port `8092`, app name `oliveconnect-platform`.

| Done | Details |
|---|---|
| Maven project + wrapper | `pom.xml`, `mvnw` |
| `docker-compose.yml` (local dev/test DB) | `mongo:9.0` on host port **27018**, replica set `rs0` (`--replSet rs0 --bind_ip_all`), volume `mongo-data`, one-shot `mongo-init-replica` container |
| Health check | `GET /api/health` (public) |
| Mongo config | `mongodb://localhost:27018/oliveconnect_db?directConnection=true`, `auto-index-creation=true` |
| JWT config | `jwt.secret=${JWT_SECRET}`, `jwt.expiration=86400000` |
| `Utilisateur` document | collection `utilisateurs`: `id`, unique `email`, BCrypt `motDePasse`, `nomComplet`, `role` |
| `UtilisateurRepository` | `findByEmail` |
| `JwtService` | HS256, `role` claim, email subject, extract/validate |
| `SecurityConfig` | stateless, BCrypt, `DaoAuthenticationProvider`, `AuthenticationManager`, CSRF off, `/api/auth/**` + `/api/health` public |
| Auth | `POST /api/auth/register`, `POST /api/auth/login` (`AuthResponse`: token, role, nomComplet), `AuthService` |

### Known gaps (fixed in the steps below)
- No `OncePerRequestFilter` validating Bearer tokens → protected endpoints are not actually protected.
- Duplicate email throws a raw `RuntimeException`; no global `@RestControllerAdvice`.
- Only the default `PlatformApplicationTests` exists.
- `application.properties` line 9: trailing backslash `\` on `spring.mongodb.uri` → remove it.
- `register` is public and accepts any role → must be restricted (section 5).
- `Utilisateur` lacks `statutCompte`; field is named `motDePasse` while seed data uses `motDePasseHash`.

---

## 2b. Database environments (MongoDB Atlas shared + local for tests)

The group shares **one MongoDB Atlas cluster** (free M0, replica set → transactions work). Atlas is the runtime database for everyone.

| Use | Database | Where |
|---|---|---|
| App runtime (all developers, demo) | `oliveconnect_db` | **Atlas**, via env var `MONGODB_URI` |
| Mongo-tagged tests (repository/aggregation) | `oliveconnect_test` | **Local Docker Compose** Mongo (`localhost:27018`), or `MONGODB_TEST_URI` if set |
| Service/controller tests | none | Mockito / MockMvc, no database |

Rules:
1. `application.properties` uses `spring.mongodb.uri=${MONGODB_URI:mongodb://localhost:27018/oliveconnect_db?directConnection=true}` — with no env var the app falls back to local Docker, so nobody is blocked. No Spring profile needed for this.
2. The Atlas URI (`mongodb+srv://user:password@cluster/oliveconnect_db?...`) is **never committed**. Provide `.env.example` with placeholders (`MONGODB_URI=`, `JWT_SECRET=`); real `.env` is git-ignored. Document in README how to export the variables (IntelliJ run configuration or shell).
3. Atlas access: one dedicated database user with `readWrite` on `oliveconnect_db` only (no admin role); IP allowlist set by the group owner. Never share an Atlas account login.
4. **Tests must never run against Atlas.** Test config must not read `MONGODB_URI`; it reads `MONGODB_TEST_URI` with a local default. Add a safety guard in the Mongo test base class: abort if the URI contains `mongodb.net` or the database name is not `oliveconnect_test`.
5. The seeder (`seed` profile) only inserts into **empty** collections, so re-running it on the shared Atlas DB is safe. Only one person runs it the first time. It never drops anything.
6. No destructive code (`dropDatabase`, `deleteAll` on startup) outside test code that passes the guard of rule 4.
7. Backups: no automatic backup on M0 → document a `mongodump` command in the README (hosting phase, low priority).

---

## 3. Tech conventions

- Java 17, Spring Boot 4.1.3. **Spring Boot 4 / Security 7 / Jackson 3 changed some packages and test starters** — if an import or test annotation from older tutorials does not compile, check the real dependency and adapt; do not downgrade Boot.
- Persistence: **Spring Data MongoDB** (`MongoRepository` for CRUD/derived queries, `MongoTemplate` for geo queries and aggregations). Justification for the report: native fit with Spring Data DAO requirement, derived queries for simple cases, `MongoTemplate` for `$geoNear`/`$group`/`$lookup` pipelines.
- Dates: `java.time.Instant` (Mongo stores as UTC `Date`).
- Geo: `GeoJsonPoint` (`[longitude, latitude]`).
- IDs: `String` (`@Id`). Seed ids (`V1`, `T1`, `D1`…) are plain strings; new documents may use generated ObjectId strings.
- Mapping DTO↔Entity: hand-written static mapper methods in `mapper/` (no MapStruct).
- Validation: Jakarta annotations on request DTOs + `@Valid` in controllers.
- Transactions: replica set is enabled → declare a `MongoTransactionManager` bean in a `MongoConfig` and use `@Transactional` **only** where several documents must change together (tournée creation/cancel/finish, pressoir reception).
- Enums stored as strings.
- Lombok: `@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor` on entities/DTOs; no `@Data` on documents with embedded lists if it causes issues.

### Package layout (adapt the root to the existing base package)
```
<base>
 ├─ config/        SecurityConfig, MongoConfig
 ├─ security/      JwtService, JwtAuthFilter, CurrentUserService, handlers (401/403)
 ├─ controller/    *Controller
 ├─ service/       *Service
 ├─ repository/    *Repository (Spring Data)
 ├─ entity/        documents + embedded classes + enums (entity/enums)
 ├─ dto/           request/ and response/
 ├─ mapper/        *Mapper
 └─ exception/     ApiException(s), GlobalExceptionHandler, ApiError
```

---

## 4. Actors → roles

Stored in `utilisateurs.role` (enum `Role`):

| Role | Spring authority | Notes |
|---|---|---|
| (Visiteur) | none (unauthenticated) | Only public endpoints |
| `AGRICULTEUR` | `ROLE_AGRICULTEUR` | Has a `profils_agriculteurs` doc |
| `RESPONSABLE_COLLECTE` | `ROLE_RESPONSABLE_COLLECTE` | Has a zone (`zoneAffectee`) |
| `CHEF_EQUIPE` | `ROLE_CHEF_EQUIPE` | Has `tourneeEnCours` |
| `RESPONSABLE_LOGISTIQUE` | `ROLE_RESPONSABLE_LOGISTIQUE` | Owns warehouse + resources |
| `RESPONSABLE_PRESSOIR` | `ROLE_RESPONSABLE_PRESSOIR` | Has `capaciteDisponible` |
| `ADMINISTRATEUR` | `ROLE_ADMINISTRATEUR` | Has `administrateurs` doc (`SUPER_ADMIN`) |

(External systems — weather/press — are simulated by the import step, section 11 step 13.)

`statutCompte` enum: `EN_ATTENTE`, `ACTIF`, `SUSPENDU`. Only `ACTIF` can log in.

---

## 5. Security rules

1. `JwtAuthFilter` (`OncePerRequestFilter`): read `Authorization: Bearer <jwt>`, validate, load user, set `SecurityContext` with authority `ROLE_<role>`. Invalid/missing token on protected route → **401** JSON (`ApiError`). Wrong role → **403** JSON.
2. Enable `@EnableMethodSecurity`; use `@PreAuthorize("hasRole('...')")` on controller methods **or** `requestMatchers` in `SecurityConfig` — pick one style (prefer `@PreAuthorize`, it is easier to test).
3. **Public endpoints:** `POST /api/auth/**`, `GET /api/health`, `GET /api/public/**` (map data for visitors).
4. **Registration hardening:** public `POST /api/auth/register` always creates `role=AGRICULTEUR`, `statutCompte=EN_ATTENTE` (the request must not choose the role) and also creates the matching `profils_agriculteurs` document (generates `numeroAdherent`). An admin activates the account. Staff accounts are created only by the admin via `POST /api/admin/utilisateurs`.
5. **Login** rejects non-`ACTIF` accounts with 403 and a clear message.
6. **Ownership rule (farmer isolation):** an `AGRICULTEUR` can only read/modify verger, declaration and notification data that belongs to them (matched through `CurrentUserService.getAgriculteurId()`: utilisateur → `profils_agriculteurs.utilisateurId` → `_id`). Violation → **403**. `RESPONSABLE_COLLECTE` is limited to their `zoneAffectee`.
7. Never return `motDePasse` / `motDePasseHash` in any response.

### Access matrix (summary)
| Resource | Public | AGRI | RC | CE | LOG | PRE | ADMIN |
|---|---|---|---|---|---|---|---|
| Map / public vergers | R | R | R | R | R | R | R |
| Own vergers | – | CRUD(own) | R(zone) | R(tournée) | – | – | R |
| Declarations | – | C/R/U/cancel(own) | R/validate/reject(zone) | R(tournée) | – | – | R |
| Maturity report | – | C(own) | R(zone) | C | – | – | – |
| Tournées | – | R(own vergers) | CRUD(zone) | R/progress(own) | R | – | R |
| Resources | – | – | R | – | CRUD | – | R |
| Réceptions | – | – | R | – | – | C/R | R |
| KPIs | – | – | R | – | – | R | R |
| Users | – | – | – | – | – | – | CRUD |
| Notifications | – | own | own | own | own | own | own |

---

## 6. NoSQL data model

### 6.1 Collections (match the seed JSON exactly — names, fields, casing)

All collection names are lowercase French plural. Field names are camelCase as in the seed.

**`utilisateurs`**
```
_id, nomComplet, email (unique), motDePasseHash (BCrypt), statutCompte, role
```
> Seed users have no `role`, and fake hashes (`h1`…). The seeder (step 13) injects `role` from the id mapping (section 12) and replaces hashes with a BCrypt of a dev password. Rename the entity field `motDePasse` → `motDePasseHash` (keep the request DTO field name `motDePasse`).

**`profils_agriculteurs`** — `_id` (`AGRI_001`), `utilisateurId`, `numeroAdherent`, `region`

**`profils_responsables`** — one collection, one class `ProfilResponsable`, discriminator `role`; role-specific fields are nullable:
- `RESPONSABLE_COLLECTE`: `zoneAffectee`, `demandesEnAttente` (int, informational counter)
- `CHEF_EQUIPE`: `zoneAffectee`, `tourneeEnCours` (tournée id or null)
- `RESPONSABLE_PRESSOIR`: `pressoirId`, `capaciteDisponible` (kg)
- `RESPONSABLE_LOGISTIQUE`: `zoneAffectee`, `entrepotPrincipal {nom, localisation GeoJSON Point}`
- common: `_id`, `utilisateurId`, `role`

**`administrateurs`** — `_id`, `utilisateurId`, `niveauAdmin` (`SUPER_ADMIN`…), `permissions[]` (`GERER_COMPTES`, `SUPERVISER_SERVEUR`)

**`vergers`**
```
_id, nom, zone, variete, localisation (GeoJSON Point), agriculteurId (→ profils_agriculteurs._id),
statutRecolte, derniereMaturite {indice, dateSignalement},
rendementActuel {kgHa, qualite},
historique [ {date, quantite, qualite} ]
```
Enums: `StatutRecolte` = `EN_PRODUCTION`, `PRET_A_RECOLTER`, `EN_RECOLTE`, `RECOLTE`; `IndiceMaturite` = `IMMATURE`, `EN_COURS`, `OPTIMALE`, `DEPASSEE`; `QualiteOlive` = `EXTRA`, `MOYENNE`, `BASSE`.

**`declarations_collecte`**
```
_id,
verger {id, nom, zone},                      // embedded snapshot
agriculteur {id, numero},                    // embedded snapshot
type (PLANIFIEE | URGENTE),
quantiteEstimee (kg),
datePrevue (optional, Instant),
tourneeId (nullable),
statutActuel,
historiqueStatuts [ {statut, date} ]
```
`StatutDeclaration`: `SOUMISE`, `VALIDEE`, `REJETEE`, `PLANIFIEE`, `EN_COURS`, `TERMINEE`, `ANNULEE`.

**`ressources`** — one class `Ressource`, discriminator `type` (`BENNE`, `TRACTEUR`, `OUVRIER`, optionally `MATERIEL`):
```
_id, type, nom, statut (DISPONIBLE | AFFECTEE | MAINTENANCE),
capacite (BENNE only, kg), gestionnaireId (→ utilisateurs), nomEntrepot
```
(`OUVRIER` has no gestionnaire in the seed → nullable.)

**`tournees`**
```
_id, dateDebut, dateFin (nullable), statut,
chefEquipe {id, nom}, chefEquipeId, responsableCollecteId,
vergerConcerne {id, nom},                    // MVP: one orchard per tournée (as in seed)
ressources [ {ressourceId, type, nom, capacite?} ]   // embedded snapshot
quantiteRecolteeKg (nullable)                // filled by the chef d'équipe
```
`StatutTournee`: `PLANIFIEE`, `EN_COURS`, `TERMINEE`, `ANNULEE`.
> `chefEquipe.id`, `chefEquipeId`, `responsableCollecteId` hold **utilisateur ids** (`USR_…`), as in the seed. Keep both `chefEquipe{}` (for display) and `chefEquipeId` (for indexed queries) — this redundancy is intentional and documented.

**`receptions_pressoir`**
```
_id, tourneeId, vergerNom, poidsTotalKg, qualite, dateReception
```
`QualiteReception` = `EXTRA_VIRGIN`, `VIRGIN`, `LAMPANTE` (different enum from `QualiteOlive`, matches seed `EXTRA_VIRGIN`).

**`kpis`** — `_id` (`KPI_<verger>_<TYPE>_<period>`), `periode` (`YYYY-MM`), `typeKPI` (`RENDEMENT`, `DELAI_COLLECTE`, `TAUX_REMPLISSAGE`), `verger {id, nom}`, `zone`, `valeur`, `unite` (`kg/ha`, `jours`, `%`). Written by the dashboard service as a **cache** of aggregation results (optional, step 12).

**`notifications`** (new, simple)
```
_id, destinataireId (utilisateur id), type, message, refType, refId, lue (bool), dateCreation
```
`TypeNotification`: `DECLARATION_VALIDEE`, `DECLARATION_REJETEE`, `TOURNEE_PLANIFIEE`, `TOURNEE_MODIFIEE`, `TOURNEE_ANNULEE`, `MATURITE_SIGNALEE`, `NOUVELLE_DECLARATION`.

### 6.2 Embed vs reference (justify in the report)
| Relation | Choice | Why |
|---|---|---|
| verger → historique, derniereMaturite, rendementActuel | **Embed** | always read with the orchard, bounded size |
| declaration → verger/agriculteur snapshot, historiqueStatuts | **Embed** (snapshot) | list views need no join; history belongs to the declaration |
| tournée → ressources, vergerConcerne, chefEquipe | **Embed** snapshot + ids | plan stays readable even if resource later changes; ids kept for queries |
| verger → agriculteur | **Reference** (`agriculteurId`) | many orchards per farmer, farmer data changes independently |
| profils → utilisateur | **Reference** (`utilisateurId`) | separate auth data from role data |
| reception → tournée | **Reference** (`tourneeId`) | independent lifecycle (press side) |
| notification → destinataire | **Reference** | unbounded growth, queried by recipient |

### 6.3 Indexes (declare with `@Indexed` / `@CompoundIndex` / `@GeoSpatialIndexed` on entities; `auto-index-creation=true` is already on)
| Collection | Index | Reason |
|---|---|---|
| utilisateurs | `email` unique | login |
| profils_agriculteurs | `utilisateurId` unique | current-user lookup |
| profils_responsables | `utilisateurId` unique; `(role, zoneAffectee)` | lookup, zone routing |
| vergers | `localisation` **2dsphere**; `agriculteurId`; `(zone, statutRecolte)`; `variete` | map, owner list, filters |
| declarations_collecte | `(agriculteur.id, statutActuel)`; `(verger.zone, statutActuel)`; `verger.id`; `tourneeId` | farmer list, RC queue |
| ressources | `(type, statut)`; `gestionnaireId` | availability search |
| tournees | `(statut, dateDebut)`; `chefEquipeId`; `vergerConcerne.id`; `ressources.ressourceId` | calendar, chef view, conflict check |
| receptions_pressoir | `tourneeId` unique; `dateReception` | one reception per tournée |
| kpis | `(periode, typeKPI, zone)` | dashboard |
| notifications | `(destinataireId, lue, dateCreation desc)` | inbox |

### 6.4 Class → NoSQL transformation rules (put in the report)
1. Each persistent class → one collection (name = lowercase plural French).
2. Inheritance (`Utilisateur` roles, `Ressource` subtypes, responsables profiles) → **single collection + discriminator field** (`role` / `type`), subtype-specific fields nullable.
3. Composition (part cannot live without whole: historique, ressources of a tournée, statuts history) → **embedded array/object**.
4. Association with independent lifecycle → **reference by id**; when the other side's name/zone is displayed often → also embed a small **snapshot** `{id, nom, …}`.
5. 1–N bounded → embed; 1–N unbounded (notifications, receptions, declarations) → separate collection with reference.
6. Enumerations → strings. Coordinates → GeoJSON Point.
7. Derived values (KPIs) → computed by aggregation; optionally cached in `kpis`.

---

## 7. Business rules & state machines

### 7.1 Declaration
```
SOUMISE ──(RC validate)──► VALIDEE ──(attached to tournée)──► PLANIFIEE ──(tournée starts)──► EN_COURS ──► TERMINEE
   │                          │                                   │
   └─(RC reject)─► REJETEE    └────────── (farmer cancel) ────────┴──► ANNULEE   (only while tournée not EN_COURS)
```
- Every transition appends `{statut, date}` to `historiqueStatuts` and updates `statutActuel`.
- Illegal transition → `409 Conflict` (`InvalidStateException`).
- Farmer may **modify** (quantiteEstimee, datePrevue, type) only while `SOUMISE | VALIDEE | PLANIFIEE` and the linked tournée (if any) is not `EN_COURS`.
- `URGENTE` declarations appear first in the RC queue (sort `type` urgent first, then oldest).
- Validation/rejection creates a notification for the farmer; creation notifies the zone's RC.
- Quantity > 0; the verger must belong to the farmer.

### 7.2 Maturity report (part of F1, no alert module)
- Farmer or chef d'équipe posts `{indice, commentaire?}` for a verger.
- Effects: `verger.derniereMaturite = {indice, now}`; if `indice == OPTIMALE` and `statutRecolte == EN_PRODUCTION` → set `PRET_A_RECOLTER`; notify the zone's RC (`MATURITE_SIGNALEE`).
- Optional problem report = same endpoint with `indice` plus a free-text `probleme` field stored in the notification message only (no extra collection).

### 7.3 Tournée
- Creation by RC (zone-limited). Input: `dateDebut`, `vergerId`, `chefEquipeId`, `ressourceIds[]`, optional `declarationIds[]`.
- Checks: verger in RC's zone; chef is a `CHEF_EQUIPE` with no `tourneeEnCours`; every resource exists and is `DISPONIBLE` (**no double booking**: also reject if the resource is embedded in another `PLANIFIEE|EN_COURS` tournée); at least 1 `OUVRIER`… keep it simple: require **≥1 BENNE and ≥1 TRACTEUR**.
- In one `@Transactional`: save tournée (`PLANIFIEE`), set resources `AFFECTEE`, link declarations (`VALIDEE`→`PLANIFIEE`, set `tourneeId`), notify the farmers (`TOURNEE_PLANIFIEE`).
- `start` (chef): `PLANIFIEE → EN_COURS`, declarations → `EN_COURS`, `profil.tourneeEnCours = id`, verger → `EN_RECOLTE`.
- `progress` (chef): update `quantiteRecolteeKg`.
- `finish` (chef): `EN_COURS → TERMINEE`, `dateFin = now`, resources → `DISPONIBLE`, declarations → `TERMINEE`, `tourneeEnCours = null`, verger → `RECOLTE`, append to `verger.historique` `{date, quantiteRecolteeKg, qualite}`.
- `cancel` (RC): only `PLANIFIEE`; frees resources, declarations back to `VALIDEE`, notifies farmers (`TOURNEE_ANNULEE`).
- Update (RC) allowed only while `PLANIFIEE`; notifies farmers (`TOURNEE_MODIFIEE`).
- Farmers see tournées affecting **their** vergers (read-only); they cancel through their declaration.

### 7.4 Resources
- `BENNE` requires `capacite > 0`.
- Status changes by logistics: `DISPONIBLE ⇄ MAINTENANCE`. `AFFECTEE` is set/cleared **only** by the tournée service.
- Cannot delete a resource that is `AFFECTEE` (409).
- Calendar endpoint = tournées whose period overlaps a range, filtered by resource id/type.

### 7.5 Réception au pressoir
- By `RESPONSABLE_PRESSOIR`. Allowed only if the tournée is `EN_COURS` or `TERMINEE` and has no reception yet (unique `tourneeId`).
- `poidsTotalKg > 0` and `≤ capaciteDisponible`, otherwise 409.
- Effect: save reception; `capaciteDisponible -= poidsTotalKg` (atomic update with `MongoTemplate.findAndModify`/`$inc`, inside the transaction).
- `PUT /api/pressoir/capacite` lets the responsable set the available capacity manually.

### 7.6 KPIs (aggregation — core of F5)
All through `MongoTemplate` aggregation, filter by `periode` (month) and optional `zone`:
- **RENDEMENT** (kg/ha): `$group` by zone (or verger) `avg(rendementActuel.kgHa)` on `vergers`. (No surface field exists in the model — do not add one.)
- **DELAI_COLLECTE** (days): for finished/started tournées, `avg(tournee.dateDebut − declaration.historiqueStatuts[SOUMISE].date)`; compute with `$lookup` + `$project`/`$dateDiff` (or simple in-service computation if the pipeline gets too heavy — note it in `DECISIONS.md`).
- **TAUX_REMPLISSAGE** (%): `sum(reception.poidsTotalKg) / sum(capacité des bennes de la tournée) × 100`, capped display at 100 only if you want; keep raw otherwise (seed shows 92).
- Response shape = same as the `kpis` documents.

---

## 8. REST API contract

Base path `/api`. JSON only. IDs in path. Pagination: `?page=0&size=20` where lists can grow (declarations, notifications, tournées).

### 8.1 Auth & accounts
| Method | Path | Role | Notes |
|---|---|---|---|
| POST | `/auth/register` | public | creates AGRICULTEUR `EN_ATTENTE` + profil |
| POST | `/auth/login` | public | only `ACTIF`; returns `AuthResponse` |
| GET | `/users/me` | any auth | current user + profile summary |
| GET | `/admin/utilisateurs` | ADMIN | list, filter `?role=&statut=` |
| POST | `/admin/utilisateurs` | ADMIN | create staff account + matching profile |
| PATCH | `/admin/utilisateurs/{id}/statut` | ADMIN | `ACTIF` / `SUSPENDU` |

### 8.2 Vergers & map (F4)
| Method | Path | Role | Notes |
|---|---|---|---|
| GET | `/public/vergers` | public | light DTO: id, nom, zone, variete, coordinates, maturity indice, statutRecolte. Filters: `zone`, `variete`, `statutRecolte`, `indice` |
| GET | `/public/vergers/near?lng=&lat=&radiusKm=` | public | `$near`/`Criteria.near` on 2dsphere index |
| GET | `/vergers` | AGRI(own) / RC(zone) / ADMIN | full DTO |
| GET | `/vergers/{id}` | owner / RC zone / ADMIN | with `historique` |
| POST | `/vergers` | AGRI | `agriculteurId` taken from token, not from body |
| PUT | `/vergers/{id}` | AGRI(own) | name, zone, variete, localisation |
| DELETE | `/vergers/{id}` | AGRI(own) | refuse (409) if an open declaration exists |

### 8.3 Maturity report
| POST | `/vergers/{id}/maturite` | AGRI(own), CE | body `{indice, probleme?}` — rule 7.2 |

### 8.4 Declarations (F1)
| Method | Path | Role | Notes |
|---|---|---|---|
| POST | `/declarations` | AGRI | body `{vergerId, type, quantiteEstimee, datePrevue?}` |
| GET | `/declarations/mine` | AGRI | own, paginated, `?statut=` |
| GET | `/declarations` | RC | zone queue, `?statut=&type=`, urgent first |
| GET | `/declarations/{id}` | owner / RC zone / ADMIN | |
| PUT | `/declarations/{id}` | AGRI(own) | modify (rule 7.1) |
| POST | `/declarations/{id}/annuler` | AGRI(own) | cancel |
| POST | `/declarations/{id}/valider` | RC | → `VALIDEE` |
| POST | `/declarations/{id}/rejeter` | RC | body `{motif}` |

### 8.5 Resources (F3)
| Method | Path | Role |
|---|---|---|
| GET | `/ressources?type=&statut=` | LOG, RC, ADMIN |
| POST / PUT / DELETE | `/ressources`, `/ressources/{id}` | LOG |
| PATCH | `/ressources/{id}/statut` | LOG (`DISPONIBLE`/`MAINTENANCE` only) |
| GET | `/ressources/calendrier?from=&to=&ressourceId=&type=` | LOG, RC |

### 8.6 Tournées
| Method | Path | Role | Notes |
|---|---|---|---|
| POST | `/tournees` | RC | rule 7.3 |
| GET | `/tournees?statut=&from=&to=` | RC(zone), LOG, ADMIN | |
| GET | `/tournees/mine` | CE | own tournées |
| GET | `/tournees/for-farmer` | AGRI | tournées touching own vergers |
| GET | `/tournees/{id}` | RC, LOG, CE(own), AGRI(concerned), ADMIN | |
| PUT | `/tournees/{id}` | RC | only `PLANIFIEE` |
| POST | `/tournees/{id}/demarrer` | CE(own) | |
| PATCH | `/tournees/{id}/avancement` | CE(own) | body `{quantiteRecolteeKg}` |
| POST | `/tournees/{id}/terminer` | CE(own) | |
| POST | `/tournees/{id}/annuler` | RC | only `PLANIFIEE` |

### 8.7 Pressoir
| POST | `/pressoir/receptions` | PRE | body `{tourneeId, poidsTotalKg, qualite}` |
| GET | `/pressoir/receptions` | PRE, RC, ADMIN | `?from=&to=` |
| GET | `/pressoir/capacite` | PRE, RC | current available capacity |
| PUT | `/pressoir/capacite` | PRE | body `{capaciteDisponible}` |

### 8.8 KPIs (F5)
| GET | `/kpis?periode=YYYY-MM&type=&zone=` | RC, PRE, ADMIN | aggregation result |
| GET | `/kpis/summary?periode=` | RC, PRE, ADMIN | the 3 KPIs per zone in one call |

### 8.9 Notifications
| GET | `/notifications?lue=` | any auth (own only) | paginated |
| PATCH | `/notifications/{id}/lue` | owner | |
| POST | `/notifications/lire-tout` | owner | |

(“Real time” = the client polls `/notifications`. No WebSocket.)

### 8.10 Error format (all errors, via `GlobalExceptionHandler`)
```json
{ "timestamp": "...", "status": 409, "error": "CONFLICT", "message": "Resource BENNE_1 already assigned", "path": "/api/tournees" }
```
Mapping: validation → 400 (with `fieldErrors`), not found → 404 (`ResourceNotFoundException`), duplicate/illegal state → 409 (`ConflictException`, `InvalidStateException`), forbidden → 403, unauthenticated → 401, bad credentials → 401, unexpected → 500 (log stack trace, return generic message).

---

## 9. Testing strategy (small, per step)

- **Service tests:** JUnit 5 + Mockito, no database. Test the rules of section 7 (transitions, ownership, conflicts).
- **Controller tests:** `MockMvc` (web slice or standalone) with a mocked service. Check status codes, validation errors, 401/403.
- **Repository / aggregation tests:** a few tests against the **local** Mongo from Docker Compose using the separate database `oliveconnect_test` (never Atlas — see section 2b; drop collections in `@BeforeEach` only after the guard passes). Mark them so they are easy to run: `*RepositoryIT`/`*AggregationIT` or a JUnit `@Tag("mongo")`. If Docker is unavailable, these may be skipped, but service/controller tests must always run offline.
- **Per step minimum:** 1 happy path + 1 failure/alternative scenario per new rule. Keep each test class short.
- Test names: `method_condition_expectedResult`.
- Provide `requests.http` (IntelliJ/VS Code REST client) at repo root with a nominal scenario: register → admin activates → login → create verger → declare → validate → create tournée → start → finish → reception → KPIs. Update it as endpoints appear.

---

## 10. Seed data (provided JSON files)

Files in `oliveconnect_db_*.json` are MongoDB Extended JSON arrays (`{"$date": ...}`). They are **already placed** in `src/main/resources/seed/` as `utilisateurs.json`, `vergers.json`, etc. (collection name = file name). Do not modify them; fixes are applied by the seeder in code. They define the reference scenario: farmer `AGRI_001` (user `USR_AGRI_01`) owns `V1` (ready to harvest) and `V2` (in production); declaration `D1` (urgent, validated); tournée `T1` (planned, chef `USR_CE_01`, `BENNE_1` + `TRACTEUR_1`); reception `REC_1` (1200 kg); 3 KPIs for `V1`; pressoir capacity 5000.

### Known inconsistencies in the seed — handle exactly like this
| Issue | Decision |
|---|---|
| Users have no `role` | Seeder maps: `USR_AGRI_01`→AGRICULTEUR, `USR_RC_01`→RESPONSABLE_COLLECTE, `USR_LOG_01`→RESPONSABLE_LOGISTIQUE, `USR_CE_01`→CHEF_EQUIPE, `USR_PRE_01`→RESPONSABLE_PRESSOIR, `USR_ADMIN_01`→ADMINISTRATEUR |
| Password hashes `h1…h6` are not BCrypt | Seeder replaces each with BCrypt of `Password123!` (dev only, documented in README) |
| `qualite` is `EXTRA/MOYENNE` in vergers but `EXTRA_VIRGIN` in receptions | Two enums (`QualiteOlive`, `QualiteReception`) |
| Tournée stores user ids in `chefEquipe.id` while profile id is `RESP_CE_01` | Tournée always uses **utilisateur ids** |
| Dates are in 2023 | Keep; only the dashboard `periode` filter must accept `2023-11` |
| `D1` is `VALIDEE` but not linked to `T1` | Leave it; creating/linking happens through the API in tests |
| `utilisateurs` ids are strings, entity ids default to ObjectId | `@Id String` handles both |

Seeder rules: `@Profile("seed")` `CommandLineRunner`; only inserts a collection if it is **empty**; uses `BsonArray.parse(...)` + `MongoTemplate.getCollection(name).insertMany(...)` so `$date` and `_id` are preserved; applies the fixes above for `utilisateurs`.

---

## 11. Step-by-step plan (one commit per step, tests included)

Tick each step in `PROGRESS.md` with commit hash. Do not start step N+1 before step N is committed.

**Step 0 — Baseline & tracking**
- Verify git repo (`git init` if needed) and complete `.gitignore` (`target/`, `.env`, `.env.*` except `.env.example`, IDE files).
- These files are **already provided** in the repo by the user — verify they exist and keep them, do not recreate: `OLIVECONNECT_AGENT_SPEC.md`, `AGENTS.md`, `.agent/rules/oliveconnect.md`, `PROGRESS.md`, `docs/DECISIONS.md`, `docs/Projet_OliveConnect_ING_INFO.pdf`, `requests.http`, `.env.example`, `src/main/resources/seed/*.json`. Commit them in this step.
- Fix the trailing `\` in `application.properties` and switch `spring.mongodb.uri` to `${MONGODB_URI:<local default>}` (section 2b). Add `.env.example` (placeholders only) and make sure `.env` is in `.gitignore`.
- Add `src/test/resources/application.properties` (test DB `oliveconnect_test` from `MONGODB_TEST_URI` with local default, dummy `jwt.secret` ≥ 32 chars) and the Atlas safety guard for Mongo-tagged tests (section 2b rule 4).
- README stub: how to get the Atlas URI from the group owner and export `MONGODB_URI` / `JWT_SECRET`.
- Test: context loads; `GET /api/health` works; the guard rejects an Atlas-looking URI.
- Commit: `chore: baseline, progress tracking, atlas-ready mongo config`

**Step 1 — Exceptions**
- `ApiError`, `ResourceNotFoundException`, `ConflictException`, `InvalidStateException`, `ForbiddenException`, `GlobalExceptionHandler`. Replace the `RuntimeException` in `AuthService` (duplicate email → 409).
- Tests: duplicate email → 409; validation error → 400 with field errors.
- Commit: `feat(exception): global error handling`

**Step 2 — JWT filter & method security**
- `JwtAuthFilter` (+ register before `UsernamePasswordAuthenticationFilter`), 401/403 JSON handlers, `@EnableMethodSecurity`, keep public routes (section 5.3). Add `GET /api/users/me`.
- Tests: no token → 401; invalid token → 401; valid token → 200; wrong role → 403 (use a tiny test-only secured endpoint or `/admin/**` once added).
- Commit: `feat(security): jwt request filter and role-based access`

**Step 3 — User model alignment & admin accounts**
- Add enums `Role`, `StatutCompte`; update `Utilisateur` (`motDePasseHash`, `statutCompte`, `role` enum). Harden register (5.4), login (5.5). Admin endpoints (8.1). Create profile documents + `ProfilAgriculteur`, `ProfilResponsable`, `Administrateur` entities and repositories; `CurrentUserService`.
- Tests: register creates AGRICULTEUR `EN_ATTENTE` even if body asks ADMIN; login blocked until `ACTIF`; admin can activate; non-admin → 403.
- Commit: `feat(user): roles, account status, profiles, admin management`

**Step 4 — Seed loader**
- Copy JSON files to `resources/seed`, implement the `seed` profile seeder with the fixes of section 10. Create all remaining entity classes + repositories + indexes now (sections 6.1/6.3) **as empty-shell entities only** so the seed loads and indexes are created.
- Tests: with seed profile, collections are populated, `V1` found, `USR_AGRI_01` can log in with the dev password, 2dsphere index exists.
- Commit: `feat(seed): load reference data and declare indexes`

**Step 5 — Vergers & map (F4)**
- Entity/DTO/mapper/service/controller for 8.2 incl. public map and near-search; ownership checks.
- Tests: farmer sees only own vergers; another farmer → 403; public list needs no token and exposes no private fields; `near` returns V1 for Sfax coordinates.
- Commit: `feat(verger): crud, ownership and public map endpoints`

**Step 6 — Declarations (F1)**
- 8.4 + state machine 7.1 + notification creation (add minimal `Notification` entity/repo/service now; endpoints for notifications come in step 7).
- Tests: valid transitions; `REJETEE → VALIDEE` rejected (409); farmer cannot declare on another's verger; modify after `EN_COURS` refused; urgent sorted first.
- Commit: `feat(declaration): lifecycle, validation and history`

**Step 7 — Maturity report & notifications**
- 8.3 + 7.2 and 8.9.
- Tests: `OPTIMALE` flips `EN_PRODUCTION → PRET_A_RECOLTER` and notifies RC; user reads only own notifications.
- Commit: `feat(maturity): maturity report and notifications`

**Step 8 — Resources (F3)**
- 8.5 + 7.4 (calendar can return empty until step 9 data exists).
- Tests: benne without capacity → 400; delete `AFFECTEE` → 409; only logistics can write.
- Commit: `feat(resource): resource management`

**Step 9 — Tournées**
- `MongoConfig` with `MongoTransactionManager`; 8.6 + 7.3; calendar endpoint now uses tournées.
- Tests: creation fails when a resource is already assigned; success marks resources `AFFECTEE` and declarations `PLANIFIEE`; finish frees resources; cancel only when `PLANIFIEE`; chef cannot act on another's tournée.
- Commit: `feat(tournee): planning, execution and resource allocation`

**Step 10 — Pressoir receptions**
- 8.7 + 7.5.
- Tests: reception reduces capacity; weight above capacity → 409; second reception for the same tournée → 409.
- Commit: `feat(pressoir): receptions and capacity`

**Step 11 — KPIs / dashboard (F5)**
- 8.8 + 7.6 with `MongoTemplate` aggregations.
- Tests (Mongo-tagged): with seed data, `2023-11` returns rendement 850.5 for V1/Sfax Nord; empty period returns empty list, not an error.
- Commit: `feat(kpi): aggregation-based dashboard indicators`

**Step 12 — Optional KPI cache**
- Only if time: persist computed KPIs in `kpis` (upsert by deterministic `_id`). Skip otherwise and note it.
- Commit: `feat(kpi): cache computed indicators`

**Step 13 — Simulated external import**
- Two simple loaders from files in `resources/import/` (`referentiels.json`: vergers/ressources; `dynamique.json`: maturity levels + pressoir capacity), triggered by `@Scheduled` (configurable, disabled by default in tests) **and** by `POST /api/admin/import` (ADMIN). Conformity check = bean validation on each item; invalid items are skipped and logged.
- Tests: valid item imported, invalid item skipped, endpoint admin-only.
- Commit: `feat(import): simulated external data import`

**Step 14 — Wrap-up**
- Final pass: `./mvnw clean test` green; README (run Mongo with compose, env vars, seed profile, dev password, run tests, API list); finish `requests.http`; `docs/DECISIONS.md` complete; `docs/REPORT_NOTES.md` with: embed/reference table (6.2), index table (6.3), transformation rules (6.4), persistence API justification, list of tests. No dead code, no TODOs left.
- Commit: `docs: readme, report notes and final cleanup`

---

## 12. Definition of done (per step)

- [ ] Code follows the layering of section 3; DTOs only at the boundary.
- [ ] Endpoint is protected exactly as in the matrix (401/403 verified by a test).
- [ ] Rule violations return the error format of 8.10.
- [ ] New tests green + whole suite green.
- [ ] `PROGRESS.md` ticked with the commit hash; `git status` clean.

## 13. Do-not list

- Do not add: WebSocket/SSE, Kafka/RabbitMQ, Redis, Elasticsearch, GraphQL, MapStruct, Swagger/OpenAPI, Flyway-like migration tools, microservices, or new collections beyond section 6.
- Do not add a `superficie` field, an `alertes` collection, or an `ArretTournee`/multi-orchard tournée.
- Do not change the Docker Compose Mongo setup, the port `8092`, or the Spring Boot version.
- Do not write or commit any connection string, password or token (not even in docs, tests or `.env.example`). Do not run tests, seeders with deletes, or experiments against the shared Atlas database.
- Do not work on frontend, Nginx, Dockerizing the API, deployment, monitoring or backups (hosting phase comes later).
- Do not skip tests or commits "to go faster".
