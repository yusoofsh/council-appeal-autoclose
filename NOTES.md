# NOTES.md

<img width="3704" height="2000" alt="image" src="https://github.com/user-attachments/assets/729c9c88-eca2-43da-a843-758acbf52045" />

Max one page. Ambiguities and decisions, how I'd test the cron, where AI helped and hurt,
and a real conversation snippet.

---

## Ambiguities and what I decided

**Does a customer reply exist?** The brief describes auto-close when "the customer doesn't
reply within 7 days," but specifies no endpoint for a customer to reply. I built no such
endpoint. Consequence: every appeal an officer answers *will* auto-close after 7 days. I
chose to state this limitation plainly in FUNCTIONAL.md rather than build a
`POST /appeals/{id}/customer-reply` the brief never asked for. It's the obvious next
increment.

**Does the sync job propagate edits?** No. It copies appeals that don't yet exist in
`intranet_db` and nothing else. If a customer edits an appeal after submission, the staff
copy goes stale. Handling that needs a versioning or timestamp-comparison strategy, and the
brief said "reads new appeals" — I took that literally.

**Which id does `intranet_db` use?** I reused `appeals.id` as `intranet_appeals.id` rather
than generating a fresh key with a foreign-key column. This makes idempotency structural
rather than defensive: the sync job's `existsById` check *is* the duplicate guard, with no
extra unique constraint or lookup table.

**"Daily" auto-close vs demo speed.** Default is `0 * * * * *` (every minute) so a closure is
visible within 60 seconds. Production value is `0 0 2 * * *`. Both jobs read their cron from
config, so no recompile is needed to switch.

