import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { ApiError, apiFetch } from './client'

export interface Connection {
  profileId: string
  connectedAt: string
}

export interface ConnectRequest {
  profileId: string
  apiKey: string
}

const KEY = ['nextdns-connection']

/** The user's NextDNS connection, or null when there is none. */
export function useConnection() {
  return useQuery({
    queryKey: KEY,
    queryFn: async () => {
      try {
        return await apiFetch<Connection>('/api/nextdns/connection')
      } catch (error) {
        if (error instanceof ApiError && error.status === 404) {
          return null
        }
        throw error
      }
    },
  })
}

export function useConnect() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (request: ConnectRequest) =>
      apiFetch<Connection>('/api/nextdns/connection', { method: 'PUT', body: JSON.stringify(request) }),
    onSuccess: (connection) => queryClient.setQueryData(KEY, connection),
  })
}

export function useDisconnect() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: () => apiFetch<void>('/api/nextdns/connection', { method: 'DELETE' }),
    onSuccess: () => queryClient.setQueryData(KEY, null),
  })
}
