import { useState } from 'react'
import { Link } from 'react-router-dom'
import {
  placeChallengeBet,
  pullChallengeBet,
  rollChallenge,
  startChallenge,
  submitScore,
} from '../api.js'

const PLACE_NUMBERS = [4, 5, 6, 8, 9, 10]
const MAX_NAME_LENGTH = 20

export default function ChallengePage() {
  const [run, setRun] = useState(null)
  const [passLineAmount, setPassLineAmount] = useState(10)
  const [placeAmounts, setPlaceAmounts] = useState({ 4: 10, 5: 10, 6: 12, 8: 12, 9: 10, 10: 10 })
  const [lastRoll, setLastRoll] = useState(null)
  const [name, setName] = useState('')
  const [submission, setSubmission] = useState(null)
  const [error, setError] = useState(null)
  const [busy, setBusy] = useState(false)

  async function act(action) {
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

  function handleStart() {
    act(async () => {
      setRun(await startChallenge())
      setLastRoll(null)
      setSubmission(null)
      setName('')
    })
  }

  function handlePassLineBet() {
    act(async () => setRun(await placeChallengeBet(run.state.id, 'PASS_LINE', null, Number(passLineAmount))))
  }

  function handlePlaceBet(number) {
    act(async () => setRun(await placeChallengeBet(run.state.id, 'PLACE', number, Number(placeAmounts[number]))))
  }

  function handlePullBet(betId) {
    act(async () => setRun(await pullChallengeBet(run.state.id, betId)))
  }

  function handleRoll() {
    act(async () => {
      const result = await rollChallenge(run.state.id)
      setLastRoll(result)
      setRun(result.challenge)
    })
  }

  function handleSubmitScore() {
    act(async () => {
      const result = await submitScore(run.state.id, name)
      setSubmission(result)
      // The run is spent once submitted; reflect that so the form can't be resubmitted.
      setRun({ ...run, scoreSubmitted: true })
    })
  }

  if (!run) {
    return (
      <div className="panel">
        <h2>The 20-Roll Challenge</h2>
        <p className="rules">
          You get <strong>$200</strong> and <strong>20 rolls</strong>. Bet the pass line, work the
          place numbers, and build the biggest bankroll you can. Whatever you finish with is your
          score — any bets still live on the 20th roll are returned to you first. Go broke with
          nothing on the table and the run ends early. The leaderboard keeps your best run, so
          play as often as you like.
        </p>
        <div className="field-row">
          <button className="btn primary" disabled={busy} onClick={handleStart}>
            Start the challenge
          </button>
          <Link className="btn" to="/leaderboard">
            View leaderboard
          </Link>
        </div>
        {error && <div className="error-banner">{error}</div>}
      </div>
    )
  }

  const { state, rollsUsed, rollsRemaining, rollLimit, status, finalScore } = run
  const isOver = status !== 'IN_PROGRESS'
  const isComeOut = state.point === 0

  return (
    <div>
      {error && <div className="error-banner">{error}</div>}

      <div className="panel">
        <div className="stat-row">
          <div className="stat">
            <span className="label">Bankroll</span>
            <span className="value">${state.bankroll}</span>
          </div>
          <div className="stat">
            <span className="label">Point</span>
            <span className="value">{isComeOut ? 'Come-Out' : state.point}</span>
          </div>
          <div className="stat">
            <span className="label">Rolls left</span>
            <span className="value">{rollsRemaining}</span>
          </div>
        </div>

        <div className="roll-track" aria-label={`Roll ${rollsUsed} of ${rollLimit}`}>
          <div className="roll-track-fill" style={{ width: `${(rollsUsed / rollLimit) * 100}%` }} />
        </div>

        {lastRoll && (
          <div className="dice">
            <div className="die">{lastRoll.die1}</div>
            <div className="die">{lastRoll.die2}</div>
            <span>= {lastRoll.total}</span>
          </div>
        )}

        {!isOver && (
          <div className="field-row">
            <button className="btn primary" disabled={busy} onClick={handleRoll}>
              Roll the dice ({rollsRemaining} left)
            </button>
          </div>
        )}
      </div>

      {isOver ? (
        <div className="panel">
          <h2>{status === 'BUSTED' ? 'Busted.' : "That's 20."}</h2>
          <div className="final-score">
            <span className="label">Final score</span>
            <span className="score">${finalScore}</span>
          </div>
          <p className="rules">
            {status === 'BUSTED'
              ? `You ran dry after ${rollsUsed} ${rollsUsed === 1 ? 'roll' : 'rolls'}.`
              : 'Live bets were returned and counted toward your score.'}
          </p>

          {submission ? (
            <div className="submission-result">
              {/*
                The board keeps one row per player (their best run), so a submission can rank
                without being this run's score. Say which happened rather than implying the
                rank belongs to the run just played.
              */}
              {submission.madeLeaderboard ? (
                submission.personalBest ? (
                  <p>
                    New personal best — you&apos;re <strong>#{submission.rank}</strong> on the
                    leaderboard.
                  </p>
                ) : (
                  <p>
                    You&apos;re <strong>#{submission.rank}</strong> with your best of $
                    {submission.leaderboard.find((e) => e.rank === submission.rank)?.score}. This
                    run didn&apos;t beat it.
                  </p>
                )
              ) : submission.personalBest ? (
                <p>Your best yet — but not enough for the top 30. Try again.</p>
              ) : (
                <p>That didn&apos;t crack the top 30, or beat your own best. Try again.</p>
              )}
              <div className="field-row">
                <button className="btn primary" disabled={busy} onClick={handleStart}>
                  Play again
                </button>
                <Link className="btn" to="/leaderboard">
                  View leaderboard
                </Link>
              </div>
            </div>
          ) : (
            <>
              <div className="field-row">
                <div className="field">
                  <label htmlFor="playerName">Name for the leaderboard</label>
                  <input
                    id="playerName"
                    className="name-input"
                    type="text"
                    maxLength={MAX_NAME_LENGTH}
                    value={name}
                    placeholder="Your name"
                    onChange={(e) => setName(e.target.value)}
                  />
                </div>
                <button
                  className="btn primary"
                  disabled={busy || !name.trim()}
                  onClick={handleSubmitScore}
                >
                  Submit score
                </button>
                <button className="btn" disabled={busy} onClick={handleStart}>
                  Skip and play again
                </button>
              </div>
            </>
          )}
        </div>
      ) : (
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
      )}

      <div className="panel">
        <h2>Your Bets</h2>
        {state.bets.length === 0 ? (
          <p>No active bets.</p>
        ) : (
          <ul className="bet-list">
            {state.bets.map((bet) => (
              <li key={bet.id}>
                <span>
                  {bet.displayName} — ${bet.amount}
                </span>
                {!isOver && (
                  <button className="btn small" disabled={busy} onClick={() => handlePullBet(bet.id)}>
                    Pull
                  </button>
                )}
              </li>
            ))}
          </ul>
        )}
      </div>

      <div className="panel">
        <h2>Table History</h2>
        <div className="history">
          {state.history.map((line, i) => (
            <div key={i}>{line}</div>
          ))}
        </div>
      </div>
    </div>
  )
}
