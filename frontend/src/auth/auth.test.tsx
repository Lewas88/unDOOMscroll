import { screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { json, mockApi } from '../test/mockApi'
import { renderRoute } from '../test/renderRoute'
import { getSession, setSession } from './session'

const inOneHour = () => new Date(Date.now() + 3_600_000).toISOString()

describe('authentication', () => {
  beforeEach(() => {
    localStorage.clear()
  })

  afterEach(() => {
    vi.unstubAllGlobals()
  })

  it('sends visitors without a session to the login page', () => {
    renderRoute('/')

    expect(screen.getByRole('heading', { name: 'Log in' })).toBeInTheDocument()
  })

  it('treats an expired session as no session', () => {
    setSession({ token: 'old', expiresAt: new Date(Date.now() - 1000).toISOString() })

    renderRoute('/')

    expect(screen.getByRole('heading', { name: 'Log in' })).toBeInTheDocument()
  })

  it('logs in and shows the home page with the user', async () => {
    const fetchMock = mockApi({
      'POST /api/auth/login': () => json({ token: 'abc', expiresAt: inOneHour() }),
      'GET /api/me': () => json({ id: '1', email: 'ana@example.com' }),
      'GET /api/nextdns/connection': () => json({}, 404),
    })
    const user = userEvent.setup()
    renderRoute('/login')

    await user.type(screen.getByLabelText('Email'), 'ana@example.com')
    await user.type(screen.getByLabelText('Password'), 'correct horse battery')
    await user.click(screen.getByRole('button', { name: 'Log in' }))

    expect(await screen.findByText('Signed in as ana@example.com')).toBeInTheDocument()
    expect(getSession()?.token).toBe('abc')
    const meRequest = fetchMock.mock.calls.find(([url]) => url.toString().endsWith('/api/me'))
    expect(new Headers(meRequest?.[1]?.headers).get('Authorization')).toBe('Bearer abc')
  })

  it('shows the error when the password is wrong', async () => {
    mockApi({
      'POST /api/auth/login': () => json({ detail: 'Wrong email or password' }, 401),
    })
    const user = userEvent.setup()
    renderRoute('/login')

    await user.type(screen.getByLabelText('Email'), 'ana@example.com')
    await user.type(screen.getByLabelText('Password'), 'nope')
    await user.click(screen.getByRole('button', { name: 'Log in' }))

    expect(await screen.findByRole('alert')).toHaveTextContent('Wrong email or password')
    expect(getSession()).toBeNull()
  })

  it('shows validation errors next to each field when signing up', async () => {
    mockApi({
      'POST /api/auth/register': () =>
        json(
          {
            detail: 'Some fields are not valid',
            errors: { email: 'Enter a valid email', password: 'Password must be between 8 and 72 characters' },
          },
          400,
        ),
    })
    const user = userEvent.setup()
    renderRoute('/register')

    await user.type(screen.getByLabelText('Email'), 'nope')
    await user.type(screen.getByLabelText('Password'), 'short')
    await user.click(screen.getByRole('button', { name: 'Sign up' }))

    expect(await screen.findByText('Enter a valid email')).toBeInTheDocument()
    expect(screen.getByText('Password must be between 8 and 72 characters')).toBeInTheDocument()
    expect(screen.getByLabelText('Email')).toHaveAttribute('aria-invalid', 'true')
  })

  it('signs up and lands on the home page', async () => {
    mockApi({
      'POST /api/auth/register': () => json({ token: 'new', expiresAt: inOneHour() }, 201),
      'GET /api/me': () => json({ id: '2', email: 'new@example.com' }),
      'GET /api/nextdns/connection': () => json({}, 404),
    })
    const user = userEvent.setup()
    renderRoute('/register')

    await user.type(screen.getByLabelText('Email'), 'new@example.com')
    await user.type(screen.getByLabelText('Password'), 'correct horse battery')
    await user.click(screen.getByRole('button', { name: 'Sign up' }))

    expect(await screen.findByText('Signed in as new@example.com')).toBeInTheDocument()
  })

  it('goes back to the login page when the API rejects the token', async () => {
    setSession({ token: 'revoked', expiresAt: inOneHour() })
    mockApi({ 'GET /api/me': () => json({}, 401), 'GET /api/nextdns/connection': () => json({}, 401) })

    renderRoute('/')

    expect(await screen.findByRole('heading', { name: 'Log in' })).toBeInTheDocument()
    expect(getSession()).toBeNull()
  })

  it('logs out', async () => {
    setSession({ token: 'abc', expiresAt: inOneHour() })
    mockApi({
      'GET /api/me': () => json({ id: '1', email: 'ana@example.com' }),
      'GET /api/nextdns/connection': () => json({}, 404),
    })
    const user = userEvent.setup()
    renderRoute('/')

    await user.click(await screen.findByRole('button', { name: 'Log out' }))

    expect(screen.getByRole('heading', { name: 'Log in' })).toBeInTheDocument()
    expect(getSession()).toBeNull()
  })
})

describe('not found', () => {
  it('shows a not-found page for unknown paths', () => {
    renderRoute('/does-not-exist')

    expect(screen.getByRole('heading', { name: 'Page not found' })).toBeInTheDocument()
  })
})
