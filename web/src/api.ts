import { clearSession, getToken } from './auth'
import type { Budget, Category, DashboardSummary, PageResponse, Transaction } from './types'

// Local/Docker/Netlify proxy: '/api'
// Direct cloud API (optional): set VITE_API_BASE_URL=https://your-api.onrender.com/api
const BASE = (import.meta.env.VITE_API_BASE_URL as string | undefined)?.replace(/\/$/, '') || '/api'

export class ApiError extends Error {
  status: number

  constructor(status: number, message: string) {
    super(message)
    this.status = status
  }
}

async function request<T>(path: string, init?: RequestInit): Promise<T> {
  const headers = new Headers(init?.headers || {})
  if (!headers.has('Content-Type') && init?.body) {
    headers.set('Content-Type', 'application/json')
  }
  const token = getToken()
  if (token) {
    headers.set('Authorization', `Bearer ${token}`)
  }

  const res = await fetch(`${BASE}${path}`, {
    ...init,
    headers,
  })

  if (res.status === 401 && path !== '/auth/login') {
    clearSession()
    if (window.location.pathname !== '/login') {
      window.location.assign('/login')
    }
    throw new ApiError(401, 'Authentication required')
  }

  if (!res.ok) {
    let message = res.statusText
    const text = await res.text().catch(() => '')
    if (text) {
      try {
        const body = JSON.parse(text) as { message?: string; error?: string }
        message = body.message || body.error || text
      } catch {
        message = text
      }
    }
    throw new ApiError(res.status, message)
  }

  if (res.status === 204) {
    return undefined as T
  }

  const contentType = res.headers.get('content-type') || ''
  if (!contentType.includes('application/json')) {
    return undefined as T
  }
  return res.json() as Promise<T>
}

export async function downloadExport(kind: 'csv' | 'excel', month?: string) {
  const path = kind === 'csv' ? '/export/csv' : '/export/excel'
  const qs = month ? `?month=${month}` : ''
  const token = getToken()
  const res = await fetch(`${BASE}${path}${qs}`, {
    headers: token ? { Authorization: `Bearer ${token}` } : {},
  })
  if (res.status === 401) {
    clearSession()
    window.location.assign('/login')
    throw new ApiError(401, 'Authentication required')
  }
  if (!res.ok) {
    throw new ApiError(res.status, 'Export failed')
  }
  const blob = await res.blob()
  const disposition = res.headers.get('Content-Disposition') || ''
  const match = disposition.match(/filename="?([^"]+)"?/)
  const filename = match?.[1] || `panamtrack.${kind === 'csv' ? 'csv' : 'xlsx'}`
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = filename
  a.click()
  URL.revokeObjectURL(url)
}

export const api = {
  login: (username: string, password: string) =>
    request<{ token: string; expiresAt: string }>('/auth/login', {
      method: 'POST',
      body: JSON.stringify({ username, password }),
    }),
  health: () => request<{ status: string }>('/health'),
  dashboard: (month?: string) =>
    request<DashboardSummary>(`/dashboard${month ? `?month=${month}` : ''}`),
  categories: () => request<Category[]>('/categories'),
  budgets: (month?: string) =>
    request<Budget[]>(`/budgets${month ? `?month=${month}` : ''}`),
  upsertBudget: (body: { categoryId: number; monthKey: string; limitAmount: number }) =>
    request<Budget>('/budgets', { method: 'POST', body: JSON.stringify(body) }),
  transactions: (params: Record<string, string | number | undefined> = {}) => {
    const q = new URLSearchParams()
    Object.entries(params).forEach(([k, v]) => {
      if (v !== undefined && v !== '') q.set(k, String(v))
    })
    const qs = q.toString()
    return request<PageResponse<Transaction>>(`/transactions${qs ? `?${qs}` : ''}`)
  },
  createManual: (body: {
    amount: number
    type: 'DEBIT' | 'CREDIT'
    merchant?: string
    categoryId?: number
    occurredAt?: string
    note?: string
  }) => request<Transaction>('/transactions/manual', { method: 'POST', body: JSON.stringify(body) }),
  review: (id: number, body: { categoryId?: number; merchant?: string; note?: string; ignore: boolean }) =>
    request<Transaction>(`/transactions/${id}/review`, { method: 'POST', body: JSON.stringify(body) }),
  deleteTransaction: (id: number) =>
    request<void>(`/transactions/${id}`, { method: 'DELETE' }),
  downloadExport,
}
