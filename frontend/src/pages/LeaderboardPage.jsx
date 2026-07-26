import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { getLeaderboard } from '../api.js'

export default function LeaderboardPage() {
  const [entries, setEntries] = useState(null)
  const [error, setError] = useState(null)

  useEffect(() => {
    getLeaderboard().then(setEntries).catch((e) => setError(e.message))
  }, [])

  return (
    <div className="panel">
      <h2>20-Roll Challenge — Top 30</h2>
      {error && <div className="error-banner">{error}</div>}

      {entries === null && !error && <p>Loading…</p>}

      {entries !== null && entries.length === 0 && (
        <p>
          Nobody has posted a score yet. <Link to="/challenge">Be the first.</Link>
        </p>
      )}

      {entries !== null && entries.length > 0 && (
        <ol className="leaderboard">
          {entries.map((entry) => (
            <li key={`${entry.rank}-${entry.achievedAt}`}>
              <span className="rank">#{entry.rank}</span>
              <span className="name">{entry.name}</span>
              <span className="score">${entry.score}</span>
            </li>
          ))}
        </ol>
      )}

      <p className="rules">
        One row per player — your best run. Play as many times as you like; only your highest
        score holds your place.
      </p>
    </div>
  )
}
