# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## What this is

Two things live in this repo, sharing the original craps rules but not their code:

1. **The console game** — a text-based, interactive command-line craps simulator written in Java (single-player only). Supports pass-line and don't-pass bets (with odds), place bets (4/5/6/8/9/10), field bets, and come/don't-come bets. `Player.java` is unused. Tracks basic session stats (bets won/lost, bankroll high-water mark, win/loss streaks) viewable from the betting menu. This is the older and richer of the two in terms of bet coverage.
2. **The web app** — a Spring Boot REST API + React (Vite) frontend built on a *separate*, non-interactive `org.example.engine` package (not the console `Bet`/`CrapsTable` classes). It currently covers only pass-line and place bets, plus the 20-Roll Challenge (the headline mode, with a leaderboard) and a strategy simulator. See the "Web app" section below.

The two are independent: the console game and the web engine reimplement craps rules separately. The richer bet types (don't-pass, odds, field, come/don't-come) exist only in the console classes and have **not** been ported into `org.example.engine` yet.

## Build and run

Maven project built on the Spring Boot parent (so `mvn package` repackages the web app into an **executable** jar with main class `org.example.web.CrapsApiApplication`). The `exec-maven-plugin` is also configured with `org.example.GameOperationCLI`, so the console game runs via `mvn exec:java` with no `-Dexec.mainClass`. JUnit 5 comes in transitively via `spring-boot-starter-test`.

```bash
# Compile
mvn compile

# Run all tests (console-game Bet tests + web engine/controller/simulator tests)
mvn test

# --- Console game ---
mvn exec:java
# or
javac -d target/classes $(find src/main/java -name "*.java")
java -cp target/classes org.example.GameOperationCLI

# --- Web app ---
mvn spring-boot:run            # backend on :8080
mvn package                    # executable jar in target/
```

Tests live under `src/test/java/org/example`: the console game has one test class per `Bet` subtype exercising `resolve()` directly with hand-picked dice rolls (no `CrapsTable`/CLI involved); the web app has engine/controller/simulator tests under the `engine`, `web`, and `simulator` subpackages.

## Architecture — console game

Single-threaded CLI game loop. Bet-resolution rules are decoupled from I/O: `Bet.resolve()` is pure (it returns a `BetResolution` value, no printing or prompting). CLI interaction — announcing outcomes and prompting for press decisions (same bet / pull / increase / double) — lives one layer up, in `CrapsTable` (`resolveBets`/`handleWin`) and `GameOperationCLI`, via `Scanner`/`System.out`.

