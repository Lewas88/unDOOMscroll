import { useHealth } from '../api/health'

export function HomePage() {
  const health = useHealth()

  return (
    <section>
      <h1>Take back your focus</h1>
      <p>Block distracting apps on a schedule, in focus sessions or after a few minutes of use.</p>
      <p className="status" role="status">
        Backend:{' '}
        {health.isPending ? 'checking…' : health.isError ? 'unreachable' : health.data.status === 'UP' ? 'online' : 'degraded'}
      </p>
    </section>
  )
}
