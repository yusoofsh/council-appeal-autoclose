# Council Appeal Auto-Close System

A two-database Spring Boot 3 (Java 21) + React 18 application mirroring a council's appeal workflow: a customer submits an appeal, a 5-minute sync job ferries it to the staff system, an officer replies — and if the customer goes quiet for 7 days, the appeal closes itself.

[![CI](https://github.com/yusoofsh/council-appeal-autoclose/actions/workflows/ci.yml/badge.svg)](https://github.com/yusoofsh/council-appeal-autoclose/actions/workflows/ci.yml)
[![Demo site](https://github.com/yusoofsh/council-appeal-autoclose/actions/workflows/pages.yml/badge.svg)](https://github.com/yusoofsh/council-appeal-autoclose/actions/workflows/pages.yml)
[![Docker image](https://github.com/yusoofsh/council-appeal-autoclose/actions/workflows/docker.yml/badge.svg)](https://github.com/yusoofsh/council-appeal-autoclose/actions/workflows/docker.yml)

---

## Live demo & docs — no install needed

| Page | Short link | Canonical URL |
|---|---|---|
| **Live interactive demo** (simulate the whole system: submit appeals, run jobs, warp the clock past the 7-day boundary) | https://www.yusoofsh.id/jXgB | https://yusoofsh.github.io/council-appeal-autoclose/ |
| **Architecture walkthrough** (zoomable diagrams) | https://www.yusoofsh.id/j9xP | https://yusoofsh.github.io/council-appeal-autoclose/architecture.html |
| **Decisions & evidence** | https://www.yusoofsh.id/C3uw | https://yusoofsh.github.io/council-appeal-autoclose/decisions.html |

The demo is a faithful in-browser simulation of the production rules: `internet_db` vs `intranet_db`, both cron jobs, the dual-condition auto-close guard, and the exact log lines the Spring Boot app prints.

---

## How it works

```mermaid
flowchart TD
    CUST["Customer"] -->|"POST /appeals"| CTRL["AppealController"]
    CTRL -->|"writes ONLY here"| INET[("internet_db — raw appeals")]
    SYNC["Sync job — every 5 min"] -->|"reads all + existsById guard"| INET
    SYNC -->|"copies missing as OPEN"| INTRA[("intranet_db — staff workflow")]
    CTRL -->|"reads ONLY here"| INTRA
    UI["React staff UI"] -->|"GET /appeals · POST /{id}/respond"| CTRL
    CLOSE["Auto-close job — every 1 min (demo)"] -->|"AWAITING_CUSTOMER AND respondedAt < now − 7d"| INTRA
```

Two genuinely separate H2 instances — distinct datasources, `EntityManagerFactory` beans, and transaction managers. The sync job is the only bridge; its idempotency is structural because `intranet_appeals.id` **is** `appeals.id`.

---

## Quick start

<details>
<summary><b>Docker — everything in one container</b></summary>

```bash
docker run -p 8080:8080 ghcr.io/yusoofsh/council-appeal-autoclose:latest
```

App + staff UI + API on `http://localhost:8080`. H2 console at `/h2-console`.
The image is built by GitHub Actions from the root `Dockerfile` (multi-stage: npm → Maven → JRE 21).

</details>

<details>
<summary><b>Backend (dev)</b></summary>

```bash
cd appeal-backend
mvn compile surefire:test
mvn spring-boot:run -Dspring-boot.run.arguments="--server.port=8081"
```

Runs on `http://localhost:8081`; H2 console at `/h2-console`. Java 21 required.

</details>

<details>
<summary><b>Staff UI (dev)</b></summary>

```bash
cd appeal-frontend
npm install
npm run dev
```

`http://localhost:5173`, with Vite proxying `/appeals` to the backend on `:8081`.

</details>

---

## Speeding up the cron jobs (for demos)

Both jobs read their schedule from config — no recompile needed:

```bash
# Sync: every 5 min by default → run every minute instead
mvn spring-boot:run -Dspring-boot.run.arguments="--app.sync.cron=0 * * * * *"

# Auto-close: already demo-speed (every minute). Production would be daily 2 am:
mvn spring-boot:run -Dspring-boot.run.arguments="--app.autoclose.cron=0 0 2 * * *"
```

---

## API surface

| Method | Path | Reads | Writes | Purpose |
|---|---|---|---|---|
| `POST` | `/appeals` | — | `internet_db` **only** | Customer submits. Invisible to staff until sync — deliberately. |
| `GET` | `/appeals` | `intranet_db` | — | Staff list view. |
| `GET` | `/appeals/{id}` | `intranet_db` | — | Staff detail view. |
| `POST` | `/appeals/{id}/respond` | `intranet_db` | `intranet_db` | Officer reply → `AWAITING_CUSTOMER`, stamps `respondedAt` (starts the 7-day clock). |

---

## The demo is already seeded

Six appeals with deliberately mixed ages — the 8-day/6-day pair proves the auto-close job *discriminates* rather than bulk-closing:

| ID | Customer | State | Why it matters |
|----|----------|-------|-----------------|
| 1, 2 | Aisha Rahman, Tom Whitfield | in `internet_db` only | sync job has work to do |
| 3 | Priya Nair | `OPEN` | must survive auto-close |
| 4 | Daniel Okoye | `AWAITING_CUSTOMER`, replied 8d ago | **must auto-close** on first run |
| 5 | Helen Brackley | `AWAITING_CUSTOMER`, replied 6d ago | **must NOT close** — boundary case |
| 6 | Marcus Adeyemi | `CLOSED` | must not be re-stamped |

First auto-close log should read: `Auto-closed appeal id=4 ... closed=1`.

---

## Repository layout

| Path | Purpose |
|---|---|
| `appeal-backend/` | Spring Boot API, two persistence units, schedulers, unit tests |
| `appeal-frontend/` | React staff interface (Vite) |
| `site/` | Self-contained static pages: live demo + architecture + decisions (published to Pages) |
| `Dockerfile`, `.dockerignore` | All-in-one image: UI served as static assets by the same jar as the API |
| `deploy/compose.yaml` | Uncloud stack for the VPS (`council.yusoofsh.cloud`) |
| `.github/workflows/ci.yml` | Backend `mvn clean verify` + frontend build on every push/PR |
| `.github/workflows/pages.yml` | Publishes `site/` to GitHub Pages |
| `.github/workflows/docker.yml` | Builds & pushes the image to GHCR |
| `README.md` | This file |
| `FUNCTIONAL.md` | Non-technical walkthrough for council officers |
| `TECHNICAL.md` | Engineer handoff: schemas, endpoints, jobs, status flow |
| `NOTES.md` | Decisions, test evidence, where AI helped and hurt, conversation snippet |
| `DEPLOY.md` | Deployment checklist (Pages, leenk, VPS) |
| `CLAUDE.md`, `.cursorrules` | AI steering rules used to build this (reusable for the next run) |

---

## CI/CD & deployment

- **CI** runs `mvn clean verify` (Java 21) and `npm ci && npm run build` (Node 20) on every push and PR.
- **GitHub Pages** publishes `site/` on every change under `site/`.
- **Docker** builds the all-in-one image and pushes to `ghcr.io/yusoofsh/council-appeal-autoclose` whenever app code changes.
- **VPS**: `deploy/compose.yaml` is an Uncloud stack serving `council.yusoofsh.cloud` → container `8080`. See `DEPLOY.md` for the runbook and cron overrides.

---

## Verification

- `mvn clean test` → 4 tests, 0 failures (sync idempotency + auto-close boundary asserted by **id**, not count)
- `npm run build` → clean
- CI on `main`: green for all three workflows
- Live-run evidence and the honest gaps: `NOTES.md`

---

## Troubleshooting

| Symptom | Check |
|---|---|
| `Table "APPEALS" not found` | `ddl-auto` must be set on each datasource's EMF properties — the global `spring.jpa.*` property is inert with custom EMFs |
| Appeals duplicate on re-run | `intranet_appeals.id` must be *copied*, not `@GeneratedValue` — the `existsById` guard depends on it |
| Auto-close closes OPEN appeals | Query missing the `status = AWAITING_CUSTOMER` filter — it protects OPEN and CLOSED rows |
| Build fails with `TypeTag :: UNKNOWN` | Lombok on newer JDKs — this repo deliberately has none (Java 21+) |
| `@Transactional` no-op | Two transaction managers exist — qualify: `@Transactional("intranetTransactionManager")` |
| React "Network Error" | Backend on `:8081`, frontend on `:5173`, Vite proxy covers `/appeals` |

---

_Harbot — Yusoof's autonomous operator dan thought partner_
