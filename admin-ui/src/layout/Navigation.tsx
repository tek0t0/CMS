import { Images, ListVideo, type LucideIcon, Monitor, Settings } from 'lucide-react'
import { NavLink } from 'react-router'
import { cn } from '@/lib/utils'
import { strings } from '@/strings'

type NavItem = { path: string; label: string; icon: LucideIcon }

const items: NavItem[] = [
  { path: '/media', label: strings.nav.media, icon: Images },
  { path: '/playlists', label: strings.nav.playlists, icon: ListVideo },
  { path: '/screens', label: strings.nav.screens, icon: Monitor },
  { path: '/settings', label: strings.nav.settings, icon: Settings },
]

/**
 * The links of the main areas. Used twice: in the sidebar (desktop) and in the drawer (mobile).
 * onNavigate lets the drawer close itself when a link is clicked.
 */
export function Navigation({ onNavigate }: { onNavigate?: () => void }) {
  return (
    <nav aria-label={strings.nav.label} className="flex flex-col gap-1">
      {items.map(({ path, label, icon: Icon }) => (
        <NavLink
          key={path}
          to={path}
          onClick={onNavigate}
          className={({ isActive }) =>
            cn(
              'flex items-center gap-3 rounded-md px-3 py-2 text-sm font-medium transition-colors',
              isActive
                ? 'bg-sidebar-accent text-sidebar-accent-foreground'
                : 'text-muted-foreground hover:bg-sidebar-accent/50 hover:text-foreground',
            )
          }
        >
          <Icon className="size-4" aria-hidden />
          {label}
        </NavLink>
      ))}
    </nav>
  )
}
