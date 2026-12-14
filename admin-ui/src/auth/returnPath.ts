/** Where to go after login: the page the user originally opened (only paths of this app). */
export function returnPathFrom(state: unknown): string {
  if (typeof state === 'object' && state !== null && 'returnTo' in state) {
    const returnTo = state.returnTo
    if (typeof returnTo === 'string' && isAppPath(returnTo)) {
      return returnTo
    }
  }
  return '/'
}

// "/media" stays in the app. "//evil.example" and "/\evil.example" do not: browsers read both as a
// link to another site (open redirect), and "https://..." is not a path at all.
function isAppPath(path: string): boolean {
  return path.startsWith('/') && !path.startsWith('//') && !path.startsWith('/\\')
}
