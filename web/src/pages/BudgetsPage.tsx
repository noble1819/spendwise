import { FormEvent, useEffect, useState } from 'react'
import { api } from '../api'
import { currentMonth, inr } from '../format'
import type { Budget, Category } from '../types'

export default function BudgetsPage() {
  const [month, setMonth] = useState(currentMonth())
  const [budgets, setBudgets] = useState<Budget[]>([])
  const [categories, setCategories] = useState<Category[]>([])
  const [categoryId, setCategoryId] = useState('')
  const [limitAmount, setLimitAmount] = useState('')
  const [error, setError] = useState<string | null>(null)

  const load = () => {
    Promise.all([api.budgets(month), api.categories()])
      .then(([b, c]) => {
        setBudgets(b)
        setCategories(c)
        setError(null)
      })
      .catch((err: Error) => setError(err.message))
  }

  useEffect(() => {
    load()
  }, [month])

  const onSave = async (e: FormEvent) => {
    e.preventDefault()
    try {
      await api.upsertBudget({
        categoryId: Number(categoryId),
        monthKey: month,
        limitAmount: Number(limitAmount),
      })
      setCategoryId('')
      setLimitAmount('')
      load()
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to save budget')
    }
  }

  return (
    <div>
      <div className="page-head">
        <div>
          <h1>Budgets</h1>
          <p>Monthly category limits with live spend from confirmed transactions.</p>
        </div>
        <input className="input" type="month" value={month} onChange={(e) => setMonth(e.target.value)} />
      </div>

      {error && <div className="panel empty" style={{ marginBottom: 16 }}>{error}</div>}

      <div className="grid-2">
        <section className="panel">
          <h2>This month</h2>
          <div className="list">
            {budgets.length === 0 && <div className="empty">No budgets set for {month}.</div>}
            {budgets.map((b) => (
              <div key={b.id} className="list-card" style={{ gridTemplateColumns: '1fr' }}>
                <div style={{ display: 'flex', justifyContent: 'space-between', gap: 12 }}>
                  <div>
                    <div>{b.categoryName}</div>
                    <div className="meta">
                      Spent {inr(b.spent)} of {inr(b.limitAmount)} · Remaining {inr(b.remaining)}
                    </div>
                  </div>
                  <div className="pill">{Math.round(b.percentUsed)}%</div>
                </div>
                <div className={`progress ${b.percentUsed > 100 ? 'over' : ''}`}>
                  <span style={{ width: `${Math.min(b.percentUsed, 100)}%`, background: b.categoryColor }} />
                </div>
              </div>
            ))}
          </div>
        </section>

        <form className="form-card" onSubmit={onSave}>
          <h2 style={{ margin: 0 }}>Set / update limit</h2>
          <div className="field">
            <label>Category</label>
            <select className="select" required value={categoryId} onChange={(e) => setCategoryId(e.target.value)}>
              <option value="">Select</option>
              {categories
                .filter((c) => c.name !== 'Income')
                .map((c) => (
                  <option key={c.id} value={c.id}>
                    {c.name}
                  </option>
                ))}
            </select>
          </div>
          <div className="field">
            <label>Limit (₹)</label>
            <input
              className="input"
              required
              type="number"
              min="1"
              step="1"
              value={limitAmount}
              onChange={(e) => setLimitAmount(e.target.value)}
            />
          </div>
          <button className="btn primary" type="submit">
            Save budget
          </button>
        </form>
      </div>
    </div>
  )
}
