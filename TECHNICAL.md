# Technical Overview

**Audience:** an engineer picking this up cold.

Spring Boot 3.2.1 · Java 21 · two H2 in-memory databases · React 18 staff page.

---

## Why two databases

`internet_db` models the public-facing system of record. `intranet_db` models the internal
staff workflow. They are **two distinct H2 instances with separate JDBC URLs, connection
pools, `EntityManagerFactory` beans and transaction managers** — not one database with two
tables. A scheduled job is the only bridge between them.

This mirrors the common council arrangement where the public portal and the internal
case-management system are genuinely separate systems.

---

## Schema

### `internet_db` — table `appeals`

Raw appeals exactly as submitted. No workflow state ever lives here.

| Column | Type | Notes |
|---|---|---|
| `id` | BIGINT PK | `IDENTITY` — generated here |
| `customer_name` | VARCHAR NOT NULL | |
| `subject` | VARCHAR NOT NULL | |
| `message` | VARCHAR(2000) NOT NULL | |
| `submitted_at` | TIMESTAMP NOT NULL | defaulted in `@PrePersist` if absent |

### `intranet_db` — table `intranet_appeals`

Staff workflow state.

| Column | Type | Notes |
|---|---|---|
| `id` | BIGINT PK | **Not generated.** Reuses the `appeals.id` value — this is the link and the idempotency key |
| `customer_name` | VARCHAR NOT NULL | copied |
| `subject` | VARCHAR NOT NULL | copied |
| `message` | VARCHAR(2000) NOT NULL | copied |
| `submitted_at` | TIMESTAMP NOT NULL | copied |
| `status` | VARCHAR NOT NULL | `@Enumerated(STRING)` — `OPEN` / `AWAITING_CUSTOMER` / `CLOSED` |
| `officer_response` | VARCHAR(2000) NULL | |
| `responded_at` | TIMESTAMP NULL | **the auto-close clock starts here** |
| `closed_at` | TIMESTAMP NULL | |
| `close_reason` | VARCHAR NULL | |
| `last_updated` | TIMESTAMP | maintained by `@PrePersist` / `@PreUpdate` |

Status is a Java `enum`, never a bare string.

---

## Status flow

```mermaid
stateDiagram-v2
    [*] --> OPEN: sync job copies from internet_db
    OPEN --> AWAITING_CUSTOMER: POST /appeals/{id}/respond
    AWAITING_CUSTOMER --> CLOSED: auto-close job, responded_at older than 7d
    CLOSED --> [*]
```

Forward-only. `OPEN` is never auto-closed — the status filter in the query is what guarantees
this. There is currently no transition back out of `AWAITING_CUSTOMER` (no customer-reply
endpoint exists yet).

---

## Endpoints

| Method | Path | Reads | Writes | Purpose |
|---|---|---|---|---|
| `POST` | `/appeals` | — | `internet_db` **only** | Customer submits. Deliberately invisible to staff until synced. |
| `GET` | `/appeals` | `intranet_db` | — | Staff list view. |
| `GET` | `/appeals/{id}` | `intranet_db` | — | Staff detail view. |
| `POST` | `/appeals/{id}/respond` | `intranet_db` | `intranet_db` | Officer response → sets `AWAITING_CUSTOMER`, stores response, stamps `responded_at`. |

`POST /appeals` returning without the appeal appearing in `GET /appeals` is correct behaviour,
not a bug.

---

## Scheduled jobs

Both use `cron` rather than `fixedDelay`. `fixedDelay` measures from the *end* of the previous
run and drifts; these jobs are meant to land on a schedule.

### Sync job — `AppealSyncScheduler`

- **Default:** `0 */5 * * * *` (every 5 minutes), per spec.
- **Reads:** all rows from `internet_db.appeals`.
- **Writes:** missing rows into `intranet_db.intranet_appeals` with `status = OPEN`.
- **Idempotency:** structural, not defensive. `intranet_appeals.id` *is* `appeals.id`, so an
  already-copied appeal fails the `existsById` check and is skipped. Running twice copies
  nothing the second time. Verified — see NOTES.md.
- **Logs:** one line per copied appeal, plus a start/done pair with a count.
- **Override:** `--app.sync.cron="0 * * * * *"`

### Auto-close job — `AppealAutoCloseScheduler`

- **Default:** `0 * * * * *` (**every minute** — demo-friendly, so a closure is visible
  immediately rather than a day later). Production value would be `0 0 2 * * *`.
- **Reads:** `intranet_db` rows where `status = AWAITING_CUSTOMER` **and**
  `responded_at < now() - 7 days`.
- **Writes:** `status = CLOSED`, `closed_at = now()`,
  `close_reason = "auto-closed: no customer reply"`.
- **Logs:** one line per closure including the appeal id, `responded_at` and the cutoff used.
- **Override:** `--app.autoclose.cron="0 0 2 * * *"`

The two-condition query is the whole safety story: the `status` filter protects `OPEN` and
already-`CLOSED` appeals, and the timestamp filter protects appeals inside the 7-day window.

---

## Package layout

Entities are split by database. This is load-bearing — a single entity package would let
Hibernate scan both entities into both persistence units.

```
com.council.appeal
├── internet/entity, internet/repository     → internet_db only
├── intranet/entity, intranet/repository     → intranet_db only
├── config/     InternetDataSourceConfig (@Primary), IntranetDataSourceConfig, DataSeeder
├── service/    AppealSyncService, AppealAutoCloseService
├── scheduler/  AppealSyncScheduler, AppealAutoCloseScheduler
└── controller/ AppealController
```

`@EnableJpaRepositories` on each config binds one repository package to one
`EntityManagerFactory`. `InternetDataSourceConfig` carries `@Primary`.

Service methods are annotated `@Transactional("intranetTransactionManager")` where they write
staff state — with two transaction managers present, the qualifier is required.

---

## Two gotchas worth knowing

**`spring.jpa.hibernate.ddl-auto` does nothing here.** It only applies to Spring's
auto-configured datasource, which is replaced by the two manual
`LocalContainerEntityManagerFactoryBean`s. Schema generation is set explicitly via
`hibernate.hbm2ddl.auto` in each factory's properties map. Omitting it produces
`Table "APPEALS" not found` at seed time.

**No Lombok.** It was removed after `TypeTag :: UNKNOWN` compile failures on newer JDKs.
Entities use hand-written builders and accessors, so the project compiles on any JDK from 21
up. Worth keeping that way for a repo meant to be cloned and run cold.

---

## Seed data

`DataSeeder` runs on startup and is skipped if `internet_db` is non-empty. Six appeals with
deliberately mixed ages:

| id | Customer | State after startup | Why |
|---|---|---|---|
| 1 | Aisha Rahman | in `internet_db` only | gives the sync job work to do |
| 2 | Tom Whitfield | in `internet_db` only | same |
| 3 | Priya Nair | `OPEN` | never-answered appeal; must survive auto-close |
| 4 | Daniel Okoye | `AWAITING_CUSTOMER`, responded 8d ago | **must** auto-close on first run |
| 5 | Helen Brackley | `AWAITING_CUSTOMER`, responded 6d ago | **must not** close — boundary case |
| 6 | Marcus Adeyemi | `CLOSED` | must not be re-closed or re-stamped |

Appeals 4 and 5 are the pair that make the demo meaningful: they sit either side of the 7-day
boundary, so a single run proves the job discriminates rather than closing everything.
