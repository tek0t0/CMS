import { strings } from '@/strings'
import type { ErrorCode, Problem } from './types'

type FieldError = NonNullable<Problem['errors']>[number]

/** A failed API call: the HTTP status plus the Problem Details body (RFC 9457) when there was one. */
export class ApiError extends Error {
  /** HTTP status; 0 when the server could not be reached at all. */
  readonly status: number
  /** Stable error code from the contract; undefined when the body was not Problem Details. */
  readonly code: string | undefined
  /** Field-level errors, only with code VALIDATION_FAILED. */
  readonly fieldErrors: FieldError[]

  constructor(status: number, problem?: Partial<Problem>) {
    super(problem?.detail ?? `HTTP ${status}`)
    this.name = 'ApiError'
    this.status = status
    this.code = problem?.code
    this.fieldErrors = problem?.errors ?? []
  }
}

/** Builds an ApiError from a non-2xx response; the body may be anything (e.g. a proxy error page). */
export function apiErrorFrom(response: Response, body: unknown): ApiError {
  const problem = isProblem(body) ? body : undefined
  return new ApiError(response.status, problem)
}

function isProblem(body: unknown): body is Partial<Problem> {
  return typeof body === 'object' && body !== null && 'code' in body
}

/** A readable sentence for any error, for display in the UI. */
export function messageFor(error: unknown): string {
  if (error instanceof ApiError) {
    // 0: no response at all. 502-504: a proxy (Caddy) answered because the API is down.
    if (error.status === 0 || (error.status >= 502 && error.status <= 504 && !error.code)) {
      return strings.errors.network
    }
    if (error.code && isKnownCode(error.code)) {
      return strings.errors.byCode[error.code]
    }
    // Unknown or missing code: a generic error of the given status (contract rule).
    return error.status === 401 ? strings.errors.byCode.UNAUTHENTICATED : strings.errors.unexpected
  }
  return strings.errors.unexpected
}

function isKnownCode(code: string): code is ErrorCode {
  return code in strings.errors.byCode
}
