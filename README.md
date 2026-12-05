# OliveConnect API

Spring Boot `4.1.3` + MongoDB backend for the OliveConnect cooperative olive-oil platform (Sfax region), running on port `8092`.

## Quick Start

### 1. Environment Variables
Copy `.env.example` to `.env` (git-ignored, never commit `.env`) and export `MONGODB_URI` and `JWT_SECRET` in your shell or IntelliJ Run Configuration:

```bash
export MONGODB_URI="mongodb+srv://<db_user>:<db_password>@..."
export JWT_SECRET="<random-base64-secret-at-least-32-bytes>"
```

- **Shared Atlas DB (`oliveconnect_db`)**: Request the `readWrite` connection string and IP allowlist access from the group owner.
- **Local Docker Mongo fallback**: If `MONGODB_URI` is unset, the app falls back to `mongodb://localhost:27018/oliveconnect_db?directConnection=true`. Start local MongoDB (replica set `rs0`) with:
  ```bash
  docker compose up -d
  ```

### 1b. Run Full Stack with Docker (MongoDB + API + Frontend)
```powershell
docker compose up --build -d
```
- **Frontend**: `http://localhost:3080`
- **API**: `http://localhost:8092`
- **MongoDB**: `localhost:27018`

### 2. Seeding Reference Data (`seed` profile)
Run once with the `seed` profile to populate empty collections from `src/main/resources/seed/*.json`:
```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=seed
```
- Seeded accounts use dev password: `Password123!` (`USR_AGRI_01`, `USR_RC_01`, `USR_LOG_01`, `USR_CE_01`, `USR_PRE_01`, `USR_ADMIN_01`).
- Re-running the seeder is safe: non-empty collections are skipped.

### 3. Running Tests
Offline unit and MockMvc tests run without any database:
```bash
./mvnw clean test
```
Mongo-tagged integration tests (`*IT.java`, `@Tag("mongo")`) target `oliveconnect_test` via `MONGODB_TEST_URI` (local Docker Mongo) and refuse any `mongodb.net` URI.

## API Overview (`/api`)
- **Health**: `GET /api/health`
- **Auth & Users**: `POST /api/auth/register`, `POST /api/auth/login`, `GET /api/users/me`
- **Admin**: `GET/POST /api/admin/utilisateurs`, `PATCH /api/admin/utilisateurs/{id}/statut`, `POST /api/admin/import`
- **Public Map (F4)**: `GET /api/public/vergers`, `GET /api/public/vergers/near`
- **Vergers & Maturity (F1/F4)**: `GET/POST /api/vergers`, `GET/PUT/DELETE /api/vergers/{id}`, `POST /api/vergers/{id}/maturite`
- **Declarations (F1)**: `POST /api/declarations`, `GET /api/declarations/mine`, `GET /api/declarations`, `GET/PUT /api/declarations/{id}`, `POST /api/declarations/{id}/annuler|valider|rejeter`
- **Notifications**: `GET /api/notifications`, `PATCH /api/notifications/{id}/lue`, `POST /api/notifications/lire-tout`
- **Resources (F3)**: `GET/POST /api/ressources`, `PUT/DELETE /api/ressources/{id}`, `PATCH /api/ressources/{id}/statut`, `GET /api/ressources/calendrier`
- **Tournées**: `POST/GET /api/tournees`, `GET /api/tournees/mine|for-farmer|{id}`, `PUT /api/tournees/{id}`, `POST /api/tournees/{id}/demarrer|terminer|annuler`, `PATCH /api/tournees/{id}/avancement`
- **Pressoir**: `POST/GET /api/pressoir/receptions`, `GET/PUT /api/pressoir/capacite`
- **KPIs (F5)**: `GET /api/kpis`, `GET /api/kpis/summary`, `POST /api/kpis/cache`
