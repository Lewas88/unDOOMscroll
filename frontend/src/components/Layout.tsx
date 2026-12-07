import { Link, NavLink, Outlet } from 'react-router'
import { setSession } from '../auth/session'
import { useSession } from '../auth/useSession'

export function Layout() {
  const session = useSession()

  return (
    <div className="layout">
      <header className="layout__header">
        <Link to="/" className="layout__brand">
          🛡️ unDOOMscroll
        </Link>
        {session && (
          <nav className="layout__nav">
            <NavLink to="/settings/nextdns">NextDNS</NavLink>
            <button type="button" className="button button--ghost" onClick={() => setSession(null)}>
              Log out
            </button>
          </nav>
        )}
      </header>
      <main className="layout__main">
        <Outlet />
      </main>
    </div>
  )
}
