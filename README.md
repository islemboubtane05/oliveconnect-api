# OliveConnect

Olive-collection cooperative platform connecting farmers, logistics/collection managers, press teams, and administrators (**Angular 19 + Spring Boot 3.4 / Java 17 + MongoDB 7.0**).

- **Architecture & Diagrams:** [ARCHITECTURE.md](ARCHITECTURE.md)
- **Manual Setup Guide:** [SETUP.md](SETUP.md)
- **Sample Data Setup:** [SETUP_DATA.md](SETUP_DATA.md)

---

## 1. Prerequisites

- **Docker** and **Docker Compose** (no local Java, Maven, Node.js, or MongoDB installation required).

---

## 2. Clone & Configure

```bash
git clone https://github.com/islemboubtane05/oliveconnect-api.git oliveconnect
cd oliveconnect
cp .env.example .env
```
*(Windows PowerShell: `Copy-Item .env.example .env`)*

Edit `.env` and set strong values for:
- `JWT_SECRET` (at least 32 characters)
- `ADMIN_EMAIL`, `ADMIN_PASSWORD`, `ADMIN_NAME` (used once on startup to create the initial active `ADMINISTRATEUR` account if it does not already exist)

Keep `MONGODB_URI=mongodb://mongo:27017/oliveconnect_db?replicaSet=rs0` so the backend connects to the containerized MongoDB replica set.

---

## 3. Run with Docker Compose

```bash
docker compose up -d --build --wait
```

Check container health:
```bash
docker compose ps
```

Open in your browser:
- **Frontend (Angular via Nginx):** http://localhost:3080
- **Backend Swagger UI:** http://localhost:8092/swagger-ui.html
- **Backend Health Check:** http://localhost:8092/actuator/health

Stop the stack:
```bash
docker compose down
```
*(To also wipe the Docker MongoDB volume: `docker compose down -v`.)*

---

## 4. First Login & Role Workflow

1. Log in at **http://localhost:3080/auth/login** using the `ADMIN_EMAIL` and `ADMIN_PASSWORD` configured in `.env`.
2. Register additional users at **http://localhost:3080/auth/register** (`AGRICULTEUR`, `RESPONSABLE_COLLECTE`, `RESPONSABLE_LOGISTIQUE`, `CHEF_EQUIPE`, `RESPONSABLE_PRESSOIR`) and activate them in `/admin`.
3. Create orchards (`/vergers`), submit & validate harvest declarations (`/declarations`), add logistics resources (`/resources`), plan transactional collection tours (`/tours`), record press receptions, and recompute/export KPIs (`/dashboard`).
