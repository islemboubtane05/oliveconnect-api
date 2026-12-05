# OliveConnect — System Architecture

## 1. High-Level Topology

```text
Browser (http://localhost:3080)
   │
   ▼
[frontend: Nginx (port 3080 → 80)]
   ├── Serves static multi-page HTML/CSS/JS + Leaflet map
   └── Proxies /api/* ──► [api: Spring Boot 4.1.3 (port 8092)]
                              │
                              ▼
                          [mongodb: MongoDB 9.0 (port 27018 → 27017, replica set rs0)]
```

- **Backend**: Java 17, Spring Boot `4.1.3`, Spring Security (stateless JWT with `jjwt 0.11.5`), Spring Data MongoDB, Bean Validation, Lombok.
- **Database**: MongoDB `9.0` configured as replica set `rs0` (required for `@Transactional` multi-document operations via `MongoTransactionManager`).
- **Frontend**: Multi-page HTML/CSS/JS application served by Nginx (`frontend/`), with role-based navigation and Leaflet for the interactive Sfax orchard map.

---

## 2. Backend Layering & Security Flow

Every request follows a strict layered architecture:

```text
HTTP Request
  └─► JwtAuthFilter (OncePerRequestFilter)
        ├─ Extracts Bearer JWT → validates via JwtService → populates SecurityContext
        └─ Invalid/missing token on protected route → RestAuthenticationEntryPoint (401 JSON)
  └─► Controller (@PreAuthorize role check + @Valid DTO validation)
        └─ Wrong role → RestAccessDeniedHandler (403 JSON)
  └─► Service (business rules, state machines, ownership checks via CurrentUserService)
  └─► Repository / MongoTemplate (CRUD, derived queries, $nearSphere, aggregations, transactions)
  └─► GlobalExceptionHandler (@RestControllerAdvice → unified ApiError JSON)
```

### Actors & Roles (`Role`)
| Role | Access Scope |
|---|---|
| Public (Visiteur) | `GET /api/health`, `GET /api/public/vergers/**`, `POST /api/auth/**` |
| `AGRICULTEUR` | Own orchards, maturity reporting, own declarations, read-only own tournées, own notifications |
| `RESPONSABLE_COLLECTE` | Zone orchards, zone declarations queue (urgent first), tournées planning/update/cancel, KPIs |
| `CHEF_EQUIPE` | Assigned tournées (start, progress, finish), maturity reporting, own notifications |
| `RESPONSABLE_LOGISTIQUE` | Resources CRUD, status (`DISPONIBLE`/`MAINTENANCE`), resource calendar, read tournées |
| `RESPONSABLE_PRESSOIR` | Pressoir capacity management, reception recording, KPIs |
| `ADMINISTRATEUR` | User management (list, create staff, activate/suspend), external import trigger, KPI cache |

---

## 3. Business State Machines

### Declaration (`StatutDeclaration`)
```text
SOUMISE ──(RC validate)──► VALIDEE ──(linked to tournée)──► PLANIFIEE ──(tournée starts)──► EN_COURS ──► TERMINEE
   │                          │                                  │
   └─(RC reject)─► REJETEE    └──────────(farmer cancel)─────────┴──► ANNULEE (only while tournée not EN_COURS)
```

### Tournée (`StatutTournee`)
- `PLANIFIEE` → `EN_COURS` (Chef starts: marks declarations `EN_COURS`, orchard `EN_RECOLTE`, `profil.tourneeEnCours`)
- `EN_COURS` → `TERMINEE` (Chef finishes: frees resources to `DISPONIBLE`, marks declarations `TERMINEE`, orchard `RECOLTE`, appends `historique`)
- `PLANIFIEE` → `ANNULEE` (RC cancels: frees resources, reverts declarations to `VALIDEE`, notifies farmers)

---

## 4. MongoDB NoSQL Design

### Embed vs. Reference
| Relationship | Strategy | Reason |
|---|---|---|
| `verger` → `historique`, `derniereMaturite`, `rendementActuel` | **Embed** | Always read with orchard; bounded size |
| `declaration` → `verger`/`agriculteur` snapshot, `historiqueStatuts` | **Embed** | Queue views need no join; status history belongs to declaration |
| `tournee` → `ressources`, `vergerConcerne`, `chefEquipe` | **Embed + IDs** | Plan stays readable if resource changes; IDs enable indexed queries |
| `verger` → `agriculteur` | **Reference** (`agriculteurId`) | Multiple orchards per farmer |
| `profils` / `administrateurs` → `utilisateur` | **Reference** (`utilisateurId`) | Separates auth credentials from role profile |
| `reception` → `tournee` | **Reference** (`tourneeId`) | Independent press-side lifecycle |
| `notification` → `destinataire` | **Reference** (`destinataireId`) | Unbounded growth, queried per user |

### Key Indexes
- `utilisateurs`: `email` (unique)
- `profils_agriculteurs`, `profils_responsables`, `administrateurs`: `utilisateurId` (unique); `profils_responsables` also `(role, zoneAffectee)`
- `vergers`: `localisation` (`2dsphere`), `agriculteurId`, `(zone, statutRecolte)`, `variete`
- `declarations_collecte`: `(agriculteur.id, statutActuel)`, `(verger.zone, statutActuel)`, `verger.id`, `tourneeId`
- `ressources`: `(type, statut)`, `gestionnaireId`
- `tournees`: `(statut, dateDebut)`, `chefEquipeId`, `vergerConcerne.id`, `ressources.ressourceId`
- `receptions_pressoir`: `tourneeId` (unique), `dateReception`
- `kpis`: `(periode, typeKPI, zone)`
- `notifications`: `(destinataireId, lue, dateCreation desc)`
