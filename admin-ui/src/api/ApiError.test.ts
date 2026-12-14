import { describe, expect, it } from 'vitest'
import { strings } from '@/strings'
import { ApiError, apiErrorFrom, messageFor } from './ApiError'

function response(status: number): Response {
  return new Response(null, { status })
}

describe('messageFor', () => {
  it('shows the message for the error code of a Problem Details body', () => {
    const error = apiErrorFrom(response(409), {
      title: 'Conflict',
      status: 409,
      code: 'NAME_ALREADY_EXISTS',
    })

    expect(messageFor(error)).toBe(strings.errors.byCode.NAME_ALREADY_EXISTS)
  })

  it('treats an unknown code as a generic error (contract rule)', () => {
    const error = apiErrorFrom(response(400), { status: 400, code: 'SOMETHING_NEW' as never })

    expect(messageFor(error)).toBe(strings.errors.unexpected)
  })

  it('says the session expired on a 401 without a body', () => {
    expect(messageFor(apiErrorFrom(response(401), undefined))).toBe(
      strings.errors.byCode.UNAUTHENTICATED,
    )
  })

  it.each([0, 502, 503, 504])('says the server cannot be reached for status %i', (status) => {
    expect(messageFor(new ApiError(status))).toBe(strings.errors.network)
  })

  it('shows a generic message for anything that is not an ApiError', () => {
    expect(messageFor(new TypeError('boom'))).toBe(strings.errors.unexpected)
  })
})

describe('apiErrorFrom', () => {
  it('keeps the field errors of a validation failure', () => {
    const error = apiErrorFrom(response(400), {
      title: 'Bad Request',
      status: 400,
      code: 'VALIDATION_FAILED',
      errors: [{ field: 'name', message: 'must not be blank' }],
    })

    expect(error.code).toBe('VALIDATION_FAILED')
    expect(error.fieldErrors).toEqual([{ field: 'name', message: 'must not be blank' }])
  })

  it('ignores a body that is not Problem Details, such as a proxy error page', () => {
    const error = apiErrorFrom(response(500), '<html>Bad gateway</html>')

    expect(error.status).toBe(500)
    expect(error.code).toBeUndefined()
  })
})
