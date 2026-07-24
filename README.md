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

### 1. Play at the table (web)
A REST API session per player: create a bankroll, bet the pass line on the come-out, place bets once the point is on, roll, and watch the point/bankroll update in real time.

### 2. Strategy simulator
The betting-strategy-simulator idea from the original notes is now real: configure a pass line amount plus place bets on any of 4/5/6/8/9/10, choose a number of shooters (up to 3000) and a max rolls-per-shooter cap, and the backend runs the strategy end-to-end in-process. The frontend charts one sample shooter's bankroll trajectory and a histogram of every shooter's final bankroll, plus bust rate / average / median / best / worst summary stats.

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
Then open http://localhost:5173. The frontend talks to the API at `http://localhost:8080` (configurable via `frontend/.env`).

### Notes / known simplifications
- Game sessions are stored in memory (bounded: LRU-capped and expired after 30 min idle) and reset when the backend restarts - no database yet. Call `DELETE /api/games/{id}` (the "New Game" button does) to free one early.
- Winning bets are settled automatically (pass line pays and is removed; place bets pay and stay working) rather than prompting for press/pull/double like the console version, since a stateless API call can't block on that kind of follow-up decision.
- While rebuilding the engine, a real bug was fixed: the original dice roller used `nextInt(5) + 1`, which could only ever roll 1-5 per die, so totals of 11 and 12 were impossible. The new engine (and simulator) correctly roll 1-6 per die.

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
