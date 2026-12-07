import { useId, useState, type FormEvent } from 'react'
import { ApiError } from '../api/client'
import type { Credentials } from '../api/auth'

interface AuthFormProps {
  submitLabel: string
  pending: boolean
  error: unknown
  passwordAutoComplete: 'current-password' | 'new-password'
  onSubmit: (credentials: Credentials) => void
}

export function AuthForm({ submitLabel, pending, error, passwordAutoComplete, onSubmit }: AuthFormProps) {
  const id = useId()
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')

  const problem = error instanceof ApiError ? error.problem : undefined
  const fieldErrors = problem?.errors ?? {}
  const formError = error && !problem?.errors ? (problem?.detail ?? 'Something went wrong, try again.') : undefined

  function handleSubmit(event: FormEvent) {
    event.preventDefault()
    onSubmit({ email, password })
  }

  return (
    <form className="form" onSubmit={handleSubmit} noValidate>
      {formError && (
        <p className="form__error" role="alert">
          {formError}
        </p>
      )}
      <div className="form__field">
        <label htmlFor={`${id}-email`}>Email</label>
        <input
          id={`${id}-email`}
          type="email"
          autoComplete="email"
          value={email}
          onChange={(event) => setEmail(event.target.value)}
          aria-invalid={Boolean(fieldErrors.email)}
          aria-describedby={fieldErrors.email ? `${id}-email-error` : undefined}
        />
        {fieldErrors.email && (
          <span id={`${id}-email-error`} className="form__field-error">
            {fieldErrors.email}
          </span>
        )}
      </div>
      <div className="form__field">
        <label htmlFor={`${id}-password`}>Password</label>
        <input
          id={`${id}-password`}
          type="password"
          autoComplete={passwordAutoComplete}
          value={password}
          onChange={(event) => setPassword(event.target.value)}
          aria-invalid={Boolean(fieldErrors.password)}
          aria-describedby={fieldErrors.password ? `${id}-password-error` : undefined}
        />
        {fieldErrors.password && (
          <span id={`${id}-password-error`} className="form__field-error">
            {fieldErrors.password}
          </span>
        )}
      </div>
      <button type="submit" className="button" disabled={pending}>
        {pending ? 'Please wait…' : submitLabel}
      </button>
    </form>
  )
}
