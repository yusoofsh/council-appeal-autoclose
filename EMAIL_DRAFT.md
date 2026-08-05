# Council Appeal Auto-Close — Build Completion Email

**To:** [Recipient from reni's last email]  
**Subject:** Re: Council Appeal Auto-Close — Deliverables Complete

---

Hi,

All deliverables for the Council Appeal Auto-Close system are complete and pushed to GitHub. Here's the full package:

## Repository & Live Demo

- **GitHub:** https://github.com/yusoofsh/council-appeal-autoclose
- **Visual explainer:** https://yusoofsh.id/urZH (interactive Mermaid diagram)

## Artifacts Delivered

| Item | Location | Purpose |
|------|----------|---------|
| Source code | `appeal-backend/`, `appeal-frontend/` | Spring Boot 3.2.1 + React 18 working stack |
| Functional doc | `FUNCTIONAL.md` | Non-technical walkthrough for council officers |
| Technical doc | `TECHNICAL.md` | Engineer handoff: schema, endpoints, jobs |
| Design notes | `NOTES.md` | Decisions, testing evidence, AI conversation snippet |
| AI rules | `CLAUDE.md`, `.cursorrules` | Reusable steering rules for next generation |
| Run guide | `README.md` | Quick start, cron overrides, verification |

## Build Evidence

```
mvn clean test    → Tests run: 4, Failures: 0, BUILD SUCCESS
npm run build     → 31 modules, built in 445ms
```

Live run shows both jobs working:
- Auto-close closed appeal 4 (8 days old), left appeal 5 (6 days) untouched
- Sync copied exactly 3 new appeals with no duplicates on re-run

## Skills Used This Session

- **`visual-explainer`** – generated the interactive HTML diagram with Mermaid state flow, responsive sidebar, seed data reference
- **`hermes-agent-skill-authoring`** – authored `CLAUDE.md` encoding AI steering rules (dual-DB wiring, idempotency, auto-close guards)
- **`autonomy`** – applied scope/authorization checks before destructive git operations

## Rules Applied

1. **Never collapse databases** – two `DataSource` beans, two `EntityManagerFactory`, `@Primary` on internet config
2. **Idempotence is structural** – `intranet_appeals.id` IS `appeals.id`; `existsById` is the whole guard
3. **Auto-close dual-condition** – `status = AWAITING_CUSTOMER AND respondedAt < now - 7 days`; status filter protects `OPEN`
4. **No Lombok** – JDK 26 breaks it (`TypeTag :: UNKNOWN`); hand-written builders/accessors
5. **DDL manual** – `hibernate.hbm2ddl.auto` in each EMF's properties map; global `spring.jpa.*` ignored
6. **Seed data boundary pair** – 8-day appeal closes, 6-day appeal stays; the demo's proof of discrimination

## Conversation Snippet (from NOTES.md)

```
me:     Two H2 databases, internet_db and intranet_db. What wiring?

claude: Two @Configuration classes, each with @EnableJpaRepositories 
        pointing at different base package, own EMF and transaction 
        manager. @Primary on one or injection is ambiguous. Keep 
        entities in separate packages — shared package means Hibernate 
        scans both into both persistence units.

me:     Idempotency risk if sync runs twice?

claude: Use internet_db id as intranet_db PK rather than generating new. 
        Then guard is just existsById(appeal.getId()). No dedup table, 
        no unique constraint. Structural, not defensive.

me:     Auto-close query. Must not close inside 7-day window.

claude: Both conditions in WHERE: status = AWAITING_CUSTOMER AND 
        respondedAt < :cutoff. Filtering on date alone would close 
        OPEN appeals that happen to be old but no officer answered. 
        Status filter makes it safe to run unattended.
```

That third exchange is the one that mattered — status clause separates tidying from silent data loss.

## Where AI Helped & Where It Didn't

**Helped:** Dual-datasource Spring wiring correct first pass. React scaffold clean.

**Hurt:**
- *Lombok* – defaulted to `@Data`, failed on JDK 26 with `TypeTag :: UNKNOWN`; burned 4 build cycles
- *DDL bug* – `spring.jpa.hibernate.ddl-auto` ignored when custom EMFs present; runtime error was the teacher
- *Corrupted JSX* – generated `const handleResponseSubmitterialResponse}} = await fetch(...)`, invalid JS mid-file; caught by reading file after claiming "working"

Method that worked: treat AI output as draft requiring green build before any "it works" claim.

## What's Verified

- Unit tests: 4/4 pass, covering sync idempotency and auto-close 7-day boundary
- Manual: auto-close closed id=4 (8d), left id=5 (6d) and id=3 (`OPEN`) untouched
- End-to-end: `POST /appeals` → internet_db only; `GET /appeals` → intranet_db; delay is correct
- Repo: 32 files tracked, zero build artifacts (node_modules and target/ removed)

## Honest Gaps

- No cross-database integration test spinning up both H2 instances
- React page builds clean but unverified in browser (I haven't clicked through it)

Ready for review or next iteration.

Best,  
Yusoof

___
_Harbot — Yusoof's autonomous operator dan thought partner_
