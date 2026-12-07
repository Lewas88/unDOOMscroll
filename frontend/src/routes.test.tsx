import { screen } from '@testing-library/react'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { renderRoute } from './test/renderRoute'

function mockHealth(response: Response | Error) {
  const fetchMock = vi.fn(() => (response instanceof Error ? Promise.reject(response) : Promise.resolve(response)))
  vi.stubGlobal('fetch', fetchMock)
  return fetchMock
}

describe('routing', () => {
  afterEach(() => {
    vi.unstubAllGlobals()
  })

  it('shows the home page and the backend status when it is up', async () => {
    const fetchMock = mockHealth(new Response(JSON.stringify({ status: 'UP' }), { status: 200 }))

    renderRoute('/')

    expect(screen.getByRole('heading', { name: 'Take back your focus' })).toBeInTheDocument()
    expect(await screen.findByText('Backend: online')).toBeInTheDocument()
    expect(fetchMock).toHaveBeenCalledWith('http://localhost:8080/actuator/health', expect.anything())
  })

  it('tells the user when the backend is unreachable', async () => {
    mockHealth(new TypeError('Failed to fetch'))

    renderRoute('/')

    expect(await screen.findByText('Backend: unreachable')).toBeInTheDocument()
  })

  it('shows a not-found page for unknown paths', () => {
    mockHealth(new TypeError('not used'))

    renderRoute('/does-not-exist')

    expect(screen.getByRole('heading', { name: 'Page not found' })).toBeInTheDocument()
    expect(screen.getByRole('link', { name: 'Back to the home page' })).toHaveAttribute('href', '/')
  })
})
