import type { ReactNode } from 'react'
import { useAutoSignin } from 'react-oidc-context'
import { Button } from '@/components/ui/button'
import { strings } from '@/strings'

/**
 * Shows its children only to a logged-in user. Everyone else is sent to the Keycloak login page,
 * and comes back to the page they opened.
 */
export function RequireAuth({ children }: { children: ReactNode }) {
  const { isAuthenticated, isLoading, error } = useAutoSignin({
    signinArgs: { state: { returnTo: window.location.pathname + window.location.search } },
  })

  if (error) {
    return (
      <CenteredMessage>
        <p>
          {strings.auth.signInFailed} {error.message}
        </p>
        <Button onClick={() => window.location.assign('/')}>{strings.auth.tryAgain}</Button>
      </CenteredMessage>
    )
  }
  if (isLoading || !isAuthenticated) {
    return <CenteredMessage>{strings.auth.signingIn}</CenteredMessage>
  }
  return children
}

function CenteredMessage({ children }: { children: ReactNode }) {
  return (
    <div className="text-muted-foreground flex min-h-svh flex-col items-center justify-center gap-4">
      {children}
    </div>
  )
}
