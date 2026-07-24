const API_BASE = import.meta.env.VITE_API_BASE || 'http://localhost:8080'

async function request(path, options) {
  const res = await fetch(`${API_BASE}${path}`, {
    headers: { 'Content-Type': 'application/json' },
    ...options,
  })
  if (!res.ok) {
    const body = await res.json().catch(() => ({}))
    throw new Error(body.error || `Request failed with status ${res.status}`)
  }
  return res.json()
}

export function createGame(startingBankroll) {
  return request('/api/games', {
    method: 'POST',
    body: JSON.stringify({ startingBankroll }),
  })
}

export function getGame(id) {
  return request(`/api/games/${id}`)
}

export function placeBet(id, type, number, amount) {
  return request(`/api/games/${id}/bets`, {
    method: 'POST',
    body: JSON.stringify({ type, number, amount }),
  })
}

export function pullBet(id, betId) {
  return request(`/api/games/${id}/bets/${betId}`, { method: 'DELETE' })
}

export function roll(id) {
  return request(`/api/games/${id}/roll`, { method: 'POST' })
}

export function simulate(strategy) {
  return request('/api/simulate', {
    method: 'POST',
    body: JSON.stringify(strategy),
  })
}
