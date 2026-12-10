import { useEffect, useState } from 'react'
import {
  Area,
  AreaChart,
  CartesianGrid,
  Cell,
  Pie,
  PieChart,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts'
import { api, downloadExport } from '../api'
import { currentMonth, formatDateTime, inr } from '../format'
import type { DashboardSummary, Transaction } from '../types'

export default function DashboardPage() {
  const [month, setMonth] = useState(currentMonth())
  const [summary, setSummary] = useState<DashboardSummary | null>(null)
  const [recent, setRecent] = useState<Transaction[]>([])
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    let cancelled = false
    Promise.all([
      api.dashboard(month),
      api.transactions({ page: 0, size: 6, status: 'CONFIRMED' }),
    ])
      .then(([dash, txns]) => {
        if (cancelled) return
        setSummary(dash)
        setRecent(txns.content)
        setError(null)
      })
      .catch((err: Error) => {
        if (!cancelled) setError(err.message || 'Failed to load dashboard')
      })
    return () => {
      cancelled = true
    }
  }, [month])

  return (
    <div>
      <div className="page-head">
        <div>
          <h1>Monthly pulse</h1>
          <p>UPI + SMS + cash in one place. Capture offline, sync when online.</p>
        </div>
        <div className="toolbar">
          <input
            className="input"
            type="month"
            value={month}
            onChange={(e) => setMonth(e.target.value)}
          />
          <button className="btn" type="button" onClick={() => downloadExport('csv', month)}>
            Export CSV
          </button>
          <button className="btn primary" type="button" onClick={() => downloadExport('excel', month)}>
            Export Excel
          </button>
        </div>
      </div>

      {error && <div className="panel empty">{error}. Is the API running on :8080?</div>}

      {summary && (
        <>
          <div className="stats">
            <div className="stat income">
              <label>Income</label>
              <strong>{inr(summary.income)}</strong>
            </div>
            <div className="stat expense">
              <label>Expense</label>
              <strong>{inr(summary.expense)}</strong>
            </div>
            <div className="stat">
              <label>Net</label>
              <strong>{inr(summary.net)}</strong>
            </div>
            <div className="stat review">
              <label>Needs review</label>
              <strong>{summary.needsReviewCount}</strong>
            </div>
          </div>

          <div className="grid-2">
            <section className="panel">
              <h2>Daily spend</h2>
              <div className="chart-wrap">
                <ResponsiveContainer width="100%" height="100%">
                  <AreaChart data={summary.daily}>
                    <defs>
                      <linearGradient id="debitFill" x1="0" y1="0" x2="0" y2="1">
                        <stop offset="0%" stopColor="#0f6b5c" stopOpacity={0.35} />
                        <stop offset="100%" stopColor="#0f6b5c" stopOpacity={0.02} />
                      </linearGradient>
                    </defs>
                    <CartesianGrid stroke="rgba(28,25,20,0.08)" vertical={false} />
                    <XAxis
                      dataKey="date"
                      tickFormatter={(v) => String(v).slice(8)}
                      tick={{ fill: '#6b6458', fontSize: 12 }}
                      axisLine={false}
                      tickLine={false}
                    />
                    <YAxis
                      tick={{ fill: '#6b6458', fontSize: 12 }}
                      axisLine={false}
                      tickLine={false}
                      width={48}
                    />
                    <Tooltip formatter={(value) => inr(Number(value ?? 0))} />
                    <Area
                      type="monotone"
                      dataKey="debit"
                      stroke="#0f6b5c"
                      fill="url(#debitFill)"
                      strokeWidth={2}
                    />
                  </AreaChart>
                </ResponsiveContainer>
              </div>
            </section>

            <section className="panel">
              <h2>By category</h2>
              <div className="chart-wrap">
                {summary.byCategory.length === 0 ? (
                  <div className="empty">No categorized spend yet.</div>
                ) : (
                  <ResponsiveContainer width="100%" height="100%">
                    <PieChart>
                      <Pie
                        data={summary.byCategory}
                        dataKey="amount"
                        nameKey="category"
                        innerRadius={55}
                        outerRadius={95}
                        paddingAngle={3}
                      >
                        {summary.byCategory.map((entry, index) => (
                          <Cell
                            key={entry.category}
                            fill={['#0f6b5c', '#b45309', '#1d4ed8', '#9d174d', '#334155', '#047857'][index % 6]}
                          />
                        ))}
                      </Pie>
                      <Tooltip formatter={(value) => inr(Number(value ?? 0))} />
                    </PieChart>
                  </ResponsiveContainer>
                )}
              </div>
              <div className="list" style={{ marginTop: 8 }}>
                {summary.byCategory.slice(0, 5).map((row) => (
                  <div key={row.category} className="list-card" style={{ boxShadow: 'none' }}>
                    <div>{row.category}</div>
                    <div className="amount debit">{inr(row.amount)}</div>
                  </div>
                ))}
              </div>
            </section>
          </div>

          <section className="panel" style={{ marginTop: 16 }}>
            <h2>Recent confirmed</h2>
            <div className="list">
              {recent.map((txn) => (
                <div key={txn.id} className="list-card">
                  <div>
                    <div>{txn.merchant || 'Unknown merchant'}</div>
                    <div className="meta">
                      {txn.upiApp || txn.source} · {txn.category?.name || 'Uncategorized'} ·{' '}
                      {formatDateTime(txn.occurredAt)}
                    </div>
                  </div>
                  <div className={`amount ${txn.type === 'DEBIT' ? 'debit' : 'credit'}`}>
                    {txn.type === 'DEBIT' ? '-' : '+'}
                    {inr(txn.amount)}
                  </div>
                </div>
              ))}
            </div>
          </section>
        </>
      )}
    </div>
  )
}
