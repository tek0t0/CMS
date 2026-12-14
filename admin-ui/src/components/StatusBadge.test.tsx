import { render, screen } from '@testing-library/react'
import { describe, expect, it } from 'vitest'
import { strings } from '@/strings'
import { type Status, StatusBadge } from './StatusBadge'

const allStatuses = Object.keys(strings.status) as Status[]

describe('StatusBadge', () => {
  it.each(allStatuses)('shows a readable label for %s', (status) => {
    render(<StatusBadge status={status} />)

    expect(screen.getByText(strings.status[status])).toBeInTheDocument()
  })

  it('gives every status its own label, so none can be mistaken for another', () => {
    const labels = allStatuses.map((status) => strings.status[status])

    expect(new Set(labels).size).toBe(labels.length)
  })

  it('does not rely on color alone: every status has an icon', () => {
    for (const status of allStatuses) {
      const { container, unmount } = render(<StatusBadge status={status} />)
      expect(container.querySelector('svg')).not.toBeNull()
      unmount()
    }
  })
})
