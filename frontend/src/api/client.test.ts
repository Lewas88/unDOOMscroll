import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { getSession, setSession } from '../auth/session'
import { ApiError, apiFetch } from './client'

describe('apiFetch', () => {
  beforeEach(() => {
    localStorage.clear()
  })

  afterEach(() => {
    vi.unstubAllGlobals()
  })

  it('parses JSON responses', async () => {
    vi.stubGlobal('fetch', vi.fn(() => Promise.resolve(new Response('{"ok":true}', { status: 200 }))))

    await expect(apiFetch<{ ok: boolean }>('/x')).resolves.toEqual({ ok: true })
  })

  it('throws an ApiError with the status and the problem detail', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn(() => Promise.resolve(new Response('{"detail":"Nope","errors":{"email":"Taken"}}', { status: 409 }))),
    )

    const error = await apiFetch('/x').catch((e: unknown) => e)

    expect(error).toBeInstanceOf(ApiError)
    expect(error).toMatchObject({ status: 409, message: 'Nope', problem: { errors: { email: 'Taken' } } })
  })

  it('clears the session when the API answers 401', async () => {
    setSession({ token: 'abc', expiresAt: new Date(Date.now() + 60_000).toISOString() })
    vi.stubGlobal('fetch', vi.fn(() => Promise.resolve(new Response('', { status: 401 }))))

    await expect(apiFetch('/x')).rejects.toMatchObject({ status: 401 })
    expect(getSession()).toBeNull()
  })
})
