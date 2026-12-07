import { useMutation, useQuery } from '@tanstack/react-query'
import { setSession, type Session } from '../auth/session'
import { apiFetch } from './client'

export interface Credentials {
  email: string
  password: string
}

export interface Me {
  id: string
  email: string
}

export function useRegister() {
  return useMutation({
    mutationFn: (credentials: Credentials) =>
      apiFetch<Session>('/api/auth/register', { method: 'POST', body: JSON.stringify(credentials) }),
    onSuccess: setSession,
  })
}

export function useLogin() {
  return useMutation({
    mutationFn: (credentials: Credentials) =>
      apiFetch<Session>('/api/auth/login', { method: 'POST', body: JSON.stringify(credentials) }),
    onSuccess: setSession,
  })
}

export function useMe() {
  return useQuery({ queryKey: ['me'], queryFn: () => apiFetch<Me>('/api/me') })
}
