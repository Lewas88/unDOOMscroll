import { getSession, setSession } from '../auth/session'

const DEFAULT_API_URL = 'http://localhost:8080'

export const apiUrl = (import.meta.env.VITE_API_URL ?? DEFAULT_API_URL).replace(/\/$/, '')

/** An RFC 9457 problem detail, as the backend returns it for errors. */
export interface Problem {
  detail?: string
  errors?: Record<string, string>
}

export class ApiError extends Error {
  readonly status: number
  readonly problem: Problem

  constructor(status: number, problem: Problem) {
    super(problem.detail ?? `Request failed with status ${status}`)
    this.name = 'ApiError'
    this.status = status
    this.problem = problem
  }
}

/**
 * Calls the unDOOMscroll API and parses the JSON response. Sends the session token when there is one, and clears the
 * session when the API answers 401, so the app sends the user back to the login page.
 */
export async function apiFetch<T>(path: string, init: RequestInit = {}): Promise<T> {
  const session = getSession()
  const headers = new Headers(init.headers)
  headers.set('Content-Type', 'application/json')
  if (session) {
    headers.set('Authorization', `Bearer ${session.token}`)
  }

  const response = await fetch(`${apiUrl}${path}`, { ...init, headers })

  if (!response.ok) {
    if (response.status === 401 && session) {
      setSession(null)
    }
    throw new ApiError(response.status, await readProblem(response))
  }

  if (response.status === 204) {
    return undefined as T
  }
  return (await response.json()) as T
}

async function readProblem(response: Response): Promise<Problem> {
  try {
    return (await response.json()) as Problem
  } catch {
    return {}
  }
}
