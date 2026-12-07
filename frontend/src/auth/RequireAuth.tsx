import { Navigate, Outlet, useLocation } from 'react-router'
import { useSession } from './useSession'

/** Renders the child routes only for a signed-in user; otherwise sends them to the login page. */
export function RequireAuth() {
  const session = useSession()
  const location = useLocation()

  if (!session) {
    return <Navigate to="/login" replace state={{ from: location.pathname }} />
  }
  return <Outlet />
}
