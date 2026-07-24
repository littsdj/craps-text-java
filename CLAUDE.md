# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## What this is

A text-based, interactive command-line craps simulator written in Java (single-player only). Supports pass-line and don't-pass bets (with odds), place bets (4/5/6/8/9/10), field bets, and come/don't-come bets. `Player.java` is unused. Tracks basic session stats (bets won/lost, bankroll high-water mark, win/loss streaks) viewable from the betting menu.

## Build and run

Maven project with `exec-maven-plugin` configured (main class pre-set to `org.example.GameOperationCLI`, so `mvn exec:java` needs no `-Dexec.mainClass`) and `junit-jupiter` as a test dependency. No shade/assembly plugin, so `mvn package` still produces a jar without a runnable manifest.

```bash
# Compile
mvn compile

# Package (produces a jar without a runnable manifest — no shade/assembly plugin)
mvn package

# Run tests
mvn test

# Run directly via Maven's exec, or compile+run manually:
mvn exec:java
# or
javac -d target/classes $(find src/main/java -name "*.java")
java -cp target/classes org.example.GameOperationCLI
```

JUnit 5 (`junit-jupiter`) tests live under `src/test/java/org/example`, one test class per `Bet` subtype, exercising `resolve()` directly with hand-picked dice rolls (no `CrapsTable`/CLI involved).

## Architecture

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

## Workflow

- When creating a new branch for changes in this repo, always name it `feature/<branch-name>` (e.g. `feature/dont-pass-line`).
- When a change you make renders a statement in this file false (an architectural description, a "not yet implemented" note, a workflow step), update CLAUDE.md in the same change rather than leaving it stale. Keep edits scoped to what actually changed — don't rewrite unrelated sections or document things better left inferred from the code.

## Notes for future work

- `Player` is currently dead code — check before assuming it's wired in.
- `Bet.resolve()` is already decoupled from I/O (see Architecture above), but `CrapsTable` still drives the CLI directly (`System.out`/`GameOperationCLI.getUserChoice` in `resolveBets`/`handleWin`/`makeBet`). A refactor toward automated/scripted play (e.g. the "let the game play itself" idea mentioned in the README) or a hosted frontend/backend split would need `CrapsTable` itself to stop calling CLI I/O directly — e.g. returning events/prompts for a caller to handle instead.
- Come/don't-come odds bets aren't implemented — only pass-line/don't-pass odds are. Adding them means linking an odds bet to a *specific* traveled come bet (there can be several live at once, each on a different number), which the current `hasBetNamed(Class)` check doesn't support since it just checks for the type, not a specific instance.
- Session stats are in-memory counters only, reset every run; there's no persistence across sessions.
