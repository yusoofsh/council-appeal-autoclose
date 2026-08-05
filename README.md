# Council Appeal Auto-Close System

Two-database Spring Boot 3 (Java 21) + React 18 app. A customer submits an appeal, a 5-minute sync job ferries it to the staff system, an officer replies — and if the customer goes quiet for 7 days, the appeal closes itself.

> **Try it live, no install:** https://www.yusoofsh.id/jXgB
>
> The whole system simulated in the browser — both databases, both cron jobs, the 7-day auto-close boundary. Submit appeals, run or watch the jobs tick, warp the clock to see appeal 4 (8 days) close while appeal 5 (6 days) survives.

[![CI](https://github.com/yusoofsh/council-appeal-autoclose/actions/workflows/ci.yml/badge.svg)](https://github.com/yusoofsh/council-appeal-autoclose/actions/workflows/ci.yml)

## Quick start

```bash
# Docker — everything in one container (API + staff UI on :8080)
docker run -p 8080:8080 ghcr.io/yusoofsh/council-appeal-autoclose:latest

# Or run each side yourself:
cd appeal-backend  && mvn spring-boot:run -Dspring-boot.run.arguments="--server.port=8081"
cd appeal-frontend && npm install && npm run dev   # :5173, proxies /appeals to :8081
```

## Try it without installing anything

- **Live interactive demo** — submit appeals, run the jobs, warp the clock past the 7-day boundary: https://www.yusoofsh.id/jXgB
- Architecture walkthrough (zoomable diagrams): https://www.yusoofsh.id/j9xP
- Decisions & evidence: https://www.yusoofsh.id/C3uw

## Docs

| File | Purpose |
|---|---|
| `FUNCTIONAL.md` | Non-technical walkthrough for council officers |
| `TECHNICAL.md` | Engineer handoff: schemas, endpoints, jobs, status flow |
| `NOTES.md` | Decisions, test evidence, where AI helped and hurt |
| `DEPLOY.md` | Deployment runbook (Docker image, VPS) |
| `CLAUDE.md` | AI steering rules used to build this |

## Trigger the cron jobs faster for a demo

Both jobs read their schedule from config (`app.sync.cron`, `app.autoclose.cron`), so nothing needs recompiling — just pass flags or env vars at start-up.

**Run with everything ticking every few seconds:**

```bash
cd appeal-backend
mvn spring-boot:run -Dspring-boot.run.arguments="--app.sync.cron=*/5 * * * * *,--app.autoclose.cron=*/5 * * * * *"
```

or via Docker:

```bash
docker run -p 8080:8080 \
  -e APP_SYNC_CRON="*/5 * * * * *" \
  -e APP_AUTOCLOSE_CRON="*/5 * * * * *" \
  ghcr.io/yusoofsh/council-appeal-autoclose:latest
```

**What to watch for in the terminal (appears within seconds):**

```
=== SYNC JOB START ===
Synced appeal id=1 customer='Aisha Rahman' subject='...' -> status=OPEN
Synced appeal id=2 customer='Tom Whitfield' subject='...' -> status=OPEN
=== SYNC JOB DONE: 2 appeal(s) copied to intranet_db ===
=== AUTO-CLOSE JOB START ===
Auto-closed appeal id=4 customer='Daniel Okoye' respondedAt=... (cutoff=...)
=== AUTO-CLOSE JOB DONE: 1 appeal(s) closed ===
```

Then, still within a minute: submit one of your own with `POST /appeals` and watch it appear in `GET /appeals` **only after** the next sync tick — the delay is the design.

**Reference values:**

| Job | Default | Speed up | Production flavour |
|---|---|---|---|
| Sync (internet → intranet) | `0 */5 * * * *` · every 5 min | `*/5 * * * * *` · every 5 s | keep 5 min |
| Auto-close | `0 * * * * *` · every minute (demo-speed out of the box) | `*/5 * * * * *` · every 5 s | `0 0 2 * * *` · daily 2 am |

Cron format is Spring's six-field form (seconds first), so sub-minute intervals are fine.

## Verify it works

Six seeded appeals make the jobs' behaviour visible immediately: 1–2 wait for sync · 3 (OPEN) survives · 4 (replied 8d ago) auto-closes · 5 (replied 6d ago) stays · 6 (CLOSED) untouched. Watch for `Auto-closed appeal id=4 ... closed=1` in the log.

Tests: `mvn clean test` → 4/4 pass (sync idempotency, auto-close boundary). CI: green on `main`.

## Troubleshooting

| Symptom | Fix |
|---|---|
| `Table "APPEALS" not found` | Set `hibernate.hbm2ddl.auto` in each EMF's properties map — the global `spring.jpa.*` property is inert with custom EMFs |
| Duplicate appeals after re-run | `intranet_appeals.id` must be copied, not `@GeneratedValue` |
| Auto-close touches OPEN appeals | Query must include the `status = AWAITING_CUSTOMER` filter |
| `TypeTag :: UNKNOWN` on build | Lombok on newer JDKs — this repo has none intentionally |

---

_Harbot — Yusoof's autonomous operator dan thought partner_
