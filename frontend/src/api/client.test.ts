import { afterEach, describe, expect, it, vi } from 'vitest'
import { ApiError, apiFetch } from './client'

describe('apiFetch', () => {
  afterEach(() => {
    vi.unstubAllGlobals()
  })

  it('parses JSON responses', async () => {
    vi.stubGlobal('fetch', vi.fn(() => Promise.resolve(new Response('{"ok":true}', { status: 200 }))))

    await expect(apiFetch<{ ok: boolean }>('/x')).resolves.toEqual({ ok: true })
  })

  it('throws an ApiError with the status on failure', async () => {
    vi.stubGlobal('fetch', vi.fn(() => Promise.resolve(new Response('', { status: 401 }))))

    await expect(apiFetch('/x')).rejects.toMatchObject({ name: 'ApiError', status: 401 })
    await expect(apiFetch('/x')).rejects.toBeInstanceOf(ApiError)
  })
})
