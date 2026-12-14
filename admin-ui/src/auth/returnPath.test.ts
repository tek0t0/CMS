import { describe, expect, it } from 'vitest'
import { returnPathFrom } from './returnPath'

describe('returnPathFrom', () => {
  it('returns the page the user opened before login', () => {
    expect(returnPathFrom({ returnTo: '/screens?tab=paired' })).toBe('/screens?tab=paired')
  })

  it.each([
    ['protocol-relative URL', '//evil.example/login'],
    ['backslash variant', '/\\evil.example/login'],
    ['absolute URL', 'https://evil.example/login'],
    ['javascript URL', 'javascript:alert(1)'],
  ])('never leaves the app: %s', (_, returnTo) => {
    expect(returnPathFrom({ returnTo })).toBe('/')
  })

  it.each([undefined, null, 'string state', { returnTo: 42 }])(
    'falls back to the start page for missing or odd state: %o',
    (state) => {
      expect(returnPathFrom(state)).toBe('/')
    },
  )
})
