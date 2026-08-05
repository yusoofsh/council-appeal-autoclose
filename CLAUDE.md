# CLAUDE.md – Council Appeal Auto-Close Build Skill

Purpose: make the next AI (or next session) build this exact system reliably.

---

## Project context

Spring Boot 3.2.1 · Java 21 · Maven · React 18 + Vite
Two **separate H2 in-memory databases** (`internet_db` and `intranet_db`), not two tables.

---

## Rules the AI must follow

1. **Never collapse the databases**. Keep two `DataSource` beans, two `LocalContainerEntityManagerFactoryBean`s, two `@EnableJpaRepositories` blocks with disjoint base packages. Use `@Primary` on the internet config.
2. **Entities live in their own packages**:
   - `com.council.appeal.internet.entity` → `internet_db`
   - `com.council.appeal.intranet.entity` → `intranet_db`
   A single entity package makes Hibernate scan both into both persistence units.
3. **Idempotence is structural**: `intranet_appeals.id` **is** `appeals.id`. The sync job checks `existsById` — no application-level dedup logic needed.
4. **Auto-close is dual-condition**: `status = AWAITING_CUSTOMER` **AND** `respondedAt < now - 7 days`. The status filter protects `OPEN` and already-`CLOSED` rows. The timestamp filter protects appeals still inside the window.
5. **Scheduled jobs use cron**, not `fixedDelay`. `fixedDelay` drifts.
5. **No Lombok**. JDK 26+ breaks it (`TypeTag :: UNKNOWN`). Entities use hand-written builders and accessors. Do not re-add Lombok.
6. **DDL generation is manual**: add `hibernate.hbm2ddl.auto=create-drop` to each EMF's properties map. Spring's global `spring.jpa.hibernate.ddl-auto` is ignored when you define custom `EntityManagerFactoryBean`s.
7. **Seed data has a purpose**: 
   - 2 appeals left in `internet_db` only (sync job work)
   - 1 `OPEN` (survives auto-close)
   - 1 `AWAITING_CUSTOMER` at 8 days (must close)
   - 1 `AWAITING_CUSTOMER` at 6 days (must NOT close — boundary proof)
   - 1 `CLOSED` (must not be re-stamped)
   Do not flatten this; the 8/6 day pair is the demo's proof that the job discriminates.
8. **Endpoints are intentional**:
   - `POST /appeals` writes to `internet_db` only.
   - `GET /appeals` reads from `intranet_db` only.
   - Delay between them is correct behaviour.
9. **Java 21** via `maven-compiler-plugin` release flag.
10. **Test boundaries**: unit tests mock the repos, hand known `respondedAt` dates, and assert exactly which IDs are closed / synced. No integration test suite is required — the manual run log already proves the schedulers fire and discriminate correctly.

---

## Prompt template for next generation

> Build a Spring Boot 3 + React app with two H2 databases.
> - `internet_db`: table `appeals` (id, customerName, subject, message, submittedAt) — customer submissions only.
> - `intranet_db`: table `intranet_appeals` (same id + status, officerResponse, respondedAt, closedAt, closeReason, lastUpdated) — staff workflow.
> - Sync job (cron `0 */5 * * * *`): copy new appeals from internet → intranet as `OPEN`, idempotent by id.
> - Auto-close job (cron `0 * * * * *` for demo): close `AWAITING_CUSTOMER` where `respondedAt` older than 7 days.
> - REST: `POST /appeals`, `GET /appeals`, `GET /appeals/{id}`, `POST /appeals/{id}/respond` → sets `AWAITING_CUSTOMER`.
> - Seed 6 appeals with mixed ages so the demo is meaningful immediately.
> - No Lombok, Java 21, manual DDL properties on each EMF.
> - React staff page: list from intranet, detail view, response form.

---

## Common pitfalls the AI will hit

| Symptom | Likely cause | Fix |
|---|---|---|
| `Table "APPEALS" not found` | `ddl-auto` on auto-configured datasource only | Add `hibernate.hbm2ddl.auto` to *both* EMF property maps |
| Duplicate appeals on re-run | Missing `existsById` check or wrong id strategy | Ensure `intranet_appeals.id` is *not* `@GeneratedValue` and is copied from source |
| Auto-close closes OPEN appeals | Query missing `status` filter | Use `findStaleAwaitingCustomerAppeals(status, cutoff)` repo method |
| Build fails with `TypeTag :: UNKNOWN` | Lombok on JDK 26+ | Remove Lombok; rewrite entities with plain builders |
| `@Transactional` no-op | Two transaction managers present, no qualifier | Add `@Transactional("intranetTransactionManager")` |
| React can't reach API | CORS or wrong proxy | Vite `proxy: { '/appeals': { target: 'http://localhost:8081' } }` |

---

## Commands to verify it works

```bash
# Backend
cd appeal-backend
mvn clean test
mvn spring-boot:run --server.port=8081

# Frontend
cd ../appeal-frontend
npm install
npm run dev   # serves on :5173, proxies /appeals to :8081

# Smoke test
curl -X POST localhost:8081/appeals -H 'Content-Type: application/json' \
  -d '{"customerName":"Test","subject":"Sync check","message":"..."}'
# Wait ~60s for sync job, then:
curl localhost:8081/appeals | jq '.[] | {id, customerName, status}'
```

---

*This file is the hand-off document. If you add to it, keep the same structure: rules → template → pitfalls → verify.*