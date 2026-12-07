import { screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { setSession } from '../auth/session'
import { json, mockApi } from '../test/mockApi'
import { renderRoute } from '../test/renderRoute'

const connection = { profileId: 'abc123', connectedAt: '2026-12-07T10:00:00Z' }

describe('NextDNS connection page', () => {
  beforeEach(() => {
    localStorage.clear()
    setSession({ token: 'abc', expiresAt: new Date(Date.now() + 3_600_000).toISOString() })
  })

  afterEach(() => {
    vi.unstubAllGlobals()
  })

  it('connects a profile and never shows the key again', async () => {
    const fetchMock = mockApi({
      'GET /api/nextdns/connection': () => json({}, 404),
      'PUT /api/nextdns/connection': () => json(connection),
    })
    const user = userEvent.setup()
    renderRoute('/settings/nextdns')

    await user.type(await screen.findByLabelText('Profile ID'), 'abc123')
    await user.type(screen.getByLabelText('API key'), 'secret-key')
    await user.click(screen.getByRole('button', { name: 'Connect' }))

    expect(await screen.findByRole('status')).toHaveTextContent('Connected to profile abc123')
    expect(screen.queryByDisplayValue('secret-key')).not.toBeInTheDocument()
    const put = fetchMock.mock.calls.find(([, init]) => init?.method === 'PUT')
    expect(JSON.parse(put?.[1]?.body as string)).toEqual({ profileId: 'abc123', apiKey: 'secret-key' })
  })

  it('shows the error NextDNS gives for a wrong key under the key field', async () => {
    mockApi({
      'GET /api/nextdns/connection': () => json({}, 404),
      'PUT /api/nextdns/connection': () =>
        json({ detail: 'NextDNS rejected this API key', errors: { apiKey: 'NextDNS rejected this API key' } }, 422),
    })
    const user = userEvent.setup()
    renderRoute('/settings/nextdns')

    await user.type(await screen.findByLabelText('Profile ID'), 'abc123')
    await user.type(screen.getByLabelText('API key'), 'wrong')
    await user.click(screen.getByRole('button', { name: 'Connect' }))

    expect(await screen.findByText('NextDNS rejected this API key')).toBeInTheDocument()
    expect(screen.getByLabelText('API key')).toHaveAttribute('aria-invalid', 'true')
  })

  it('tells the user when NextDNS cannot be reached', async () => {
    mockApi({
      'GET /api/nextdns/connection': () => json({}, 404),
      'PUT /api/nextdns/connection': () =>
        json({ detail: 'NextDNS could not be reached. Try again in a moment.' }, 502),
    })
    const user = userEvent.setup()
    renderRoute('/settings/nextdns')

    await user.type(await screen.findByLabelText('Profile ID'), 'abc123')
    await user.type(screen.getByLabelText('API key'), 'key')
    await user.click(screen.getByRole('button', { name: 'Connect' }))

    expect(await screen.findByRole('alert')).toHaveTextContent('NextDNS could not be reached')
  })

  it('shows an existing connection and disconnects it', async () => {
    mockApi({
      'GET /api/nextdns/connection': () => json(connection),
      'DELETE /api/nextdns/connection': () => new Response(null, { status: 204 }),
    })
    const user = userEvent.setup()
    renderRoute('/settings/nextdns')

    expect(await screen.findByRole('status')).toHaveTextContent('abc123')
    await user.click(screen.getByRole('button', { name: 'Disconnect' }))

    expect(await screen.findByLabelText('Profile ID')).toBeInTheDocument()
  })

  it('reminds users on the home page to connect NextDNS', async () => {
    mockApi({
      'GET /api/me': () => json({ id: '1', email: 'ana@example.com' }),
      'GET /api/nextdns/connection': () => json({}, 404),
    })
    renderRoute('/')

    expect(await screen.findByRole('link', { name: 'connect your NextDNS profile' })).toHaveAttribute(
      'href',
      '/settings/nextdns',
    )
  })
})
