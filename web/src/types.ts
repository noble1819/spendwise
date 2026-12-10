export type TransactionType = 'DEBIT' | 'CREDIT'
export type TransactionSource = 'UPI_NOTIFICATION' | 'BANK_SMS' | 'MANUAL' | 'SYNC'
export type TransactionStatus = 'CONFIRMED' | 'NEEDS_REVIEW' | 'IGNORED'

export interface Category {
  id: number
  name: string
  color: string
  icon: string
}

export interface Transaction {
  id: number
  amount: number
  type: TransactionType
  source: TransactionSource
  status: TransactionStatus
  merchant: string | null
  upiApp: string | null
  referenceId: string | null
  accountHint: string | null
  category: Category | null
  occurredAt: string
  note: string | null
  fingerprint: string
  deviceId: string
  synced: boolean
}

export interface PageResponse<T> {
  content: T[]
  page: number
  size: number
  totalElements: number
  totalPages: number
}

export interface Budget {
  id: number
  categoryId: number
  categoryName: string
  categoryColor: string
  monthKey: string
  limitAmount: number
  spent: number
  remaining: number
  percentUsed: number
}

export interface DashboardSummary {
  monthKey: string
  income: number
  expense: number
  net: number
  needsReviewCount: number
  transactionCount: number
  byCategory: { category: string; amount: number }[]
  daily: { date: string; debit: number; credit: number }[]
}
