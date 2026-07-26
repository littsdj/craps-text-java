# craps-text-java
This started as a text based java craps game and is growing into a full stack app. It now has two faces: the original interactive **console game** (steadily expanded — see below) and a **Spring Boot + React web app** built on a separate non-interactive engine.
In the near future, I hope to have a 'help' system to give advice to players who might not know what craps is. I want this app to be as new player friendly as possible.

I spent 5 years working in the casino industry, specifically dealing in table games. Craps was always my favorite game to deal, and was the reason I was interested in the industry. I have always been fascinated by the simplicity of the statistics of a pair of dice. 36 combinations. Nice and simple.

As I no longer work in the casino industry, working on this app makes me remember some of the fun memories I have of dealing craps in my past!

A quick demo of the original console game can be seen at https://youtu.be/OWHx-tUengE

## The console game

The interactive command-line game (`org.example.GameOperationCLI`) supports pass-line and don't-pass bets (with odds), place bets (4/5/6/8/9/10), field bets, and come/don't-come bets, plus basic session stats (bets won/lost, bankroll high-water mark, win/loss streaks). The `exec-maven-plugin` is configured with the main class, so you can just run:

```bash
# Compile
mvn compile

# Run
mvn exec:java
```

Or compile and run manually without Maven's exec plugin:

```bash
javac -d target/classes $(find src/main/java -name "*.java")
java -cp target/classes org.example.GameOperationCLI
```

## Full stack app

The core betting engine was reworked into a non-interactive `org.example.engine` package (used by both the API and the simulator below), wrapped in a Spring Boot REST API, with a React frontend on top. This web app currently covers pass-line and place bets; the richer bet types above live in the console game and haven't been ported into the web engine yet.

### 1. The 20-Roll Challenge (the main mode)
Everyone starts with **$200** and gets **20 rolls** to build the biggest bankroll they can. Bet the pass line on the come-out, work the place numbers once the point is on, and whatever you finish with is your score. Any bets still live on the 20th roll are returned at face value and counted, so there's no penalty for having action working at the buzzer. Go broke with nothing left on the table and the run ends early with a score of $0.

Finished runs can be posted to a **top-30 leaderboard** under any name. The starting bankroll is fixed server-side (unlike free play, where you choose it) so scores are directly comparable, and the score itself is read off the server's copy of the run — the client only sends a name, and each run can be submitted once.

Every submitted run is stored, but the board shows **one row per player — their best run**. Without that, one strong player posting thirty runs would occupy the entire board. Keeping the full history is what makes the collapse possible, and leaves room for score-distribution stats later.

### 2. Free play at the table (web)
A REST API session per player with a bankroll you choose and no roll limit: bet the pass line on the come-out, place bets once the point is on, roll, and watch the point/bankroll update in real time.

### 3. Strategy simulator
The betting-strategy-simulator idea from the original notes is now real: configure a pass line amount plus place bets on any of 4/5/6/8/9/10, choose a number of shooters (up to 3000) and a max rolls-per-shooter cap, and the backend runs the strategy end-to-end in-process. The frontend charts one sample shooter's bankroll trajectory and a histogram of every shooter's final bankroll, plus bust rate / average / median / best / worst summary stats.

The simulator is the one expensive endpoint - a single call can be up to 900,000 dice rolls - so `POST /api/simulate` is rate limited per client IP (default 30/min, `app.ratelimit.simulate-per-minute`), returning HTTP 429 when exceeded. This matters mainly for cost: on a platform that autoscales, cheap requests buying expensive CPU is a billing risk.

> `server.forward-headers-strategy=framework` is required for this to work in production. Behind App Runner's proxy, `getRemoteAddr()` returns the load balancer for every request, so without it all clients share a single bucket - worse than no limiter, since real users would 429 each other.

### Running it

**Backend (Spring Boot, port 8080):**
```
mvn spring-boot:run
```

**Frontend (Vite + React, port 5173):**
```
cd frontend
npm install
npm run dev
```
Then open http://localhost:5173. The frontend talks to the API at `http://localhost:8080`, proxied by Vite — no configuration needed. To override it (split deployment), copy `frontend/.env.example` to `frontend/.env`, which is gitignored.

> `VITE_`-prefixed variables are inlined into the client bundle at build time and are readable by anyone using the app. Never put a credential in `frontend/.env` — the database connection string goes in the **root** `.env`, read server-side by Spring.

No database is needed for either of the above — the leaderboard falls back to an in-memory implementation that empties on restart.

### Persisting the leaderboard (Neon Postgres)

The leaderboard is the only thing worth surviving a restart, so it's the only thing in a database. Sessions stay in memory deliberately.

Set `SPRING_PROFILES_ACTIVE=postgres` plus a datasource, and the app switches to Postgres; leave it unset and it uses the in-memory board. Copy `.env.example` to `.env` (gitignored) for the variable names.

**Setting up Neon:**

1. Create a project at [neon.tech](https://neon.tech). **Pick the same region as your App Runner service** — otherwise every query crosses the country.
2. In the connection panel, enable **connection pooling** before copying the string. You want the host containing `-pooler`; the direct endpoint has a low connection limit a JDBC pool will exhaust.
3. Convert the libpq URL Neon gives you into Spring's form (Neon's connection panel has a Java/JDBC option that does this for you):

```
# Neon gives you:
postgresql://USER:PASSWORD@ep-xxx-pooler.us-east-2.aws.neon.tech/neondb?sslmode=require

# Spring needs:
SPRING_DATASOURCE_URL=jdbc:postgresql://ep-xxx-pooler.us-east-2.aws.neon.tech/neondb?sslmode=require
SPRING_DATASOURCE_USERNAME=USER
SPRING_DATASOURCE_PASSWORD=PASSWORD
```

