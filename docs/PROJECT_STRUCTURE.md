# OliveConnect — Project Structure

## 1. Root Directory
| Path | Purpose |
|---|---|
| `src/` | Spring Boot Java backend source, resources, seed/import JSONs, and tests |
| `frontend/` | Multi-page HTML/CSS/JS frontend + Nginx container config |
| `docs/` | Team documentation (architecture, structure, testing runbook) |
| `Dockerfile` | Multi-stage Maven build (`eclipse-temurin:21-jdk-alpine` → `21-jre-alpine`) for the API |
| `docker-compose.yml` | Orchestrates `mongodb` (`27018`), `mongo-init-replica`, `api` (`8092`), and `frontend` (`3080`) |
| `.dockerignore` | Excludes `target/`, `.git/`, `.env`, `frontend/`, and `docs/` from API Docker builds |
| `pom.xml` | Maven dependencies (Spring Boot `4.1.3`, MongoDB, Security, Validation, Lombok, JJWT `0.11.5`) |
| `mvnw` / `mvnw.cmd` | Maven wrapper scripts (no global Maven install required) |
| `.env.example` / `.env` | Environment variable template and local git-ignored secrets (`MONGODB_URI`, `JWT_SECRET`) |
| `requests.http` | Ready-to-run HTTP scenario file for IntelliJ / VS Code REST Client |
| `README.md` | Quick-start project overview |

---

## 2. Backend (`src/main/java/com/oliveconnect/platform/`)

| Package | Responsibility & Key Classes |
|---|---|
| `config/` | `SecurityConfig` (stateless JWT chain, CORS, `@EnableMethodSecurity`), `MongoConfig` (`MongoTransactionManager`), `SeedDataLoader` (`@Profile("seed")` startup loader) |
| `security/` | `JwtService` (HS256 token generation/validation), `JwtAuthFilter` (`OncePerRequestFilter`), `CurrentUserService` (resolves logged-in user & profile IDs), `RestAuthenticationEntryPoint` (401 JSON), `RestAccessDeniedHandler` (403 JSON) |
| `controller/` | REST endpoints under `/api/**`: `HealthCheckController`, `AuthController`, `UserController`, `AdminUtilisateurController`, `AdminImportController`, `PublicVergerController`, `VergerController`, `DeclarationController`, `NotificationController`, `RessourceController`, `TourneeController`, `PressoirController`, `KpiController` |
| `service/` | Business logic, state machines, ownership guards, transactions, and aggregations: `AuthService`, `AdminUtilisateurService`, `VergerService`, `DeclarationService`, `NotificationService`, `RessourceService`, `TourneeService`, `PressoirService`, `KpiService`, `ExternalImportService` |
| `repository/` | Spring Data `MongoRepository` interfaces for all 11 collections |
| `model/` & `entity/` | MongoDB `@Document` classes (`Utilisateur` in `model/`; `ProfilAgriculteur`, `ProfilResponsable`, `Administrateur`, `Verger`, `DeclarationCollecte`, `Ressource`, `Tournee`, `ReceptionPressoir`, `Kpi`, `Notification` in `entity/`) |
| `entity/enums/` | Domain enums (`Role`, `StatutCompte`, `StatutRecolte`, `IndiceMaturite`, `QualiteOlive`, `TypeDeclaration`, `StatutDeclaration`, `TypeRessource`, `StatutRessource`, `StatutTournee`, `QualiteReception`, `TypeKPI`, `TypeNotification`) |
| `dto/` | Request & response DTOs (`dto/request/`, `dto/response/`, plus auth DTOs) |
| `mapper/` | Static DTO ↔ Entity mappers (`VergerMapper`, `DeclarationMapper`, `RessourceMapper`, `TourneeMapper`) |
| `exception/` | `ApiError`, `GlobalExceptionHandler` (`@RestControllerAdvice`), `ResourceNotFoundException`, `ConflictException`, `InvalidStateException`, `ForbiddenException` |

---

## 3. Resources (`src/main/resources/`)
| Path | Purpose |
|---|---|
| `application.properties` | Port `8092`, `${MONGODB_URI}` with local Docker fallback, `auto-index-creation=true`, JWT settings |
| `seed/*.json` | MongoDB Extended JSON reference dataset loaded when `seed` profile is active on empty collections |
| `import/referentiels.json` | Simulated external reference feed (orchards & resources) |
| `import/dynamique.json` | Simulated external dynamic feed (maturity indices & pressoir capacity) |

---

## 4. Tests (`src/test/`)
| Path | Purpose |
|---|---|
| `src/test/resources/application.properties` | Offline test config (`oliveconnect_test`, `auto-index-creation=false`, `oliveconnect.import.scheduled=false`, dummy `jwt.secret`) |
| `support/MongoTestBase.java` | `@Tag("mongo")` base class with Atlas safety guard (aborts if URI contains `mongodb.net` or DB ≠ `oliveconnect_test`) |
| `*Test.java` | Offline unit & `MockMvc` tests (run with `.\mvnw.cmd clean test`, no DB needed) |
| `*IT.java` | MongoDB integration tests (`SeedDataLoaderIT`, `KpiAggregationIT`) run against local Docker Mongo (`.\mvnw.cmd test "-Dtest=*IT"`) |

---

## 5. Frontend (`frontend/`)
| File | Purpose |
|---|---|
| `css/style.css` | Shared responsive layout, OliveConnect theme, tables, forms, badges |
| `js/api.js` | `apiFetch()` wrapper, auto-detects `/api` vs `localhost:8092/api`, handles 401 & `ApiError` |
| `js/auth.js` | JWT token storage (`localStorage`), `requireAuth()`, `logout()` |
| `js/nav.js` | Role-aware sidebar menu generator |
| `index.html` | Public interactive Leaflet map (F4) with attribute filters & `$nearSphere` radius search |
| `login.html` | Login, farmer registration, and 1-click demo account fillers |
| `vergers.html` | Orchard CRUD (farmer) & maturity reporting (farmer / chef d'équipe) |
| `declarations.html` | Harvest declaration submission/cancellation (farmer) & validation/rejection (RC) |
| `tournees.html` | Tournée planning/cancel (RC), execution/progress/finish (chef), read views (farmer/logistics) |
| `ressources.html` | Resource CRUD & `DISPONIBLE`/`MAINTENANCE` toggle (logistics) |
| `pressoir.html` | Live capacity gauge, capacity update, and reception recording (pressoir) |
| `kpis.html` | F5 KPI dashboard (`RENDEMENT`, `DELAI_COLLECTE`, `TAUX_REMPLISSAGE`) & admin cache |
| `admin.html` | User activation/suspension, staff creation, and external import trigger |
| `notifications.html` | User notification inbox & read actions |
| `nginx.conf` / `Dockerfile` | Nginx static server + `/api/` reverse proxy to `http://api:8092/api/` |
