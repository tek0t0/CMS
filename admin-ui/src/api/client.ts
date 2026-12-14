import createClient, { type Middleware } from 'openapi-fetch'
import { userManager } from '@/auth/userManager'
import { ApiError, apiErrorFrom } from './ApiError'
import type { paths } from './schema'

/** Adds the current access token to every request (the API is a stateless JWT resource server). */
const bearerToken: Middleware = {
  async onRequest({ request }) {
    const user = await userManager.getUser()
    if (user?.access_token) {
      request.headers.set('Authorization', `Bearer ${user.access_token}`)
    }
    return request
  },
}

/**
 * Typed client for the CMS API: paths, parameters and response bodies come from the contract.
 * Relative URLs: in development the Vite proxy forwards /v1 to the API, in production Caddy does.
 */
export const api = createClient<paths>()
api.use(bearerToken)

type ApiResult<T> = { data?: T; error?: unknown; response: Response }

/**
 * Turns openapi-fetch's { data, error } result into "data or throw ApiError", the shape TanStack
 * Query expects. A network failure (server down) becomes an ApiError with status 0.
 */
export async function call<T>(request: Promise<ApiResult<T>>): Promise<T> {
  let result: ApiResult<T>
  try {
    result = await request
  } catch {
    throw new ApiError(0)
  }
  if (!result.response.ok) {
    throw apiErrorFrom(result.response, result.error)
  }
  return result.data as T
}
