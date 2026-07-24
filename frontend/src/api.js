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

export function simulate(strategy) {
  return request('/api/simulate', {
    method: 'POST',
    body: JSON.stringify(strategy),
  })
}
