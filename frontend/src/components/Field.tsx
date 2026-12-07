import { useId, type InputHTMLAttributes } from 'react'

interface FieldProps extends InputHTMLAttributes<HTMLInputElement> {
  label: string
  error?: string
  hint?: string
}

/** A labelled input with an optional hint and error, linked for screen readers. */
export function Field({ label, error, hint, ...input }: FieldProps) {
  const id = useId()
  const describedBy = [hint && `${id}-hint`, error && `${id}-error`].filter(Boolean).join(' ') || undefined

  return (
    <div className="form__field">
      <label htmlFor={id}>{label}</label>
      <input id={id} aria-invalid={Boolean(error)} aria-describedby={describedBy} {...input} />
      {hint && (
        <span id={`${id}-hint`} className="form__hint">
          {hint}
        </span>
      )}
      {error && (
        <span id={`${id}-error`} className="form__field-error">
          {error}
        </span>
      )}
    </div>
  )
}
