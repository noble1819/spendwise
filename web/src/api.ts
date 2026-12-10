import type { Budget, Category, DashboardSummary, PageResponse, Transaction } from './types'

const BASE = '/api'

async function request<T>(path: string, init?: RequestInit): Promise<T> {
  const res = await fetch(`${BASE}${path}`, {
    headers: { 'Content-Type': 'application/json', ...(init?.headers || {}) },
    ...init,
  })
  if (!res.ok) {
    const text = await res.text()
    throw new Error(text || res.statusText)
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

export const api = {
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
  exportCsvUrl: (month?: string) =>
    `${BASE}/export/csv${month ? `?month=${month}` : ''}`,
  exportExcelUrl: (month?: string) =>
    `${BASE}/export/excel${month ? `?month=${month}` : ''}`,
}
