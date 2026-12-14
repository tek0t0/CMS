import type { ErrorCode, Role } from '@/api/types'

/**
 * Every text the user sees, in one place, so a second language (Bulgarian) can be added later
 * without searching the components.
 */
export const strings = {
  app: {
    name: 'Signage',
    loading: 'Loading…',
  },
  nav: {
    label: 'Main navigation',
    open: 'Open navigation',
    media: 'Media',
    playlists: 'Playlists',
    screens: 'Screens',
    settings: 'Settings',
  },
  roles: {
    ORG_ADMIN: 'Admin',
    OPERATOR: 'Operator',
    VIEWER: 'Viewer',
  } satisfies Record<Role, string>,
  pages: {
    media: { title: 'Media', description: 'Images and videos for your screens.' },
    playlists: { title: 'Playlists', description: 'What plays, in which order, and until when.' },
    screens: { title: 'Screens', description: 'Your TVs and which playlist each one shows.' },
    settings: { title: 'Settings', description: 'Your organization and plan.' },
    notFound: {
      title: 'Page not found',
      description: 'This page does not exist.',
      back: 'Go to Media',
    },
  },
  settings: {
    organization: 'Organization',
    timeZone: 'Time zone',
    role: 'Your role',
    plan: 'Plan',
  },
  status: {
    READY: 'Ready',
    PENDING: 'Uploading',
    FAILED: 'Failed',
    ARCHIVED: 'Archived',
    EXPIRED: 'Expired',
    PAIRED: 'Paired',
    UNPAIRED: 'Not paired',
    REVOKED: 'Revoked',
  },
  confirm: {
    cancel: 'Cancel',
    working: 'Working…',
    affected: 'This also affects:',
  },
  empty: {
    media: {
      title: 'No media yet',
      description:
        'Upload images to show them on your screens. Uploading comes in a later version.',
    },
    playlists: {
      title: 'No playlists yet',
      description:
        'A playlist decides what plays and for how long. Playlists come in a later version.',
    },
    screens: {
      title: 'No screens yet',
      description:
        'Add a screen for each TV and pair it with a code. Screens come in a later version.',
    },
  },
  auth: {
    signingIn: 'Signing in…',
    signInFailed: 'Sign-in failed.',
    signInAgain: 'Sign in again',
    tryAgain: 'Try again',
    logOut: 'Log out',
  },
  errors: {
    // Record<ErrorCode, string>: when the contract adds a code, this object fails to compile until
    // the new code has a message.
    byCode: {
      VALIDATION_FAILED: 'Some fields are not valid. Check the highlighted fields.',
      NOT_FOUND: 'This item no longer exists.',
      NAME_ALREADY_EXISTS: 'This name is already taken. Choose another one.',
      QUOTA_EXCEEDED: 'Your plan limit is reached.',
      UPLOAD_EXPIRED: 'The upload took too long. Upload the file again.',
      INVALID_FILE: 'This file is not a supported image.',
      STALE_VERSION: 'Someone else changed this in the meantime. Reload and try again.',
      UNAUTHENTICATED: 'Your session has expired. Sign in again.',
      FORBIDDEN: 'You are not allowed to do this.',
      EMAIL_NOT_VERIFIED: 'Verify your email address first, then sign in again.',
      INTERNAL_ERROR: 'Something went wrong on our side. Try again in a moment.',
    } satisfies Record<ErrorCode, string>,
    network: 'The server cannot be reached. Check your connection and try again.',
    unexpected: 'Something went wrong. Try again in a moment.',
    title: 'Something went wrong',
  },
} as const
