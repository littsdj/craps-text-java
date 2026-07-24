# craps-text-java
This started as a text based java craps game and is growing into a full stack app. The original console game (pass line bets and place bets) still works exactly as before. Soon to come will be don't pass bets.
In the near future, I hope to have a 'help' system to give advice to players who might not know what craps is. I want this app to be as new player friendly as possible.

I spent 5 years working in the casino industry, specifically dealing in table games. Craps was always my favorite game to deal, and was the reason I was interested in the industry. I have always been fascinated by the simplicity of the statistics of a pair of dice. 36 combinations. Nice and simple.

As I no longer work in the casino industry, working on this app makes me remember some of the fun memories I have of dealing craps in my past!

A quick demo of the original console game can be seen at https://youtu.be/OWHx-tUengE

## Full stack app

The core betting engine has been reworked into a non-interactive `org.example.engine` package (used by both the API and the simulator below), wrapped in a Spring Boot REST API, with a React frontend on top. The original console game (`org.example.GameOperationCLI`) is untouched and still runs standalone.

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

**Original console game (unchanged):**
```
mvn -DskipTests package
java -cp target/classes org.example.GameOperationCLI
```

### Notes / known simplifications
- Game sessions are stored in memory (bounded: LRU-capped and expired after 30 min idle) and reset when the backend restarts - no database yet. Call `DELETE /api/games/{id}` (the "New Game" button does) to free one early.
- Winning bets are settled automatically (pass line pays and is removed; place bets pay and stay working) rather than prompting for press/pull/double like the console version, since a stateless API call can't block on that kind of follow-up decision.
- While rebuilding the engine, a real bug was fixed: the original dice roller used `nextInt(5) + 1`, which could only ever roll 1-5 per die, so totals of 11 and 12 were impossible. The new engine (and simulator) correctly roll 1-6 per die.
