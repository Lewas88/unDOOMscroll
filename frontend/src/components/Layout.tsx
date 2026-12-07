import { Link, Outlet } from 'react-router'
import { setSession } from '../auth/session'
import { useSession } from '../auth/useSession'

export function Layout() {
  const session = useSession()

  return (
    <div className="layout">
      <header className="layout__header">
        <Link to="/" className="layout__brand">
          🛡️ Unscroll
        </Link>
        {session && (
          <button type="button" className="button button--ghost" onClick={() => setSession(null)}>
            Log out
          </button>
        )}
      </header>
      <main className="layout__main">
        <Outlet />
      </main>
    </div>
  )
}
