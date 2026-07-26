import { useMemo, useState } from 'react'
import {
  CartesianGrid,
  Legend,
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
const COMPARE_COLORS = ['#e0b84b', '#4caf7d', '#6ba3e0', '#d98cc0', '#d9a066']

const chartTooltip = { background: '#0f4d3a', border: '1px solid #1d6b52', color: '#f2f2ec' }
const money = (n) => `${n < 0 ? '-' : ''}$${Math.abs(Math.round(n))}`

function describeStrategy(params) {
  const parts = []
  if (Number(params.passLineAmount) > 0) parts.push(`PL ${params.passLineAmount}`)
  const places = PLACE_NUMBERS.filter((n) => Number(params.placeAmounts[n]) > 0).map(
    (n) => `${n}@${params.placeAmounts[n]}`,
  )
  if (places.length) parts.push(places.join(' '))
  return parts.join(' · ') || 'no bets'
}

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
  return buckets.map((b) => ({ label: `${Math.round(b.start)}`, count: b.count }))
}

// Merge several runs' sample trajectories into one dataset keyed by roll index, one series per run.
function buildOverlay(runs) {
  const maxLen = Math.max(0, ...runs.map((r) => r.result.sampleTrajectory.length))
  const rows = []
  for (let i = 0; i < maxLen; i++) {
    const row = { roll: i + 1 }
    for (const run of runs) {
      const v = run.result.sampleTrajectory[i]
      if (v !== undefined) row[run.label] = v
    }
    rows.push(row)
  }
  return rows
}

