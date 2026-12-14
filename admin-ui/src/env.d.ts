/// <reference types="vite/client" />

// Types for import.meta.env, so a misspelled variable name is a compile error.
interface ImportMetaEnv {
  readonly VITE_OIDC_AUTHORITY: string
  readonly VITE_OIDC_CLIENT_ID: string
}

interface ImportMeta {
  readonly env: ImportMetaEnv
}
