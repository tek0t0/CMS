import { QueryClient } from '@tanstack/react-query'
import { ApiError } from './ApiError'

/** Retrying a 4xx can't help (the request itself is wrong or not allowed); retry once on 5xx or network. */
function shouldRetry(failureCount: number, error: unknown): boolean {
  if (error instanceof ApiError && error.status >= 400 && error.status < 500) {
    return false
  }
  return failureCount < 1
}

export const queryClient = new QueryClient({
  defaultOptions: {
    queries: { retry: shouldRetry },
  },
})