- **`GameOperationCLI`** — entry point (`main`). Owns the top-level game loop: prepare comeout roll → roll → loop rolls while a point is established. Also hosts the shared `getUserChoice(upperLimit, prompt)` static helper used everywhere for validated integer input (rejects negative, rejects anything above `upperLimit`, and `0` always exits the program via `System.exit(0)`).
- **`CrapsTable`** — the core game state machine: holds `playerBankroll`, `point` (0 means "next roll is the comeout roll" — this doubles as the comeout/point-on flag instead of a separate boolean), and the list of active `Bet`s. `nextRoll(int roll)` takes `0` for a real random roll or a specific value for deterministic testing, and encodes comeout vs. point-phase resolution logic directly (this is where craps rules for establishing/resolving the point live, not in a separate rules class). `prepareForRoll()` drives the between-rolls betting menu (`manageBets` → make/remove/list bets/session stats) before each roll. `makeBet` restricts which bets are offered by phase (line bets and field bets on the comeout; place/field/come/don't-come/odds bets once a point is on) and uses `hasBetNamed(Class)` to block taking/laying odds without a matching live `PassLine`/`DontPassLine` bet first.
- **`Bet`** (abstract) — base class for all wager types. Key fields: `decisionValue` (the number a bet needs to hit — see the comment in `Bet.java` for how this differs by bet type), `betAmount`, `isDead` (set true once a bet is resolved/removed so `CrapsTable.resolveBets()` can prune it from `playerBets`). `resolve(diceRoll, point)` is pure win/loss/push logic per bet type, returning a `BetResolution` (outcome + payout) instead of touching I/O or bankroll directly. `applyPressDecision(PressChoice, payout, increaseAmount)` applies an already-made press decision (same/pull/increase/double) to the bet and returns the adjusted payout — it takes the decision as a parameter rather than prompting for it itself. `isPullable()` defaults to `true`; subclasses override it to lock a bet once it's past a certain state.
- **`PassLine`** / **`DontPassLine`** — line bets; wins/loses on the comeout per standard craps rules (`PassLine`: 7/11 win, 2/3/12 lose; `DontPassLine`: 7/11 lose, 2/3 win, 12 pushes/bars), other numbers set the point, then resolve opposite each other on repeating the point vs. a 7. `PassLine.isPullable()` returns `decisionValue == 0` (can't pull once the point is on); `DontPassLine` doesn't override it, so it stays pullable throughout (an intentional asymmetry, not an oversight).
- **`PlaceBet`** — place bets on 4/5/6/8/9/10, only active once a point is on. Payout ratios are hardcoded per number (9:5 on 4/10, 7:5 on 5/9, 7:6 on 6/8) using integer division — be aware of rounding when changing bet amounts or payout math.
- **`PassLineOdds`** / **`DontPassOdds`** — separate bet objects layered behind an existing `PassLine`/`DontPassLine` bet (not merged into it), taken/laid once a point is on. `decisionValue` is set at construction to the table's current point. `PassLineOdds` pays true odds (2:1 on 4/10, 3:2 on 5/9, 6:5 on 6/8); `DontPassOdds` pays the inverse lay odds (1:2, 2:3, 5:6) and wins on 7 instead of the point.
- **`FieldBet`** — a one-roll bet, valid on the comeout and while a point is on (`resolve` ignores the `point` parameter entirely). Wins on 3/4/9/10/11 (even money) and 2/12 (double), loses on everything else (5/6/7/8).
- **`ComeBet`** / **`DontComeBet`** — behave like `PassLine`/`DontPassLine` but only offered once a point is on, and each bet tracks its own independent comeout using `decisionValue == 0` as the "hasn't traveled yet" sentinel — the table's `point` argument to `resolve` is ignored. Once a bet travels to a number it renames itself via `setBetName` (e.g. `"Come Bet on 5"`) so `CrapsTable.addToPlayerBets` treats it as distinct from a fresh, untraveled bet of the same base type, allowing several to be live on different numbers at once. `ComeBet.isPullable()` returns `decisionValue == 0`, mirroring `PassLine`.
- **`CrapsTable.addToPlayerBets`** — matches on bet *name* (`getBetName()`) to decide whether to combine an incoming bet into an existing one vs. add a new entry; this is how "increase a bet" from the menu is implemented for bets of the same type/number (and, for come/don't-come bets, how a traveled bet stays distinct from a fresh one — see above).
- **Session stats** — `CrapsTable` tracks rolls, bets won/lost, current and longest win/loss streaks (per bet resolution, not per roll — a single roll can resolve several bets), and peak bankroll, all updated inline in `resolveBets()`. Viewable via `printSessionStats()` (menu option 6 in `manageBets`). No history is persisted beyond the running counters — there's no per-roll log.
- **Exceptions** (`NegativeNumberException`, `ExceedsMaxException`, `ZeroInputException`) — plain checked exceptions used only for input validation inside `getUserChoice`; `ZeroInputException` is defined but currently unused (zero is handled as an immediate exit instead of being thrown).

## Architecture — web app

A completely separate stack from the console game; it does **not** reuse the `Bet`/`CrapsTable` classes. Deployed as a single artifact — the built React app is served from the Spring Boot jar's static resources (`mvn package` runs the frontend build via a `prod` Maven profile), so in production the UI and `/api` are same-origin.

- **`org.example.engine`** — non-interactive rules engine. `GameSession` is the state machine (bankroll, point, live bets, history); its mutators/readers are `synchronized` and `snapshot()` returns defensive copies. `EngineBet` subtypes (`PassLineEngineBet`, `PlaceEngineBet`) return a `BetResolution` from `resolve()` — no I/O, no blocking. `GameSession.MAX_BANKROLL` is the shared money cap enforced in the constructor. Only pass-line + place bets exist here. `GameSession.returnAllBets()` is package-private settlement (ignores `isPullable`) used only by the challenge.
- **`ChallengeSession`** — the 20-Roll Challenge. *Composes* a `GameSession` rather than extending it, so the challenge guards can't be bypassed. Fixed `STARTING_BANKROLL` ($200) and `ROLL_LIMIT` (20) — the bankroll is deliberately not player-configurable, since a leaderboard is only meaningful with a level field. A run ends `BUSTED` (after a roll: no cash *and* no live bets — an all-in bet still gets to resolve first) or `COMPLETE` (roll limit reached; live bets are returned at face value and folded into the score). Bust is checked first so going broke on roll 20 reads as BUSTED. `claimScoreForSubmission()` flips the submitted flag and returns the score atomically, enforcing one leaderboard entry per run.
- **`org.example.web`** — Spring Boot layer. `CrapsApiApplication` is the entry point (scans `org.example.web` + `org.example.simulator`). `GameController` (`/api/games`) drives free-play sessions; `ChallengeController` (`/api/challenge`) drives challenge runs and accepts score submissions; `LeaderboardController` (`GET /api/leaderboard`) is read-only; `SimulatorController` (`/api/simulate`) runs strategies. `SessionStore<T>` holds the bounded in-memory session logic (LRU cap + 30-min idle expiry); `GameSessionStore` and `ChallengeSessionStore` are thin subclasses so both modes inherit identical bounds. `LeaderboardStore` keeps the top 30 in memory (score desc, earliest-first tiebreak, names trimmed/stripped of control chars, max 20 chars). `ApiExceptionHandler` maps `IllegalArgument`/`IllegalState` → 400 and `NoSuchElement` → 404. A SPA-forwarding controller serves `index.html` for non-API client routes — **add any new top-level client route to its mapping**. CORS allowed-origins are configurable via `app.cors.allowed-origins`.
- **Score integrity** — the client never sends a score. `POST /api/challenge/{id}/score` takes only a name and reads the score off the stored, finished run, so the only way onto the board is to actually play. The name is validated *before* the score is claimed, so a rejected name doesn't burn the run's single submission.
- **Leaderboard persistence** — `LeaderboardStore` is an interface with two implementations, selected by profile: `InMemoryLeaderboardStore` (`@Profile("!postgres")`, the default — no database needed, board empties on restart) and `JpaLeaderboardStore` (`@Profile("postgres")`, Postgres/Neon). **Both are held to `LeaderboardStoreContractTest`** — add behaviour there, not to one implementation, or production can rank differently from what the sliced web tests check. `spring-boot-starter-data-jpa` is on the classpath unconditionally, so `application-default.properties` excludes the datasource/JPA/Flyway autoconfiguration; Spring only applies the `default` profile when no other is active, which is exactly when there's no database. Schema is owned by Flyway (`db/migration/`), Hibernate runs `ddl-auto=validate` and must never alter it.
- **Every run is stored; the board shows each name's best.** `ChallengeRunRepository.findBoard` does the collapse with Postgres `DISTINCT ON (name)` (inner `ORDER BY` must lead with `name` for that to be legal), then ranks the winners. This stops one strong player occupying all 30 rows — which only became a real problem once scores stopped being wiped on restart — and keeps history for score-distribution stats later. `SubmissionOutcome.personalBest` tells the caller whether the submitted run is the one now on the board.
- **`org.example.simulator`** — `SimulatorService` loops `GameSession` over up to 3000 shooters × 300 rolls (clamped) for a `Strategy`, returning bust rate / bankroll stats + distributions.
- **`frontend/`** — Vite + React (`react-router-dom`, `recharts`). `src/api.js` calls the API at `import.meta.env.VITE_API_BASE` (empty/relative in production so it hits the same origin; `http://localhost:8080` for local dev, proxied by Vite). Pages: `ChallengePage` (the landing route, `/`→`/challenge`), `LeaderboardPage`, `GamePage` (free play), `SimulatorPage` (charts). Challenge responses nest the table state under `state`, so the page reads `run.state.bankroll` etc.
- **Deployment** — a multi-stage `Dockerfile` builds the frontend + jar and produces a slim runtime image; the target host is AWS App Runner (see README's deployment section). `server.port` is `${PORT:8080}` so the platform can inject the port; `/actuator/health` backs health checks.

## Workflow

- **Open pull requests against `develop`, never `main`.** `develop` is the integration branch; the maintainer promotes `develop` → `main` themselves for releases. Agent-authored PRs must target `develop`.
- When creating a new branch for changes in this repo, always name it `feature/<branch-name>` (e.g. `feature/dont-pass-line`).
- When a change you make renders a statement in this file false (an architectural description, a "not yet implemented" note, a workflow step), update CLAUDE.md in the same change rather than leaving it stale. Keep edits scoped to what actually changed — don't rewrite unrelated sections or document things better left inferred from the code.

## Notes for future work

- `Player` is currently dead code — check before assuming it's wired in.
- `Bet.resolve()` is already decoupled from I/O (see Architecture above), but `CrapsTable` still drives the CLI directly (`System.out`/`GameOperationCLI.getUserChoice` in `resolveBets`/`handleWin`/`makeBet`). The web app sidestepped this by building a fresh `org.example.engine` rather than reusing `CrapsTable`, which is why the two rule sets are duplicated. Unifying them (porting the console game's richer bet types into `engine`, or vice-versa) is the biggest outstanding refactor — the console `CrapsTable` would need to stop calling CLI I/O directly (return events/prompts for a caller to handle) to be reusable behind the API.
- Come/don't-come odds bets aren't implemented — only pass-line/don't-pass odds are. Adding them means linking an odds bet to a *specific* traveled come bet (there can be several live at once, each on a different number), which the current `hasBetNamed(Class)` check doesn't support since it just checks for the type, not a specific instance.
- Session stats are in-memory counters only, reset every run; there's no persistence across sessions.
- Game and challenge *sessions* remain in-memory by design (30-min TTL, worthless once stale) — only the leaderboard is persisted. Losing a session mid-run costs the player 20 rolls, which isn't worth a database write per roll.
- There's still no identity behind a submission: a player picks any name. The best-score-per-name collapse stops one player occupying the whole board, but nothing stops them submitting under someone else's name, or under many names. Real accounts are the only fix.
- `mvn test` skips `PostgresLeaderboardStoreTest` when Docker isn't available, so a green build does **not** imply the SQL or the migration were exercised. Start Docker before trusting it.
- Secret scanning runs via `.githooks/pre-commit` (needs `git config core.hooksPath .githooks` once per clone) and `.github/workflows/gitleaks.yml`. `.gitleaks.toml` adds a `postgres-connection-uri` rule because gitleaks' defaults miss Postgres URIs with inline passwords — the exact shape Neon issues. Placeholder credentials in docs must use the literal `USER:PASSWORD@` token, which is the allowlisted form; inventing a new placeholder will trip the rule.
