import { useMemo, useState } from 'react'
import {
  CartesianGrid,
  Line,
  LineChart,
  Bar,
  BarChart,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts'
import { simulate } from '../api.js'

const PLACE_NUMBERS = [4, 5, 6, 8, 9, 10]

function buildHistogram(values, bucketCount = 16) {
  if (values.length === 0) return []
  const min = Math.min(...values)
  const max = Math.max(...values)
  if (min === max) return [{ label: String(min), count: values.length }]
  const width = (max - min) / bucketCount
  const buckets = Array.from({ length: bucketCount }, (_, i) => ({
    start: min + i * width,
    end: min + (i + 1) * width,
    count: 0,
  }))
  for (const v of values) {
    const idx = Math.min(bucketCount - 1, Math.floor((v - min) / width))
    buckets[idx].count += 1
  }
  return buckets.map((b) => ({
    label: `${Math.round(b.start)}`,
    count: b.count,
  }))
}

export default function SimulatorPage() {
  const [startingBankroll, setStartingBankroll] = useState(500)
  const [passLineAmount, setPassLineAmount] = useState(10)
  const [placeAmounts, setPlaceAmounts] = useState({ 4: 0, 5: 0, 6: 12, 8: 12, 9: 0, 10: 0 })
  const [numShooters, setNumShooters] = useState(500)
  const [maxRollsPerShooter, setMaxRollsPerShooter] = useState(150)
  const [result, setResult] = useState(null)
  const [error, setError] = useState(null)
  const [busy, setBusy] = useState(false)

  const trajectoryData = useMemo(
    () => (result ? result.sampleTrajectory.map((bankroll, i) => ({ roll: i + 1, bankroll })) : []),
    [result],
  )
  const histogramData = useMemo(
    () => (result ? buildHistogram(result.finalBankrolls) : []),
    [result],
  )

  async function runSimulation(e) {
    e.preventDefault()
    setBusy(true)
    setError(null)
    try {
      const placeBets = Object.fromEntries(
        Object.entries(placeAmounts).filter(([, amount]) => Number(amount) > 0),
      )
      const data = await simulate({
        startingBankroll: Number(startingBankroll),
        passLineAmount: Number(passLineAmount),
        placeBets,
        numShooters: Number(numShooters),
        maxRollsPerShooter: Number(maxRollsPerShooter),
      })
      setResult(data)
    } catch (err) {
      setError(err.message)
      setResult(null)
    } finally {
      setBusy(false)
    }
  }

  return (
    <div>
      <form className="panel" onSubmit={runSimulation}>
        <h2>Define a betting strategy</h2>
        <div className="field-row">
          <div className="field">
            <label htmlFor="sim-bankroll">Starting bankroll</label>
            <input
              id="sim-bankroll"
              type="number"
              min="1"
              value={startingBankroll}
              onChange={(e) => setStartingBankroll(e.target.value)}
            />
          </div>
          <div className="field">
            <label htmlFor="sim-passline">Pass Line bet (0 to skip)</label>
            <input
              id="sim-passline"
              type="number"
              min="0"
              value={passLineAmount}
              onChange={(e) => setPassLineAmount(e.target.value)}
            />
          </div>
        </div>

        <h3>Place bets (0 to skip a number)</h3>
        <div className="place-strategy-grid">
          {PLACE_NUMBERS.map((n) => (
            <div className="field" key={n}>
              <label htmlFor={`sim-place-${n}`}>{n}</label>
              <input
                id={`sim-place-${n}`}
                type="number"
                min="0"
                value={placeAmounts[n]}
                onChange={(e) => setPlaceAmounts({ ...placeAmounts, [n]: e.target.value })}
              />
            </div>
          ))}
        </div>

        <div className="field-row">
          <div className="field">
            <label htmlFor="sim-shooters">Number of shooters</label>
            <input
              id="sim-shooters"
              type="number"
              min="1"
              max="3000"
              value={numShooters}
              onChange={(e) => setNumShooters(e.target.value)}
            />
          </div>
          <div className="field">
            <label htmlFor="sim-rolls">Max rolls per shooter</label>
            <input
              id="sim-rolls"
              type="number"
              min="1"
              max="300"
              value={maxRollsPerShooter}
              onChange={(e) => setMaxRollsPerShooter(e.target.value)}
            />
          </div>
          <button className="btn primary" type="submit" disabled={busy}>
            {busy ? 'Running…' : 'Run Simulation'}
          </button>
        </div>

        {error && <div className="error-banner">{error}</div>}
      </form>

      {result && (
        <>
          <div className="panel">
            <h2>Results — {result.numShooters} shooters</h2>
            <div className="summary-grid">
              <div className="stat">
                <span className="label">Bust rate</span>
                <span className="value">{result.bustRatePercent.toFixed(1)}%</span>
              </div>
              <div className="stat">
                <span className="label">Average final bankroll</span>
                <span className="value">${result.averageFinalBankroll.toFixed(0)}</span>
              </div>
              <div className="stat">
                <span className="label">Median final bankroll</span>
                <span className="value">${result.medianFinalBankroll}</span>
              </div>
              <div className="stat">
                <span className="label">Best run</span>
                <span className="value">${result.maxFinalBankroll}</span>
              </div>
              <div className="stat">
                <span className="label">Worst run</span>
                <span className="value">${result.minFinalBankroll}</span>
              </div>
            </div>
          </div>

          <div className="panel">
            <h2>Sample bankroll trajectory (shooter #1)</h2>
            <ResponsiveContainer width="100%" height={280}>
              <LineChart data={trajectoryData}>
                <CartesianGrid strokeDasharray="3 3" stroke="#1d6b52" />
                <XAxis dataKey="roll" stroke="#b9d6c6" label={{ value: 'Roll #', position: 'insideBottom', offset: -5, fill: '#b9d6c6' }} />
                <YAxis stroke="#b9d6c6" />
                <Tooltip contentStyle={{ background: '#0f4d3a', border: '1px solid #1d6b52', color: '#f2f2ec' }} />
                <Line type="monotone" dataKey="bankroll" stroke="#e0b84b" dot={false} strokeWidth={2} />
              </LineChart>
            </ResponsiveContainer>
          </div>

          <div className="panel">
            <h2>Final bankroll distribution (all shooters)</h2>
            <ResponsiveContainer width="100%" height={280}>
              <BarChart data={histogramData}>
                <CartesianGrid strokeDasharray="3 3" stroke="#1d6b52" />
                <XAxis dataKey="label" stroke="#b9d6c6" />
                <YAxis stroke="#b9d6c6" />
                <Tooltip contentStyle={{ background: '#0f4d3a', border: '1px solid #1d6b52', color: '#f2f2ec' }} />
                <Bar dataKey="count" fill="#4caf7d" />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </>
      )}
    </div>
  )
}
