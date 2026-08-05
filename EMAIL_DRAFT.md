# Submission email — Full Stack Developer technical test

**To:** Reni Fedriyanti <reni@mggsoftware.com>
**Subject:** Re: Full Stack Developer — Technical Test Submission

---

Hi Reni,

Thank you for the chance to work on this one — it was a genuinely fun build. My submission for the Full Stack Developer technical test is here:

https://github.com/yusoofsh/council-appeal-autoclose

It's the full spec: a Spring Boot 3 (Java 21) REST API backed by two real H2 databases — `internet_db` for raw customer submissions, `intranet_db` for the staff workflow — a sync job every five minutes (idempotent by design, since the intranet table reuses the appeal's own id as its primary key, so a re-run copies nothing), an auto-close job running every minute for demo purposes, and a small React page where officers browse appeals and post responses.

Following your send-back list: README.md covers how to run it and how to make the crons faster; FUNCTIONAL.md is written for a non-technical council officer; TECHNICAL.md is the engineer handoff (schemas, endpoints, jobs, status flow); NOTES.md is one page with the ambiguities I called, how I tested the cron closes the right appeals and not the wrong ones, where AI helped and got in my way, and a conversation snippet. CLAUDE.md plus .cursorrules are the rules file I actually steered the AI with — the bonus item.

If you'd like to see it move before cloning anything, I also rebuilt the system as an interactive simulation that runs entirely in the browser — submit an appeal, fast-forward the clock, and watch the two jobs work:

- Live demo: https://www.yusoofsh.id/jXgB
- Architecture (zoomable diagrams): https://www.yusoofsh.id/j9xP
- Decisions & evidence: https://www.yusoofsh.id/C3uw

On correctness: `mvn clean test` passes 4/4 and GitHub Actions is green on the submitted commit. The moment that sells the build for me is the boundary pair in the seeds: the auto-close job takes the appeal answered 8 days ago and spares the one answered 6 days ago — while leaving OPEN and already-CLOSED appeals alone. That status filter is the difference between a job that tidies up after officers and one that quietly closes work nobody ever answered; it's also the heart of the AI snippet in NOTES.md.

Stated plainly rather than smoothed over: there is no integration test spanning both H2 instances (verified by a narrated manual run instead), and no browser test of the React page.

Happy to walk through any part of it. Thank you for the review!

Salaam,
Yusoof
