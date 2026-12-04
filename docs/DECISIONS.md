# Decisions log

One line per decision taken when the spec was ambiguous: `date — decision — reason`.

- 2026-12-04 — Shared dev database on MongoDB Atlas (M0), local Docker Mongo only for tests — group access without Docker.
- 2026-12-04 — F2 (separate alert module) out of scope; maturity reporting kept inside F1.
- 2026-12-04 — Kept `Utilisateur` in `com.oliveconnect.platform.model` and new domain entities in `entity/` — avoids breaking existing Step 0/1 references.
- 2026-12-04 — `DELAI_COLLECTE` and `TAUX_REMPLISSAGE` computed in-service from `MongoTemplate` queries while `RENDEMENT` uses `MongoTemplate.aggregate` — simpler than multi-collection `$lookup` pipelines on nested arrays.
- 2026-12-05 — Disabled `auto-index-creation` and `oliveconnect.import.scheduled` in `src/test/resources/application.properties` — keeps offline unit/MockMvc tests independent of Docker.
