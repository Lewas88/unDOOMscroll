import { useState, type FormEvent } from 'react'
import { ApiError } from '../api/client'
import { useConnect, useConnection, useDisconnect } from '../api/connection'
import { Field } from '../components/Field'

export function ConnectionPage() {
  const connection = useConnection()
  const connect = useConnect()
  const disconnect = useDisconnect()
  const [editing, setEditing] = useState(false)
  const [profileId, setProfileId] = useState('')
  const [apiKey, setApiKey] = useState('')

  const problem = connect.error instanceof ApiError ? connect.error.problem : undefined
  const fieldErrors = problem?.errors ?? {}
  const formError = connect.error && !problem?.errors ? (problem?.detail ?? 'Something went wrong, try again.') : undefined

  function handleSubmit(event: FormEvent) {
    event.preventDefault()
    connect.mutate(
      { profileId, apiKey },
      {
        onSuccess: () => {
          setEditing(false)
          setApiKey('')
        },
      },
    )
  }

  if (connection.isPending) {
    return <p>Loading…</p>
  }

  const connected = connection.data
  const showForm = !connected || editing

  return (
    <section className="narrow">
      <h1>NextDNS connection</h1>
      <p className="muted">
        unDOOMscroll blocks apps through your <a href="https://nextdns.io">NextDNS</a> profile. Your API key is checked with
        NextDNS, stored encrypted and never shown again.
      </p>

      {connected && !editing && (
        <div className="card" role="status">
          <p>
            ✅ Connected to profile <strong>{connected.profileId}</strong> since{' '}
            {new Date(connected.connectedAt).toLocaleString()}
          </p>
          <div className="actions">
            <button type="button" className="button button--ghost" onClick={() => setEditing(true)}>
              Change
            </button>
            <button
              type="button"
              className="button button--danger"
              disabled={disconnect.isPending}
              onClick={() => disconnect.mutate()}
            >
              Disconnect
            </button>
          </div>
        </div>
      )}

      {showForm && (
        <form className="form" onSubmit={handleSubmit} noValidate>
          {formError && (
            <p className="form__error" role="alert">
              {formError}
            </p>
          )}
          <Field
            label="Profile ID"
            hint="The 6-character ID in your NextDNS profile's setup page, for example abc123."
            value={profileId}
            onChange={(event) => setProfileId(event.target.value)}
            error={fieldErrors.profileId}
            autoComplete="off"
          />
          <Field
            label="API key"
            hint="From your NextDNS account page, in the API section."
            type="password"
            value={apiKey}
            onChange={(event) => setApiKey(event.target.value)}
            error={fieldErrors.apiKey}
            autoComplete="off"
          />
          <div className="actions">
            <button type="submit" className="button" disabled={connect.isPending}>
              {connect.isPending ? 'Checking with NextDNS…' : 'Connect'}
            </button>
            {editing && (
              <button type="button" className="button button--ghost" onClick={() => setEditing(false)}>
                Cancel
              </button>
            )}
          </div>
        </form>
      )}
    </section>
  )
}
