import { LogOut, Menu } from 'lucide-react'
import { useState } from 'react'
import { useAuth } from 'react-oidc-context'
import { Outlet } from 'react-router'
import { useMe } from '@/api/useMe'
import { ErrorAlert } from '@/components/ErrorAlert'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Sheet, SheetContent, SheetHeader, SheetTitle } from '@/components/ui/sheet'
import { strings } from '@/strings'
import { Navigation } from './Navigation'

/**
 * The frame around every page: sidebar from 1024 px (Tailwind's "lg"), a drawer below that, and a
 * header with organization, role and plan. The current page renders in <Outlet />.
 */
export function AppLayout() {
  const [drawerOpen, setDrawerOpen] = useState(false)
  const me = useMe()

  return (
    <div className="flex min-h-svh">
      <aside className="bg-sidebar hidden w-60 shrink-0 flex-col gap-6 border-r p-4 lg:flex">
        <Brand />
        <Navigation />
      </aside>

      <Sheet open={drawerOpen} onOpenChange={setDrawerOpen}>
        <SheetContent side="left" className="bg-sidebar w-60 p-4">
          <SheetHeader className="p-0">
            <SheetTitle>
              <Brand />
            </SheetTitle>
          </SheetHeader>
          <Navigation onNavigate={() => setDrawerOpen(false)} />
        </SheetContent>
      </Sheet>

      <div className="flex min-w-0 flex-1 flex-col">
        <header className="flex h-14 items-center gap-3 border-b px-4">
          <Button
            variant="ghost"
            size="icon"
            className="lg:hidden"
            aria-label={strings.nav.open}
            onClick={() => setDrawerOpen(true)}
          >
            <Menu />
          </Button>
          <OrganizationSummary />
          <LogoutButton />
        </header>
        <main className="flex-1 p-4 lg:p-6">
          {/* Without /me there is no organization to work in, so the pages are not shown. */}
          {me.isError ? (
            <ErrorAlert error={me.error} onRetry={() => void me.refetch()} />
          ) : (
            <Outlet />
          )}
        </main>
      </div>
    </div>
  )
}

function Brand() {
  return <span className="text-lg font-semibold">{strings.app.name}</span>
}

function OrganizationSummary() {
  const me = useMe()

  if (!me.isSuccess) {
    return (
      <span className="text-muted-foreground flex-1 text-sm">
        {me.isPending && strings.app.loading}
      </span>
    )
  }
  return (
    <div className="flex min-w-0 flex-1 items-center gap-2">
      <span className="truncate font-medium">{me.data.organization.name}</span>
      <Badge variant="secondary">{strings.roles[me.data.role]}</Badge>
      <Badge variant="outline">{me.data.plan.code}</Badge>
    </div>
  )
}

function LogoutButton() {
  const auth = useAuth()

  return (
    <Button variant="ghost" size="sm" onClick={() => void auth.signoutRedirect()}>
      <LogOut aria-hidden />
      <span className="hidden sm:inline">{strings.auth.logOut}</span>
    </Button>
  )
}
