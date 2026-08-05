# DEPLOY.md — pending deployment checklist

Deployment was built but **intentionally not executed**. Each block is self-contained; execute when ready.

---

## 1. GitHub (push + CI)

Done in-session: workflows, Dockerfile, compose, and the `site/` bundle are committed and pushed.

- **CI**: `.github/workflows/ci.yml` — backend `mvn clean verify` (Java 21) + frontend `npm ci && npm run build` (Node 20).
- **Docker**: `.github/workflows/docker.yml` — builds the all-in-one image and pushes to
  `ghcr.io/yusoofsh/council-appeal-autoclose:latest` on changes to the app or Dockerfile.
- **Demo hosting**: the `site/` pages are hosted via leenk (see §2). The GitHub Pages
  workflow was removed; the previously-deployed Pages site remains frozen at its last publish.

---

## 2. leenk → yusoofsh.id static (shortlinks)

Each site page uploads independently (self-contained HTML):

```bash
leenk upload site/index.html council-demo/index.html        # live interactive demo
leenk upload site/architecture.html council-demo/architecture.html
leenk upload site/decisions.html council-demo/decisions.html
```

Each prints a `yusoofsh.id/<code>` shortlink. Use `--expires never` to keep them public.

---

## 3. TODO — VPS deploy (yusoofs-lighthouse → council.yusoofsh.cloud) **deferred**

Single all-in-one container: Spring Boot jar serves the API **and** the built React UI
(the Dockerfile copies `appeal-frontend/dist` into the jar's `static/`).

```bash
# 1. Image must exist in GHCR (docker.yml does this on push), or build & push by hand:
docker build -t ghcr.io/yusoofsh/council-appeal-autoclose:latest .
docker push ghcr.io/yusoofsh/council-appeal-autoclose:latest

# 2. Deploy the Uncloud stack (requires the uc CLI, installed separately):
uc deploy -f deploy/compose.yaml
```

The stack's `x-caddy` block routes `council.yusoofsh.cloud` → container port 8080.
Wildcards (`*.yusoofsh.cloud` proxied in Cloudflare) already cover the hostname — no new DNS records.

- Demo crons ship as `APP_SYNC_CRON=0 */5 * * * *`, `APP_AUTOCLOSE_CRON=0 * * * * *`.
- Production auto-close: set `APP_AUTOCLOSE_CRON: "0 0 2 * * *"` in `deploy/compose.yaml`.
- H2 is in-memory: every container restart re-runs `DataSeeder` — expected for a demo stack.

Verify after deploy: `curl https://council.yusoofsh.cloud/appeals` returns the seeded intranet appeals.
