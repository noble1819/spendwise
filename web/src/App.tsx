import { NavLink, Route, Routes, useNavigate } from 'react-router-dom'
import { clearSession } from './auth'
import RequireAuth from './components/RequireAuth'
import BudgetsPage from './pages/BudgetsPage'
import DashboardPage from './pages/DashboardPage'
import LoginPage from './pages/LoginPage'
import ReviewPage from './pages/ReviewPage'
import TransactionsPage from './pages/TransactionsPage'

function AppShell() {
  const navigate = useNavigate()

  const logout = () => {
    clearSession()
    navigate('/login', { replace: true })
  }

  return (
    <div className="app-shell">
      <aside className="sidebar">
        <div className="brand">
          <strong>PanamTrack</strong>
          <span>One dashboard. All your spending. Less manual work.</span>
        </div>
        <nav className="nav">
          <NavLink to="/" end>
            Dashboard
          </NavLink>
          <NavLink to="/transactions">Transactions</NavLink>
          <NavLink to="/review">Needs review</NavLink>
          <NavLink to="/budgets">Budgets</NavLink>
        </nav>
        <button className="btn ghost logout-btn" type="button" onClick={logout}>
          Sign out
        </button>
      </aside>
      <main className="main">
        <Routes>
          <Route path="/" element={<DashboardPage />} />
          <Route path="/transactions" element={<TransactionsPage />} />
          <Route path="/review" element={<ReviewPage />} />
          <Route path="/budgets" element={<BudgetsPage />} />
        </Routes>
      </main>
    </div>
  )
}

export default function App() {
  return (
    <Routes>
      <Route path="/login" element={<LoginPage />} />
      <Route
        path="/*"
        element={
          <RequireAuth>
            <AppShell />
          </RequireAuth>
        }
      />
    </Routes>
  )
}
