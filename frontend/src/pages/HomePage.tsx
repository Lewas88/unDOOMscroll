import { useMe } from '../api/auth'

export function HomePage() {
  const me = useMe()

  return (
    <section>
      <h1>Take back your focus</h1>
      <p>Block distracting apps on a schedule, in focus sessions or after a few minutes of use.</p>
      {me.data && <p className="status">Signed in as {me.data.email}</p>}
    </section>
  )
}
