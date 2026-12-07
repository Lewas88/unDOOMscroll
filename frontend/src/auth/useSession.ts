import { useSyncExternalStore } from 'react'
import { getSession, subscribe } from './session'

/** The current session; re-renders when the user logs in, logs out or the API rejects the token. */
export function useSession() {
  const token = useSyncExternalStore(subscribe, () => getSession()?.token ?? null)
  return token ? getSession() : null
}