**7 days from what?** From `respondedAt` (officer's reply), not `submittedAt`. An appeal
nobody has answered never auto-closes, however old.

---

## How I'd test the cron closes the right appeals — and not the wrong ones

The failure mode that matters isn't "does it close things," it's "does it close things it
shouldn't." Three guards, tested separately:

**1. Boundary — unit test.** `AppealAutoCloseServiceTest` hands the service appeals with
known `respondedAt` values either side of the cutoff and asserts *which ids* were closed,
not just how many. An appeal at 6 days and one at 8 days must produce exactly one closure.

**2. Status filter — the guard that actually protects data.** The query requires
`status = AWAITING_CUSTOMER` **and** `respondedAt < cutoff`. Drop the status clause and the
job silently closes `OPEN` appeals that are old but were never answered — the worst possible
bug, because it looks like it's working. Seed appeal 3 (`OPEN`, 2 days old) and appeal 6
(already `CLOSED`, 30 days old) exist specifically as tripwires for this.

**3. Idempotency — run it twice.** The sync job's second tick must copy zero rows. Verified
in `AppealSyncServiceTest` by stubbing `existsById` true, and observable in the running app
as `SYNC JOB DONE: 0 appeal(s) copied`.

**What I actually observed on a live run** (times from the app log):

```
14:47:04  Seeded 4 appeals into intranet_db (appeals 1 and 2 left for the sync job)
14:48:00  === AUTO-CLOSE JOB START ===
14:48:00  Auto-closed appeal id=4 customer='Daniel Okoye'
          respondedAt=2026-07-28T14:47:04 (cutoff=2026-07-29T14:48:00)
14:48:00  === AUTO-CLOSE JOB DONE: 1 appeal(s) closed ===
14:50:00  === SYNC JOB START ===
14:50:00  Synced appeal id=1 customer='Aisha Rahman' -> status=OPEN
14:50:00  Synced appeal id=2 customer='Tom Whitfield' -> status=OPEN
14:50:00  Synced appeal id=7 customer='Verification Test' -> status=OPEN
14:50:00  === SYNC JOB DONE: 3 appeal(s) copied to intranet_db ===
```

Appeal 4 (8 days) closed. Appeal 5 (6 days) untouched. Appeal 3 (`OPEN`) untouched. Appeal 6
(already `CLOSED`) not re-stamped. Final state via `GET /appeals`, 7 rows, no duplicate ids:

```
id=1  Aisha Rahman       OPEN
id=2  Tom Whitfield      OPEN
id=3  Priya Nair         AWAITING_CUSTOMER   (I posted an officer response at 14:50)
id=4  Daniel Okoye       CLOSED              auto-closed: no customer reply
id=5  Helen Brackley     AWAITING_CUSTOMER   6 days — correctly spared
id=6  Marcus Adeyemi     CLOSED              resolved by officer (original reason intact)
id=7  Verification Test  OPEN                submitted via POST, arrived via sync
```

Appeal 7 is the end-to-end proof: `POST /appeals` returned it with an id, `GET /appeals` did
**not** show it, and it appeared only after the sync tick.

Unit tests: `mvn clean test` → 4 run, 0 failures. Frontend: `npm run build` → built in 445ms,
no errors.

**What I did not test:** no integration test spins up both H2 instances and asserts across
them; the evidence above is a manual run. No browser test of the React page — it builds
clean, but I have not clicked through it. Both are honest gaps.

---

## Where AI helped, and where it got in the way

**Helped.** Two-datasource Spring wiring is fiddly and well-trodden — `@Primary`, paired
`EntityManagerFactory` beans, `@EnableJpaRepositories` scoped to disjoint packages. AI
produced that correctly on the first pass and saved a real half-hour of documentation
archaeology. Same for the React scaffold and the CSS.

**Got in the way — three times, worth being specific:**

*Lombok.* AI reached for `@Data`/`@Builder` by default. On JDK 26 that fails with
`java.lang.ExceptionInInitializerError: com.sun.tools.javac.code.TypeTag :: UNKNOWN` — the
annotation processor can't parse newer javac internals. I spent four build cycles patching
the wrong thing (compiler release flag, annotation processor paths, source/target versions)
because the error names a javac internal, not Lombok. Fix was to delete Lombok and hand-write
builders and accessors. For a repo meant to be cloned and run cold, "no unusual annotation
processors" beats saved keystrokes.

*The DDL bug.* This one is genuinely instructive. I set `spring.jpa.hibernate.ddl-auto` in
`application.properties`, which is correct for a normal Spring Boot app — and completely inert
here. Defining custom `LocalContainerEntityManagerFactoryBean`s replaces the auto-configured
datasource, so the global property is never consulted. The app started, then died seeding with
`Table "APPEALS" not found (this database is empty)`. Neither I nor the AI predicted it; the
runtime error was the only teacher. Fix: `hibernate.hbm2ddl.auto` in each factory's own
properties map.

*Confident wrong output.* At one point a generated `App.jsx` contained
`const handleResponseSubmitterialResponse}} = await fetch(...)` — not valid JavaScript, mid-file.
Nothing flagged it. I caught it only by reading the file, after having already described the
system as working. The lesson isn't "AI makes typos," it's that AI output *reads* fluent
enough to skate past review, so the build has to be the reviewer.

**Method that worked:** treat AI output as a draft requiring a green build before any claim of
completion. Every "it works" in this document has a command and its output behind it.

---

## AI conversation snippet

Shortened, but the substance is verbatim:

```
me:     Two H2 databases, internet_db for raw appeals and intranet_db for staff
        workflow. What does the Spring wiring need?

claude: Two @Configuration classes, each with @EnableJpaRepositories pointing at a
        different base package, its own LocalContainerEntityManagerFactoryBean and
        transaction manager. Put @Primary on one or injection is ambiguous. Keep the
        entities in separate packages too — a shared package means Hibernate scans
        both entities into both persistence units.

me:     What's the idempotency risk if the sync job runs twice?

claude: Use the internet_db id as the intranet_db primary key rather than generating
        a new one. Then the guard is just existsById(appeal.getId()) — an appeal
        that's already been copied fails the check and is skipped. No dedup table,
        no unique constraint needed. Structural rather than defensive.

me:     Now the auto-close query. It must not close appeals inside the 7-day window.

claude: Both conditions have to be in the WHERE clause:
        status = AWAITING_CUSTOMER AND respondedAt < :cutoff.
        Filtering on the date alone would close OPEN appeals that happen to be old
        but that no officer ever answered. The status filter is what makes it safe
        to run unattended.
```

That third exchange is the one that mattered. The status clause is the difference between a
job that tidies up after officers and one that quietly closes work nobody has looked at.
