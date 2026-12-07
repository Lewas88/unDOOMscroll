import { Link, Navigate, useLocation } from 'react-router'
import { useLogin } from '../api/auth'
import { useSession } from '../auth/useSession'
import { AuthForm } from '../components/AuthForm'

export function LoginPage() {
  const login = useLogin()
  const session = useSession()
  const location = useLocation()
  const from = (location.state as { from?: string } | null)?.from ?? '/'

  if (session) {
    return <Navigate to={from} replace />
  }

  return (
    <section className="auth">
      <h1>Log in</h1>
      <AuthForm
        submitLabel="Log in"
        pending={login.isPending}
        error={login.error}
        passwordAutoComplete="current-password"
        onSubmit={(credentials) => login.mutate(credentials)}
      />
      <p>
        New to unDOOMscroll? <Link to="/register">Create an account</Link>
      </p>
    </section>
  )
}
