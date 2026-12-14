import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import { QueryClientProvider } from '@tanstack/react-query'
import { AuthProvider } from 'react-oidc-context'
import type { User } from 'oidc-client-ts'
import './index.css'
import App from './App.tsx'
import { queryClient } from './api/queryClient.ts'
import { RequireAuth } from './auth/RequireAuth.tsx'
import { returnPathFrom } from './auth/returnPath.ts'
import { userManager } from './auth/userManager.ts'

// After Keycloak redirects back (/?code=...&state=...), the provider swaps the code for tokens.
// Then remove code and state from the address bar and go back to the page the user had opened.
function onSigninCallback(user: User | undefined) {
  window.history.replaceState({}, document.title, returnPathFrom(user?.state))
}

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <AuthProvider userManager={userManager} onSigninCallback={onSigninCallback}>
      <QueryClientProvider client={queryClient}>
        <RequireAuth>
          <App />
        </RequireAuth>
      </QueryClientProvider>
    </AuthProvider>
  </StrictMode>,
)