4. Branch the project (`main` → `dev`) and use the `dev` branch's connection string locally, so you're not developing against the live board. Branches are copy-on-write and cost nothing.
5. On App Runner: Service → Configuration → Environment variables, add the four variables, redeploy.

Flyway creates the schema on first boot (`src/main/resources/db/migration/`). Hibernate runs with `ddl-auto=validate` and never alters it.

> Neon's free-tier compute suspends when idle, so the first query after a quiet period pays a wake-up of roughly a second. The Hikari settings in `application-postgres.properties` allow for it.

### Notes / known simplifications
- Game sessions and challenge runs are stored in memory (bounded: LRU-capped and expired after 30 min idle) and reset when the backend restarts. That's deliberate rather than unfinished — a session is worthless once stale, and losing one costs a player 20 rolls, which isn't worth a database write per roll. Call `DELETE /api/games/{id}` (the "New Game" button does) to free one early.
- Submissions are anonymous: there's no account behind a name. Showing only each player's best stops one person occupying the whole board, but nothing stops them submitting under someone else's name. Real accounts are the only fix.
- `mvn test` skips the Postgres integration test when Docker isn't running, so a green build doesn't by itself mean the SQL was exercised.
- Winning bets are settled automatically (pass line pays and is removed; place bets pay and stay working) rather than prompting for press/pull/double like the console version, since a stateless API call can't block on that kind of follow-up decision.
- While rebuilding the engine, a real bug was fixed: the original dice roller used `nextInt(5) + 1`, which could only ever roll 1-5 per die, so totals of 11 and 12 were impossible. The new engine (and simulator) correctly roll 1-6 per die.

## Secret scanning

This repo is public and now handles a database credential, so secrets are checked at three layers:

| Layer | What it catches | Can it be bypassed? |
| --- | --- | --- |
| GitHub push protection | A recognised credential in a push | No |
| `.github/workflows/gitleaks.yml` | Full history on every push and PR | No |
| `.githooks/pre-commit` | Staged changes, before the commit exists | Yes — `--no-verify`, and it no-ops without gitleaks installed |

The hook is fast feedback, not enforcement. Enable it once per clone:

```
brew install gitleaks
git config core.hooksPath .githooks
```

To scan manually:

```
gitleaks git .    # full history
gitleaks dir .    # working tree, including uncommitted files
```

**One custom rule lives in `.gitleaks.toml`.** Gitleaks' default ruleset does *not* flag a Postgres connection URI with an inline password (verified against 8.30.1) — which is exactly the shape Neon hands out, and exactly this repo's most likely leak. The `postgres-connection-uri` rule covers it, with a narrow allowlist for the `USER:PASSWORD@` placeholder used in docs. Placeholders in documentation should use that literal token so they stay allowlisted.

> Never allowlist a whole file. Pasting a real credential into `.env.example` is precisely the accident this catches, and a file-scoped allowlist would hide it.

**If a credential ever does leak: rotate it first.** In Neon that's resetting the role password, which invalidates the exposed string immediately. Deleting the line or rewriting history without rotating leaves a live credential exposed — git history is permanent, and anyone may already have cloned it.

## Building one deployable artifact

For deployment, the frontend is bundled into the backend jar so a single process serves both the UI and the API on the same origin (no CORS, one thing to run):

```bash
mvn -Pprod package
java -jar target/craps-text-java-1.0-SNAPSHOT.jar
# open http://localhost:8080
```

The `prod` Maven profile builds the React app and copies it into the jar's static resources. The plain `mvn package` (no `-Pprod`) skips the frontend build for fast backend-only iteration. Runtime knobs (env vars):

- `PORT` — HTTP port (default `8080`).
- `CORS_ALLOWED_ORIGINS` — comma-separated origins for a split deployment; leave empty when the frontend is served from the jar. Health check lives at `/actuator/health`.

## Deploying to AWS App Runner

App Runner runs a container image and gives you an automatic HTTPS URL, scaling down when idle. There's a `Dockerfile` (multi-stage: build frontend + jar, then a slim JRE runtime) ready to go.

**Local prerequisite:** build and test the image once — `docker build -t craps-app . && docker run -p 8080:8080 craps-app` — then visit http://localhost:8080.

**In the AWS Console:**
1. **Billing budget first.** Billing → Budgets → create a small monthly budget with an email alert (e.g. $5). Do this before anything else.
2. **IAM.** If you're on the root account, create an IAM admin user, enable MFA, and sign in as that user.
3. **ECR (container registry).** ECR → Create repository (private), name it `craps-app`. Open it and use "View push commands" to authenticate Docker, then `docker build`, `docker tag`, and `docker push` the image.
4. **App Runner service.** App Runner → Create service → Source = Container registry → Amazon ECR → pick the `craps-app` image. Deployment trigger = Manual (simplest).
5. **Service settings.** Port = `8080`. Health check path = `/actuator/health`. Smallest size (1 vCPU / 2 GB, or 0.25/0.5 GB) is plenty. Optionally add env vars (`PORT` is set by App Runner automatically).
6. **Create & deploy.** App Runner builds/starts it and gives you a `https://<random>.<region>.awsapprunner.com` URL — that's your live app.
7. **(Optional) Custom domain.** App Runner → your service → Custom domains, if you own a domain in Route 53.

**Redeploying** later = `docker build` + `docker push` the new image, then App Runner → Deploy.

> Heads up on AWS accounts (2025+ change): a brand-new account uses the credit-based free plan ($100–$200 credits, auto-closes after ~6 months). The EC2 t4g free trial runs through Dec 31 2026. App Runner is cheap when idle but not truly $0 — set the budget alert in step 1.

A future EC2/ECS deployment is on the roadmap; the same jar and Dockerfile carry over.