export default function SimulatorPage() {
  const [startingBankroll, setStartingBankroll] = useState(500)
  const [passLineAmount, setPassLineAmount] = useState(10)
  const [placeAmounts, setPlaceAmounts] = useState({ 4: 0, 5: 0, 6: 12, 8: 12, 9: 0, 10: 0 })
  const [numShooters, setNumShooters] = useState(500)
  const [maxRollsPerShooter, setMaxRollsPerShooter] = useState(150)
  const [run, setRun] = useState(null) // { label, result }
  const [savedRuns, setSavedRuns] = useState([])
  const [error, setError] = useState(null)
  const [busy, setBusy] = useState(false)

  const result = run?.result ?? null

  const trajectoryData = useMemo(
    () => (result ? result.sampleTrajectory.map((bankroll, i) => ({ roll: i + 1, bankroll })) : []),
    [result],
  )
  const histogramData = useMemo(() => (result ? buildHistogram(result.finalBankrolls) : []), [result])
  const overlayData = useMemo(() => buildOverlay(savedRuns), [savedRuns])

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
      setRun({ label: describeStrategy({ passLineAmount, placeAmounts }), result: data })
    } catch (err) {
      setError(err.message)
      setRun(null)
    } finally {
      setBusy(false)
    }
  }

  function addToComparison() {
    if (!run) return
    setSavedRuns((prev) => {
      // Keep labels unique so the overlay/legend don't collide.
      let label = run.label
      let n = 2
      while (prev.some((r) => r.label === label)) label = `${run.label} (${n++})`
      return [...prev, { id: Date.now(), label, result: run.result }]
    })
  }

  return (
    <div>
      <form className="panel" onSubmit={runSimulation}>
        <h2>Define a betting strategy</h2>
        <div className="field-row">
          <div className="field">
            <label htmlFor="sim-bankroll">Starting bankroll</label>
            <input id="sim-bankroll" type="number" min="1" value={startingBankroll}
              onChange={(e) => setStartingBankroll(e.target.value)} />
          </div>
          <div className="field">
            <label htmlFor="sim-passline">Pass Line bet (0 to skip)</label>
            <input id="sim-passline" type="number" min="0" value={passLineAmount}
              onChange={(e) => setPassLineAmount(e.target.value)} />
          </div>
        </div>

        <h3>Place bets (0 to skip a number)</h3>
        <div className="place-strategy-grid">
          {PLACE_NUMBERS.map((n) => (
            <div className="field" key={n}>
              <label htmlFor={`sim-place-${n}`}>{n}</label>
              <input id={`sim-place-${n}`} type="number" min="0" value={placeAmounts[n]}
                onChange={(e) => setPlaceAmounts({ ...placeAmounts, [n]: e.target.value })} />
            </div>
          ))}
        </div>

        <div className="field-row">
          <div className="field">
            <label htmlFor="sim-shooters">Number of shooters</label>
            <input id="sim-shooters" type="number" min="1" max="3000" value={numShooters}
              onChange={(e) => setNumShooters(e.target.value)} />
          </div>
          <div className="field">
            <label htmlFor="sim-rolls">Max rolls per shooter</label>
            <input id="sim-rolls" type="number" min="1" max="300" value={maxRollsPerShooter}
              onChange={(e) => setMaxRollsPerShooter(e.target.value)} />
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
            <div className="panel-head">
              <h2>Results — {result.numShooters} shooters</h2>
              <button className="btn small" onClick={addToComparison}>
                Save to comparison
              </button>
            </div>
            <div className="summary-grid">
              <div className="stat">
                <span className="label">House edge (empirical)</span>
                <span className="value">{result.houseEdgePercent.toFixed(2)}%</span>
              </div>
              <div className="stat">
                <span className="label">Net result (all shooters)</span>
                <span className={`value ${result.netResult < 0 ? 'value-bad' : 'value-good'}`}>
                  {money(result.netResult)}
                </span>
              </div>
              <div className="stat">
                <span className="label">Bust rate</span>
                <span className="value">{result.bustRatePercent.toFixed(1)}%</span>
              </div>
              <div className="stat">
                <span className="label">Average final bankroll</span>
                <span className="value">{money(result.averageFinalBankroll)}</span>
              </div>
              <div className="stat">
                <span className="label">Median final bankroll</span>
                <span className="value">{money(result.medianFinalBankroll)}</span>
              </div>
              <div className="stat">
                <span className="label">Best run</span>
                <span className="value">{money(result.maxFinalBankroll)}</span>
              </div>
              <div className="stat">
                <span className="label">Worst run</span>
                <span className="value">{money(result.minFinalBankroll)}</span>
              </div>
            </div>
          </div>

          <div className="panel">
            <h2>Sample bankroll trajectory (shooter #1)</h2>
            <ResponsiveContainer width="100%" height={280}>
              <LineChart data={trajectoryData}>
                <CartesianGrid strokeDasharray="3 3" stroke="#1d6b52" />
                <XAxis dataKey="roll" stroke="#b9d6c6"
                  label={{ value: 'Roll #', position: 'insideBottom', offset: -5, fill: '#b9d6c6' }} />
                <YAxis stroke="#b9d6c6" />
                <Tooltip contentStyle={chartTooltip} />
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
                <Tooltip contentStyle={chartTooltip} />
                <Bar dataKey="count" fill="#4caf7d" />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </>
      )}

      {savedRuns.length > 0 && (
        <>
          <div className="panel">
            <div className="panel-head">
              <h2>Strategy comparison</h2>
              <button className="btn small" onClick={() => setSavedRuns([])}>
                Clear
              </button>
            </div>
            <div className="table-scroll">
              <table className="help-table compare-table">
                <thead>
                  <tr>
                    <th>Strategy</th>
                    <th>House edge</th>
                    <th>Net</th>
                    <th>Bust %</th>
                    <th>Avg $</th>
                    <th>Median $</th>
                  </tr>
                </thead>
                <tbody>
                  {savedRuns.map((r, i) => (
                    <tr key={r.id}>
                      <td>
                        <span className="swatch" style={{ background: COMPARE_COLORS[i % COMPARE_COLORS.length] }} />
                        {r.label}
                      </td>
                      <td>{r.result.houseEdgePercent.toFixed(2)}%</td>
                      <td className={r.result.netResult < 0 ? 'value-bad' : 'value-good'}>
                        {money(r.result.netResult)}
                      </td>
                      <td>{r.result.bustRatePercent.toFixed(1)}%</td>
                      <td>{money(r.result.averageFinalBankroll)}</td>
                      <td>{money(r.result.medianFinalBankroll)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>

          <div className="panel">
            <h2>Trajectories compared (shooter #1 of each run)</h2>
            <ResponsiveContainer width="100%" height={300}>
              <LineChart data={overlayData}>
                <CartesianGrid strokeDasharray="3 3" stroke="#1d6b52" />
                <XAxis dataKey="roll" stroke="#b9d6c6"
                  label={{ value: 'Roll #', position: 'insideBottom', offset: -5, fill: '#b9d6c6' }} />
                <YAxis stroke="#b9d6c6" />
                <Tooltip contentStyle={chartTooltip} />
                <Legend />
                {savedRuns.map((r, i) => (
                  <Line key={r.id} type="monotone" dataKey={r.label} dot={false} strokeWidth={2}
                    stroke={COMPARE_COLORS[i % COMPARE_COLORS.length]} connectNulls />
                ))}
              </LineChart>
            </ResponsiveContainer>
          </div>
        </>
      )}
    </div>
  )
}
