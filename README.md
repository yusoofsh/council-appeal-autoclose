# Council Appeal Auto-Close System

A two-database Spring Boot application that mirrors the workflow of a council processing customer appeals, with automatic closure after 7 days of silence.

<details>
<summary>Quick Start (Backend)</summary>

```bash
cd appeal-backend
mvn compile surefire:test
mvn spring-boot:run -Dspring-boot.run.arguments="--server.port=8081"
```

The app starts on `http://localhost:8081`. H2 console is at `/h2-console`. The staff UI is at `/appeals`.

</details>

<details>
<summary>Quick Start (Frontend)</summary>

```bash
cd appeal-frontend
npm install
npm run dev
```

Frontend runs on `http://localhost:5173` and proxies `/appeals` to the backend.

</details>

---

## How to speed up the cron jobs (for demos)

**Sync job** – defaults to every 5 minutes. Run it every minute instead:

```bash
mvn spring-boot:run -Dspring-boot.run.arguments="--app.sync.cron=0 * * * * *"
```

**Auto-close job** – defaults to every minute (already fast). Production would be daily at 2 am:

```bash
mvn spring-boot:run -Dspring-boot.run.arguments="--app.autoclose.cron=0 0 2 * * *"
```

---

## What each file is for

| File | Purpose |
|---|---|
| `appeal-backend/src/main/java/...` | Spring Boot server |
| `appeal-frontend/src/...` | React staff interface |
| `FUNCTIONAL.md` | Non-technical walkthrough for council officers |
| `TECHNICAL.md` | Engineer handoff with schemas, endpoints, jobs |
| `NOTES.md` | Decisions, testing details, AI usage log |
| `CLAUDE.md` | Skill file you can reuse for next generation |

---

## Verification: The demo is already seeded

On startup, 6 appeals are seeded with known ages:

| ID | Customer | State | Why it matters |
|----|----------|-------|-----------------|
| 1, 2 | In internet DB only | sync job has work |
| 3 | OPEN | Must survive auto-close |
| 4 | AWAITING_CUSTOMER, 8 days ago | **Must auto-close** (proof) |
| 5 | AWAITING_CUSTOMER, 6 days ago | **Must NOT close** (boundary) |
| 6 | CLOSED | Must not be re-stamped |

Watch the logs: when the app prints `Auto-closed appeal id=4... closed=1`, the boundary case worked.

---

## Architecture Snapshot

```
┌────────────────┐         ┌────────────────┐
│  Customer      │ POST /appeals              │
│  (public)      │─────────────────────────►│ internet_db  │
└────────────────┘                           │ (raw appeal) │
                                              └─────┬────────┘
                                                    │ 5-min sync
                                                    ▼
┌────────────────┐         ┌────────────────┐     │
│  Staff UI      │ ◄────   │  intranet_db     │ ◄─────┘
│  (React)       │ GET      │ (workflow state) │
└────────────────┘         └─────┬────────────┘
                                │ 1-min auto-close
                                │ looks for stale
                                │ AWAITING_CUSTOMER
                                ▼
                         closes those rows
```

Visit `https://yusoofsh.id/static/council-autoclose-diagram.html` for the interactive diagram.

---

## Troubleshooting

| Symptom | Check |
|---|---|
| "Table APPEALS not found" | Look at `application.properties` — `ddl-auto` must be set on each datasource |
| Appeals duplicate | Seeding detected existing data; delete the H2 file or restart H2 cleanup |
| React shows "Network Error" | Run backend on 8081, frontend on 5173, verify Vite proxy `/appeals` |
| Tests fail on 26 JDK | Lombok issue — use JDK 21 or check `pom.xml` compiler release flag |

---

_Harbot — Yusoof's autonomous operator dan thought partner_