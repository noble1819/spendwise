const TOKEN_KEY = 'spendwise_token'
const EXPIRES_KEY = 'spendwise_expires'

export function getToken(): string | null {
  const token = localStorage.getItem(TOKEN_KEY)
  const expires = localStorage.getItem(EXPIRES_KEY)
  if (!token) return null
  if (expires && Date.parse(expires) <= Date.now()) {
    clearSession()
    return null
  }
  return token
}

export function setSession(token: string, expiresAt: string) {
  localStorage.setItem(TOKEN_KEY, token)
  localStorage.setItem(EXPIRES_KEY, expiresAt)
}

export function clearSession() {
  localStorage.removeItem(TOKEN_KEY)
  localStorage.removeItem(EXPIRES_KEY)
}

export function isAuthenticated(): boolean {
  return getToken() !== null
}
