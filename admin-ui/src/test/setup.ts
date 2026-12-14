// Runs before every test file.
import '@testing-library/jest-dom/vitest' // DOM matchers such as toBeInTheDocument(), toBeDisabled()
import { cleanup } from '@testing-library/react'
import { afterEach } from 'vitest'

// Remove what a test rendered, so the next test starts with an empty page.
afterEach(() => {
  cleanup()
})
