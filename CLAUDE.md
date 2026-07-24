# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## What this is

A text-based, interactive command-line craps simulator written in Java (single-player only). Currently supports pass-line bets and place bets (4/5/6/8/9/10). Don't-pass bets are a stubbed-out work in progress (`DontPassLine.java` is an empty class; `Player.java` is unused).

## Build and run

Plain Maven project, no build plugins configured (no shade/assembly, no exec plugin, no test framework dependency yet).

```bash
# Compile
mvn compile

# Package (produces a jar without a configured main-class manifest)
mvn package

# Run directly via Maven's exec, or compile+run manually:
mvn compile exec:java -Dexec.mainClass="org.example.GameOperationCLI"
# or
javac -d target/classes $(find src/main/java -name "*.java")
java -cp target/classes org.example.GameOperationCLI
```

There are no automated tests in the repo yet.

## Architecture

Single-threaded CLI game loop. Bet-resolution rules are decoupled from I/O: `Bet.resolve()` is pure (it returns a `BetResolution` value, no printing or prompting). CLI interaction — announcing outcomes and prompting for press decisions (same bet / pull / increase / double) — lives one layer up, in `CrapsTable` (`resolveBets`/`handleWin`) and `GameOperationCLI`, via `Scanner`/`System.out`.

- **`GameOperationCLI`** — entry point (`main`). Owns the top-level game loop: prepare comeout roll → roll → loop rolls while a point is established. Also hosts the shared `getUserChoice(upperLimit, prompt)` static helper used everywhere for validated integer input (rejects negative, rejects anything above `upperLimit`, and `0` always exits the program via `System.exit(0)`).
- **`CrapsTable`** — the core game state machine: holds `playerBankroll`, `point` (0 means "next roll is the comeout roll" — this doubles as the comeout/point-on flag instead of a separate boolean), and the list of active `Bet`s. `nextRoll(int roll)` takes `0` for a real random roll or a specific value for deterministic testing, and encodes comeout vs. point-phase resolution logic directly (this is where craps rules for establishing/resolving the point live, not in a separate rules class). `prepareForRoll()` drives the between-rolls betting menu (`manageBets` → make/remove/list bets) before each roll.
- **`Bet`** (abstract) — base class for all wager types. Key fields: `decisionValue` (the number a bet needs to hit — see the comment in `Bet.java` for how this differs by bet type), `betAmount`, `isDead` (set true once a bet is resolved/removed so `CrapsTable.resolveBets()` can prune it from `playerBets`). `resolve(diceRoll, point)` is pure win/loss/push logic per bet type, returning a `BetResolution` (outcome + payout) instead of touching I/O or bankroll directly. `applyPressDecision(PressChoice, payout, increaseAmount)` applies an already-made press decision (same/pull/increase/double) to the bet and returns the adjusted payout — it takes the decision as a parameter rather than prompting for it itself.
- **`PassLine`** — line bet; wins/loses on the comeout per standard craps rules (7/11 win, 2/3/12 lose, other numbers set the point), then wins on repeating the point or loses on a 7. Overrides `pullBet()` because a pass-line bet can't be pulled once the point is established (`decisionValue != 0`).
- **`PlaceBet`** — place bets on 4/5/6/8/9/10, only active once a point is on. Payout ratios are hardcoded per number (9:5 on 4/10, 7:5 on 5/9, 7:6 on 6/8) using integer division — be aware of rounding when changing bet amounts or payout math.
- **`CrapsTable.addToPlayerBets`** — matches on bet *name* (`getBetName()`) to decide whether to combine an incoming bet into an existing one vs. add a new entry; this is how "increase a bet" from the menu is implemented for bets of the same type/number.
- **Exceptions** (`NegativeNumberException`, `ExceedsMaxException`, `ZeroInputException`) — plain checked exceptions used only for input validation inside `getUserChoice`; `ZeroInputException` is defined but currently unused (zero is handled as an immediate exit instead of being thrown).

## Workflow

- When creating a new branch for changes in this repo, always name it `feature/<branch-name>` (e.g. `feature/dont-pass-line`).
- When a change you make renders a statement in this file false (an architectural description, a "not yet implemented" note, a workflow step), update CLAUDE.md in the same change rather than leaving it stale. Keep edits scoped to what actually changed — don't rewrite unrelated sections or document things better left inferred from the code.

## Notes for future work

- `DontPassLine` needs a real implementation (there's a `TODO` for it in `CrapsTable.makeBet`) and `Player` is currently dead code — check before assuming either is wired in.
- `Bet.resolve()` is already decoupled from I/O (see Architecture above), but `CrapsTable` still drives the CLI directly (`System.out`/`GameOperationCLI.getUserChoice` in `resolveBets`/`handleWin`). A refactor toward automated/scripted play (e.g. the "let the game play itself" idea mentioned in the README) or a hosted frontend/backend split would need `CrapsTable` itself to stop calling CLI I/O directly — e.g. returning events/prompts for a caller to handle instead.
