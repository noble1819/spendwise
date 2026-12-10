import { FormEvent, useEffect, useState } from 'react'
import { api } from '../api'
import { currentMonth, formatDateTime, inrExact } from '../format'
import type { Category, Transaction } from '../types'

export default function TransactionsPage() {
  const [items, setItems] = useState<Transaction[]>([])
  const [categories, setCategories] = useState<Category[]>([])
  const [q, setQ] = useState('')
  const [type, setType] = useState('')
  const [error, setError] = useState<string | null>(null)
  const [form, setForm] = useState({
    amount: '',
    type: 'DEBIT' as 'DEBIT' | 'CREDIT',
    merchant: '',
    categoryId: '',
    note: '',
  })

  const load = () => {
    api
      .transactions({
        page: 0,
        size: 50,
        status: 'CONFIRMED',
        q,
        type: type || undefined,
      })
      .then((page) => {
        setItems(page.content)
        setError(null)
      })
      .catch((err: Error) => setError(err.message))
  }

  useEffect(() => {
    api.categories().then(setCategories).catch(() => undefined)
    load()
  }, [])

  const onCreate = async (e: FormEvent) => {
    e.preventDefault()
    try {
      await api.createManual({
        amount: Number(form.amount),
        type: form.type,
        merchant: form.merchant || undefined,
        categoryId: form.categoryId ? Number(form.categoryId) : undefined,
        note: form.note || undefined,
        occurredAt: new Date().toISOString().slice(0, 19),
      })
      setForm({ amount: '', type: 'DEBIT', merchant: '', categoryId: '', note: '' })
      load()
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to add expense')
    }
  }

  return (
    <div>
      <div className="page-head">
        <div>
          <h1>Transactions</h1>
          <p>Confirmed history from UPI notifications, bank SMS, and cash.</p>
        </div>
        <div className="toolbar">
          <input className="input" placeholder="Search merchant / UPI / ref" value={q} onChange={(e) => setQ(e.target.value)} />
          <select className="select" value={type} onChange={(e) => setType(e.target.value)}>
            <option value="">All types</option>
            <option value="DEBIT">Debit</option>
            <option value="CREDIT">Credit</option>
          </select>
          <button className="btn primary" type="button" onClick={load}>
            Filter
          </button>
        </div>
      </div>

      {error && <div className="panel empty" style={{ marginBottom: 16 }}>{error}</div>}

      <div className="grid-2">
        <section className="panel">
          <h2>History · {currentMonth()}</h2>
          <div className="list">
            {items.length === 0 && <div className="empty">No transactions yet.</div>}
            {items.map((txn) => (
              <div key={txn.id} className="list-card">
                <div>
                  <div>{txn.merchant || 'Unknown'}</div>
                  <div className="meta">
                    <span className="pill dot" style={{ ['--dot' as string]: txn.category?.color || '#57534e' }}>
                      {txn.category?.name || 'Others'}
                    </span>{' '}
                    {txn.upiApp || txn.source} · {formatDateTime(txn.occurredAt)}
                  </div>
                </div>
                <div className={`amount ${txn.type === 'DEBIT' ? 'debit' : 'credit'}`}>
                  {txn.type === 'DEBIT' ? '-' : '+'}
                  {inrExact(txn.amount)}
                </div>
              </div>
            ))}
          </div>
        </section>

        <form className="form-card" onSubmit={onCreate}>
          <h2 style={{ margin: 0 }}>Add cash / manual</h2>
          <div className="form-row">
            <div className="field">
              <label>Amount (₹)</label>
              <input
                className="input"
                required
                type="number"
                min="0.01"
                step="0.01"
                value={form.amount}
                onChange={(e) => setForm({ ...form, amount: e.target.value })}
              />
            </div>
            <div className="field">
              <label>Type</label>
              <select
                className="select"
                value={form.type}
                onChange={(e) => setForm({ ...form, type: e.target.value as 'DEBIT' | 'CREDIT' })}
              >
                <option value="DEBIT">Expense</option>
                <option value="CREDIT">Income</option>
              </select>
            </div>
          </div>
          <div className="field">
            <label>Merchant</label>
            <input
              className="input"
              value={form.merchant}
              onChange={(e) => setForm({ ...form, merchant: e.target.value })}
              placeholder="Tea stall, rent, etc."
            />
          </div>
          <div className="field">
            <label>Category</label>
            <select
              className="select"
              value={form.categoryId}
              onChange={(e) => setForm({ ...form, categoryId: e.target.value })}
            >
              <option value="">Auto</option>
              {categories.map((c) => (
                <option key={c.id} value={c.id}>
                  {c.name}
                </option>
              ))}
            </select>
          </div>
          <div className="field">
            <label>Note</label>
            <input
              className="input"
              value={form.note}
              onChange={(e) => setForm({ ...form, note: e.target.value })}
            />
          </div>
          <button className="btn primary" type="submit">
            Save expense
          </button>
        </form>
      </div>
    </div>
  )
}
