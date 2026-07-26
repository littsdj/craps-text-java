// Empty by default so the app calls the API on its own origin (/api/...). In production the
// frontend is served from the Spring Boot jar, so same-origin "just works". For local dev,
// vite.config.js proxies /api to the backend on :8080. Set VITE_API_BASE only for a split
// deployment where the API lives on a different origin.
const API_BASE = import.meta.env.VITE_API_BASE ?? ''

async function request(path, options) {
  const res = await fetch(`${API_BASE}${path}`, {
    headers: { 'Content-Type': 'application/json' },
    ...options,
  })
  if (!res.ok) {
    const body = await res.json().catch(() => ({}))
    throw new Error(body.error || `Request failed with status ${res.status}`)
  }
  // 204 No Content (e.g. DELETE) has no body to parse.
  if (res.status === 204) {
    return null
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

export function deleteGame(id) {
  return request(`/api/games/${id}`, { method: 'DELETE' })
}

// --- 20-Roll Challenge ---
// No starting bankroll here: the challenge fixes it server-side so scores stay comparable.

export function startChallenge() {
  return request('/api/challenge', { method: 'POST' })
}

export function getChallenge(id) {
  return request(`/api/challenge/${id}`)
}

export function placeChallengeBet(id, type, number, amount) {
  return request(`/api/challenge/${id}/bets`, {
    method: 'POST',
    body: JSON.stringify({ type, number, amount }),
  })
}

export function pullChallengeBet(id, betId) {
  return request(`/api/challenge/${id}/bets/${betId}`, { method: 'DELETE' })
}

export function rollChallenge(id) {
  return request(`/api/challenge/${id}/roll`, { method: 'POST' })
}

// Only the name goes up - the server scores the run from its own copy of the session.
export function submitScore(id, name) {
  return request(`/api/challenge/${id}/score`, {
    method: 'POST',
    body: JSON.stringify({ name }),
  })
}

export function getLeaderboard() {
  return request('/api/leaderboard')
}

export function simulate(strategy) {
  return request('/api/simulate', {
    method: 'POST',
    body: JSON.stringify(strategy),
  })
}
