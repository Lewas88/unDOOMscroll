import { Link } from 'react-router'
import { useMe } from '../api/auth'
import { useConnection } from '../api/connection'

export function HomePage() {
  const me = useMe()
  const connection = useConnection()

  return (
    <section>
      <h1>Take back your focus</h1>
      <p>Block distracting apps on a schedule, in focus sessions or after a few minutes of use.</p>
      {me.data && <p className="status">Signed in as {me.data.email}</p>}
      {connection.data === null && (
        <p className="card">
          First, <Link to="/settings/nextdns">connect your NextDNS profile</Link>.
        </p>
      )}
    </section>
  )
}
