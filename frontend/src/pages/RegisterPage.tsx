import { Link, Navigate } from 'react-router'
import { useRegister } from '../api/auth'
import { useSession } from '../auth/useSession'
import { AuthForm } from '../components/AuthForm'

export function RegisterPage() {
  const register = useRegister()
  const session = useSession()

  if (session) {
    return <Navigate to="/" replace />
  }

  return (
    <section className="auth">
      <h1>Create your account</h1>
      <AuthForm
        submitLabel="Sign up"
        pending={register.isPending}
        error={register.error}
        passwordAutoComplete="new-password"
        onSubmit={(credentials) => register.mutate(credentials)}
      />
      <p>
        Already have an account? <Link to="/login">Log in</Link>
      </p>
    </section>
  )
}
