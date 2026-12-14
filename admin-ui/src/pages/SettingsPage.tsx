import { useMe } from '@/api/useMe'
import { PageHeader } from '@/components/PageHeader'
import { strings } from '@/strings'

// Read-only for now; editing the organization name and time zone comes later (ORG_ADMIN only).
export function SettingsPage() {
  const me = useMe()

  return (
    <>
      <PageHeader
        title={strings.pages.settings.title}
        description={strings.pages.settings.description}
      />
      {me.isSuccess && (
        <dl className="grid max-w-md grid-cols-[auto_1fr] gap-x-6 gap-y-2 text-sm">
          <dt className="text-muted-foreground">{strings.settings.organization}</dt>
          <dd>{me.data.organization.name}</dd>
          <dt className="text-muted-foreground">{strings.settings.timeZone}</dt>
          <dd>{me.data.organization.timeZone}</dd>
          <dt className="text-muted-foreground">{strings.settings.role}</dt>
          <dd>{strings.roles[me.data.role]}</dd>
          <dt className="text-muted-foreground">{strings.settings.plan}</dt>
          <dd>{me.data.plan.code}</dd>
        </dl>
      )}
    </>
  )
}
