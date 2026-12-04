# OliveConnect API

Spring Boot + MongoDB backend for the OliveConnect cooperative olive-oil platform (port `8092`).

## Environment Configuration

The application reads `MONGODB_URI` and `JWT_SECRET` from environment variables:

- **MongoDB Atlas (shared runtime DB):** Ask the group owner for the `oliveconnect_db` connection string (`readWrite` user) and IP allowlist access.
- **Local fallback:** If `MONGODB_URI` is not set, the app falls back to local Docker MongoDB (`mongodb://localhost:27018/oliveconnect_db?directConnection=true`). Start it with:
  ```bash
  docker compose up -d
  ```

Copy `.env.example` to `.env` (never commit `.env`) and export the variables in your shell or IntelliJ Run Configuration:

```bash
export MONGODB_URI="mongodb+srv://<db_user>:<db_password>@..."
export JWT_SECRET="<random-base64-secret-at-least-32-bytes>"
```

## Running Tests

Tests never touch Atlas; they use `oliveconnect_test` via `MONGODB_TEST_URI` (local default) and include an Atlas safety guard.

```bash
./mvnw test
```
