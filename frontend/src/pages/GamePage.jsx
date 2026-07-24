import { useState } from 'react'
import { createGame, deleteGame, placeBet, pullBet, roll } from '../api.js'
import Die from '../components/Die.jsx'

const PLACE_NUMBERS = [4, 5, 6, 8, 9, 10]

export default function GamePage() {
  const [session, setSession] = useState(null)
  const [startingBankroll, setStartingBankroll] = useState(500)
  const [passLineAmount, setPassLineAmount] = useState(10)
  const [placeAmounts, setPlaceAmounts] = useState({ 4: 10, 5: 10, 6: 12, 8: 12, 9: 10, 10: 10 })
  const [lastRoll, setLastRoll] = useState(null)
  const [rollNonce, setRollNonce] = useState(0)
  const [error, setError] = useState(null)
  const [busy, setBusy] = useState(false)

  async function run(action) {
    setBusy(true)
    setError(null)
    try {
      await action()
    } catch (e) {
      setError(e.message)
    } finally {
      setBusy(false)
    }
  }

  function startGame() {
    run(async () => {
      const state = await createGame(Number(startingBankroll))
      setSession(state)
      setLastRoll(null)
    })
  }

  function handlePassLineBet() {
    run(async () => {
      const state = await placeBet(session.id, 'PASS_LINE', null, Number(passLineAmount))
      setSession(state)
    })
  }

  function handlePlaceBet(number) {
    run(async () => {
      const state = await placeBet(session.id, 'PLACE', number, Number(placeAmounts[number]))
      setSession(state)
    })
  }

  function handlePullBet(betId) {
    run(async () => {
      const state = await pullBet(session.id, betId)
      setSession(state)
    })
  }

  function handleRoll() {
    run(async () => {
      const result = await roll(session.id)
      setLastRoll(result)
      setRollNonce((n) => n + 1)
      setSession(result.state)
    })
  }

  function handleNewGame() {
    const previousId = session?.id
    setSession(null)
    setLastRoll(null)
    // Free the server-side session; best-effort, so a failure here doesn't block starting over.
    if (previousId) {
      deleteGame(previousId).catch(() => {})
    }
  }

  if (!session) {
    return (
      <div className="panel">
        <h2>Start a session</h2>
        <div className="field-row">
          <div className="field">
            <label htmlFor="bankroll">Starting bankroll</label>
            <input
              id="bankroll"
              type="number"
              min="1"
              value={startingBankroll}
              onChange={(e) => setStartingBankroll(e.target.value)}
            />
          </div>
          <button className="btn primary" disabled={busy} onClick={startGame}>
            Sit down at the table
          </button>
        </div>
        {error && <div className="error-banner">{error}</div>}
      </div>
    )
  }

  const isComeOut = session.point === 0

  return (
    <div>
      {error && <div className="error-banner">{error}</div>}

      <div className="panel">
        <div className="stat-row">
          <div className="stat">
            <span className="label">Bankroll</span>
            <span className="value">${session.bankroll}</span>
          </div>
          <div className="stat">
            <span className="label">Point</span>
            <span className="value">{isComeOut ? 'Come-Out' : session.point}</span>
          </div>
        </div>

        {lastRoll && (
          <div className="dice" key={rollNonce}>
            <Die value={lastRoll.die1} />
            <Die value={lastRoll.die2} />
            <span className="dice-total">= {lastRoll.total}</span>
          </div>
        )}

        <div className="field-row">
          <button className="btn primary" disabled={busy} onClick={handleRoll}>
            Roll the dice
          </button>
          <button className="btn" disabled={busy} onClick={handleNewGame}>
            New Game
          </button>
        </div>
      </div>

      <div className="panel">
        <h2>{isComeOut ? 'Pass Line (come-out is open)' : 'Place Bets (point is on)'}</h2>
        {isComeOut ? (
          <div className="field-row">
            <div className="field">
              <label htmlFor="passLine">Amount</label>
              <input
                id="passLine"
                type="number"
                min="1"
                value={passLineAmount}
                onChange={(e) => setPassLineAmount(e.target.value)}
              />
            </div>
            <button className="btn" disabled={busy} onClick={handlePassLineBet}>
              Bet Pass Line
            </button>
          </div>
        ) : (
          <div className="place-strategy-grid">
            {PLACE_NUMBERS.map((n) => (
              <div className="field" key={n}>
                <label htmlFor={`place-${n}`}>{n}</label>
                <input
                  id={`place-${n}`}
                  type="number"
                  min="1"
                  value={placeAmounts[n]}
                  onChange={(e) => setPlaceAmounts({ ...placeAmounts, [n]: e.target.value })}
                />
                <button className="btn small" disabled={busy} onClick={() => handlePlaceBet(n)}>
                  Bet {n}
                </button>
              </div>
            ))}
          </div>
        )}
      </div>

      <div className="panel">
        <h2>Your Bets</h2>
        {session.bets.length === 0 ? (
          <p>No active bets.</p>
        ) : (
          <ul className="bet-list">
            {session.bets.map((bet) => (
              <li key={bet.id}>
                <span>
                  {bet.displayName} — ${bet.amount}
                </span>
                <button className="btn small" disabled={busy} onClick={() => handlePullBet(bet.id)}>
                  Pull
                </button>
              </li>
            ))}
          </ul>
        )}
      </div>

      <div className="panel">
        <h2>Table History</h2>
        <div className="history">
          {session.history.map((line, i) => (
            <div key={i}>{line}</div>
          ))}
        </div>
      </div>
    </div>
  )
}
