import {
  Archive,
  CircleCheck,
  CircleDashed,
  CircleX,
  Clock,
  Link2,
  Link2Off,
  LoaderCircle,
  type LucideIcon,
} from 'lucide-react'
import { Badge } from '@/components/ui/badge'
import { cn } from '@/lib/utils'
import { strings } from '@/strings'

/**
 * Display statuses of media, playlist items and screens. Not an API type on purpose: EXPIRED is
 * computed in the UI (never stored), and the media and pairing enums join the contract with F-12 and
 * F-18; map them onto this type there.
 */
export type Status = keyof typeof strings.status

type Tone = 'success' | 'progress' | 'danger' | 'muted'

const tones: Record<Tone, string> = {
  success: 'border-emerald-500/30 bg-emerald-500/15 text-emerald-300',
  progress: 'border-sky-500/30 bg-sky-500/15 text-sky-300',
  danger: 'border-red-500/30 bg-red-500/15 text-red-300',
  muted: 'border-border bg-muted text-muted-foreground',
}

// Every status has an icon as well as a color, so it can be told apart without seeing colors.
const looks: Record<Status, { tone: Tone; icon: LucideIcon }> = {
  READY: { tone: 'success', icon: CircleCheck },
  PENDING: { tone: 'progress', icon: LoaderCircle },
  FAILED: { tone: 'danger', icon: CircleX },
  ARCHIVED: { tone: 'muted', icon: Archive },
  EXPIRED: { tone: 'muted', icon: Clock },
  PAIRED: { tone: 'success', icon: Link2 },
  UNPAIRED: { tone: 'muted', icon: CircleDashed },
  REVOKED: { tone: 'danger', icon: Link2Off },
}

export function StatusBadge({ status }: { status: Status }) {
  const { tone, icon: Icon } = looks[status]
  return (
    <Badge variant="outline" className={cn(tones[tone])}>
      <Icon aria-hidden className={cn(status === 'PENDING' && 'animate-spin')} />
      {strings.status[status]}
    </Badge>
  )
}
