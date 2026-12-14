import { CircleAlert } from 'lucide-react'
import { useAuth } from 'react-oidc-context'
import { ApiError, messageFor } from '@/api/ApiError'
import { Alert, AlertDescription, AlertTitle } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'
import { strings } from '@/strings'

/**
 * Shows any error as a readable message. A 401 (expired session) offers a new sign-in; other errors
 * offer a retry when the caller passes one.
 */
export function ErrorAlert({ error, onRetry }: { error: unknown; onRetry?: () => void }) {
  const auth = useAuth()
  const sessionExpired = error instanceof ApiError && error.status === 401

  return (
    <Alert variant="destructive">
      <CircleAlert />
      <AlertTitle>{strings.errors.title}</AlertTitle>
      <AlertDescription>
        <p>{messageFor(error)}</p>
        {sessionExpired ? (
          <Button variant="outline" size="sm" onClick={() => void auth.signinRedirect()}>
            {strings.auth.signInAgain}
          </Button>
        ) : (
          onRetry && (
            <Button variant="outline" size="sm" onClick={onRetry}>
              {strings.auth.tryAgain}
            </Button>
          )
        )}
      </AlertDescription>
    </Alert>
  )
}
