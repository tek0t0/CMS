import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'
import { ApiError } from '@/api/ApiError'
import { strings } from '@/strings'
import { ConfirmDialog } from './ConfirmDialog'

function renderDialog(props: Partial<Parameters<typeof ConfirmDialog>[0]> = {}) {
  const onOpenChange = vi.fn()
  const onConfirm = vi.fn()
  render(
    <ConfirmDialog
      open
      onOpenChange={onOpenChange}
      title="Delete poster.jpg?"
      description="The file is removed for good."
      confirmLabel="Delete"
      onConfirm={onConfirm}
      {...props}
    />,
  )
  return { onOpenChange, onConfirm, user: userEvent.setup() }
}

describe('ConfirmDialog', () => {
  it('lists every affected item before the user confirms', () => {
    renderDialog({ affectedItems: ['Bar menu', 'Weekend events'] })

    expect(screen.getByRole('alertdialog', { name: 'Delete poster.jpg?' })).toBeInTheDocument()
    expect(screen.getByText(strings.confirm.affected)).toBeInTheDocument()
    expect(screen.getAllByRole('listitem').map((item) => item.textContent)).toEqual([
      'Bar menu',
      'Weekend events',
    ])
  })

  it('shows no affected-items section when nothing else is affected', () => {
    renderDialog()

    expect(screen.queryByText(strings.confirm.affected)).not.toBeInTheDocument()
  })

  it('does nothing destructive when the user cancels', async () => {
    const { onConfirm, onOpenChange, user } = renderDialog()

    await user.click(screen.getByRole('button', { name: strings.confirm.cancel }))

    expect(onConfirm).not.toHaveBeenCalled()
    expect(onOpenChange).toHaveBeenCalledWith(false)
  })

  it('runs the action and closes when the user confirms', async () => {
    const { onConfirm, onOpenChange, user } = renderDialog()

    await user.click(screen.getByRole('button', { name: 'Delete' }))

    expect(onConfirm).toHaveBeenCalledOnce()
    await waitFor(() => expect(onOpenChange).toHaveBeenCalledWith(false))
  })

  it('disables both buttons while the action runs', async () => {
    let finish: () => void = () => {}
    const { user } = renderDialog({
      onConfirm: () => new Promise<void>((resolve) => (finish = resolve)),
    })

    await user.click(screen.getByRole('button', { name: 'Delete' }))

    expect(screen.getByRole('button', { name: strings.confirm.working })).toBeDisabled()
    expect(screen.getByRole('button', { name: strings.confirm.cancel })).toBeDisabled()
    finish()
    await waitFor(() => expect(screen.getByRole('button', { name: 'Delete' })).not.toBeDisabled())
  })

  it('stays open and shows a readable error when the action fails', async () => {
    const { onOpenChange, user } = renderDialog({
      onConfirm: () =>
        Promise.reject(new ApiError(403, { status: 403, title: 'Forbidden', code: 'FORBIDDEN' })),
    })

    await user.click(screen.getByRole('button', { name: 'Delete' }))

    expect(await screen.findByRole('alert')).toHaveTextContent(strings.errors.byCode.FORBIDDEN)
    expect(onOpenChange).not.toHaveBeenCalled()
  })
})
