import { useQuery } from '@tanstack/react-query'
import { api, call } from './client'

/**
 * Who the caller is: organization, role and plan. The first call of a new user also provisions
 * their organization on the server, so the app calls it right after login.
 */
export function useMe() {
  return useQuery({
    queryKey: ['me'],
    queryFn: () => call(api.GET('/v1/admin/me')),
    staleTime: 5 * 60 * 1000,
  })
}
