import { InMemoryWebStorage, UserManager, WebStorageStateStore } from 'oidc-client-ts'

function requireEnv(name: keyof ImportMetaEnv): string {
  const value = import.meta.env[name]
  if (!value) {
    throw new Error(`Missing environment variable ${name} (see admin-ui/.env.development)`)
  }
  return value
}

/**
 * The one OIDC client of the app: login with Authorization Code + PKCE against Keycloak.
 *
 * Created here, outside React, so the API client (src/api) can read the current access token too.
 */
export const userManager = new UserManager({
  authority: requireEnv('VITE_OIDC_AUTHORITY'),
  client_id: requireEnv('VITE_OIDC_CLIENT_ID'),
  redirect_uri: `${window.location.origin}/`,
  post_logout_redirect_uri: `${window.location.origin}/`,
  scope: 'openid profile email',
  // Tokens live in memory only, never in localStorage or sessionStorage, where any injected script
  // could read them. A page reload loses them; useAutoSignin then signs in again through the
  // Keycloak session cookie, without asking for the password.
  userStore: new WebStorageStateStore({ store: new InMemoryWebStorage() }),
  // Renew the access token with the refresh token shortly before it expires.
  automaticSilentRenew: true,
})
