import { useState, type MouseEvent } from 'react'
import { messageFor } from '@/api/ApiError'
import {
  AlertDialog,
  AlertDialogAction,
  AlertDialogCancel,
  AlertDialogContent,
  AlertDialogDescription,
  AlertDialogFooter,
  AlertDialogHeader,
  AlertDialogTitle,
} from '@/components/ui/alert-dialog'
import { strings } from '@/strings'

/**
 * Asks before a destructive action and lists what else it affects (for example the playlists that
 * lose an item when a media file is deleted).
 *
 * onConfirm may be async: the dialog stays open and disabled while it runs, closes when it
 * succeeds, and shows the error when it fails, so the user can retry or cancel.
 */
export function ConfirmDialog({
  open,
  onOpenChange,
  title,
  description,
  affectedItems = [],
  confirmLabel,
  onConfirm,
}: {
  open: boolean
  onOpenChange: (open: boolean) => void
  title: string
  description: string
  affectedItems?: string[]
  confirmLabel: string
  onConfirm: () => Promise<void> | void
}) {
  const [pending, setPending] = useState(false)
  const [error, setError] = useState<unknown>(null)

  function changeOpen(next: boolean) {
    if (pending) {
      return // no closing (Esc, Cancel) while the action runs
    }
    setError(null)
    onOpenChange(next)
  }

  async function confirm(event: MouseEvent) {
    event.preventDefault() // keep the dialog open until onConfirm has finished
    setPending(true)
    setError(null)
    try {
      await onConfirm()
      onOpenChange(false)
    } catch (failure) {
      setError(failure)
    } finally {
      setPending(false)
    }
  }

  return (
    <AlertDialog open={open} onOpenChange={changeOpen}>
      <AlertDialogContent>
        <AlertDialogHeader>
          <AlertDialogTitle>{title}</AlertDialogTitle>
          <AlertDialogDescription>{description}</AlertDialogDescription>
        </AlertDialogHeader>
        {affectedItems.length > 0 && (
          <div className="text-sm">
            <p className="font-medium">{strings.confirm.affected}</p>
            <ul className="text-muted-foreground mt-1 max-h-40 list-disc overflow-y-auto pl-5">
              {affectedItems.map((item) => (
                <li key={item}>{item}</li>
              ))}
            </ul>
          </div>
        )}
        {error !== null && (
          <p role="alert" className="text-destructive text-sm">
            {messageFor(error)}
          </p>
        )}
        <AlertDialogFooter>
          <AlertDialogCancel disabled={pending}>{strings.confirm.cancel}</AlertDialogCancel>
          <AlertDialogAction variant="destructive" disabled={pending} onClick={confirm}>
            {pending ? strings.confirm.working : confirmLabel}
          </AlertDialogAction>
        </AlertDialogFooter>
      </AlertDialogContent>
    </AlertDialog>
  )
}
