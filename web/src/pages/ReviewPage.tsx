import { useEffect, useState } from 'react'
import { api } from '../api'
import { formatDateTime, inrExact } from '../format'
import type { Category, Transaction } from '../types'

export default function ReviewPage() {
  const [items, setItems] = useState<Transaction[]>([])
  const [categories, setCategories] = useState<Category[]>([])
  const [drafts, setDrafts] = useState<Record<number, { merchant: string; categoryId: string }>>({})
  const [error, setError] = useState<string | null>(null)

  const load = () => {
    Promise.all([
      api.transactions({ status: 'NEEDS_REVIEW', page: 0, size: 50 }),
      api.categories(),
    ])
      .then(([page, cats]) => {
        setItems(page.content)
        setCategories(cats)
        const next: Record<number, { merchant: string; categoryId: string }> = {}
        page.content.forEach((txn) => {
          next[txn.id] = {
            merchant: txn.merchant || '',
            categoryId: txn.category?.id ? String(txn.category.id) : '',
          }
        })
        setDrafts(next)
        setError(null)
      })
      .catch((err: Error) => setError(err.message))
  }

  useEffect(() => {
    load()
  }, [])

  const save = async (id: number, ignore = false) => {
    const draft = drafts[id] || { merchant: '', categoryId: '' }
    try {
      await api.review(id, {
        ignore,
        merchant: draft.merchant || undefined,
        categoryId: draft.categoryId ? Number(draft.categoryId) : undefined,
      })
      load()
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Review failed')
    }
  }

  return (
    <div>
      <div className="page-head">
        <div>
          <h1>Needs review</h1>
          <p>Unrecognized UPI or SMS payloads land here instead of being ignored.</p>
        </div>
      </div>

      {error && <div className="panel empty" style={{ marginBottom: 16 }}>{error}</div>}

      <div className="list">
        {items.length === 0 && <div className="panel empty">All caught up — nothing to review.</div>}
        {items.map((txn) => (
          <div key={txn.id} className="list-card" style={{ gridTemplateColumns: '1fr' }}>
            <div style={{ display: 'flex', justifyContent: 'space-between', gap: 12, flexWrap: 'wrap' }}>
              <div>
                <div>{txn.merchant || 'UPI payment · Merchant unknown'}</div>
                <div className="meta">
                  {txn.upiApp || txn.source} · {formatDateTime(txn.occurredAt)}
                </div>
                {txn.note && <div className="meta">{txn.note}</div>}
                {!txn.note && (
                  <div className="meta">Notification received · assign a category to confirm</div>
                )}
              </div>
              <div className="amount debit">{inrExact(txn.amount)}</div>
            </div>
            <div className="review-actions">
              <input
                className="input"
                placeholder="Merchant name"
                value={drafts[txn.id]?.merchant || ''}
                onChange={(e) =>
                  setDrafts({
                    ...drafts,
                    [txn.id]: { ...drafts[txn.id], merchant: e.target.value, categoryId: drafts[txn.id]?.categoryId || '' },
                  })
                }
              />
              <select
                className="select"
                value={drafts[txn.id]?.categoryId || ''}
                onChange={(e) =>
                  setDrafts({
                    ...drafts,
                    [txn.id]: { ...drafts[txn.id], categoryId: e.target.value, merchant: drafts[txn.id]?.merchant || '' },
                  })
                }
              >
                <option value="">Choose expense category</option>
                {categories.map((c) => (
                  <option key={c.id} value={c.id}>
                    {c.name}
                  </option>
                ))}
              </select>
              <button className="btn primary" type="button" onClick={() => save(txn.id, false)}>
                Save category
              </button>
              <button className="btn danger" type="button" onClick={() => save(txn.id, true)}>
                Ignore
              </button>
            </div>
          </div>
        ))}
      </div>
    </div>
  )
}
