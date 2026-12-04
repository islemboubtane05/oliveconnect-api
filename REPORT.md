# OliveConnect API — Progress Report

## Overview
- **Stack**: Java 17, Spring Boot `4.1.3`, Spring Data MongoDB, Spring Security, Lombok, Bean Validation, JJWT `0.11.5`.
- **Server Port**: `8092` (`spring.application.name=oliveconnect-platform`).

---

## Completed Work

### 1. Project & Infrastructure Setup (`516b869`)
- Initialized Maven Spring Boot project (`pom.xml`, Maven wrapper `mvnw` / `mvnw.cmd`).
- Configured Docker Compose (`docker-compose.yml`) with:
  - `mongodb` (`mongo:9.0`) mapped to host port `27018:27017` with persistent volume `mongo-data` and replica set `rs0` enabled (`--replSet rs0 --bind_ip_all`) for multi-document transactions.
  - `mongo-init-replica` one-shot container to initialize the `rs0` replica set.
- Added a health check endpoint (`HealthCheckController`):
  - `GET /api/health` → returns `"OliveConnect API is running perfectly on port 8092!"`.

### 2. MongoDB & JWT Authentication (`6d2cf61`)
- **Database Configuration** (`application.properties`):
  - Connected to `mongodb://localhost:27018/oliveconnect_db?directConnection=true` with `auto-index-creation=true`.
  - Configured `jwt.secret` (via `${JWT_SECRET}` env var) and `jwt.expiration` (`86400000` ms / 24h).
- **User Domain & Persistence**:
  - `Utilisateur` document (`utilisateurs` collection) with `id`, unique indexed `email`, BCrypt-hashed `motDePasse`, `nomComplet`, and `role`.
  - `UtilisateurRepository` extending `MongoRepository<Utilisateur, String>` with `findByEmail(String email)`.
- **Security & JWT**:
  - `JwtService` for HS256 token generation (embedding `role` claim and `email` subject), claim extraction, and token validation.
  - `SecurityConfig` configuring stateless sessions (`SessionCreationPolicy.STATELESS`), `BCryptPasswordEncoder`, `DaoAuthenticationProvider` backed by `UtilisateurRepository`, `AuthenticationManager`, CSRF disabled, and public access to `/api/auth/**` and `/api/health`.
- **Auth Endpoints & DTOs**:
  - `AuthController` (`/api/auth`):
    - `POST /api/auth/register` (`RegisterRequest` with `@Valid` checks) → checks duplicate email, hashes password, saves user.
    - `POST /api/auth/login` (`LoginRequest` with `@Valid` checks) → authenticates credentials and returns `AuthResponse` (`token`, `role`, `nomComplet`).
  - `AuthService` implementing registration and login logic.

---

## Current Gaps / Next Steps
- **JWT Request Filter**: No `OncePerRequestFilter` is registered yet in `SecurityConfig` to validate incoming `Bearer` tokens on protected endpoints.
- **Exception Handling**: Duplicate email throws a generic `RuntimeException`; a global `@RestControllerAdvice` handler is not yet implemented.
- **Tests**: Only the default `PlatformApplicationTests` exists; unit/integration tests for auth and controllers are not yet written.
- **Application Properties Typo**: Line 9 of `src/main/resources/application.properties` has a trailing backslash (`\`) at the end of `spring.mongodb.uri`.
