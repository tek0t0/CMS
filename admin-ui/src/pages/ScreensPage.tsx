import { Monitor } from 'lucide-react'
import { EmptyState } from '@/components/EmptyState'
import { PageHeader } from '@/components/PageHeader'
import { strings } from '@/strings'

// Filled by F-18 (screens and activation codes).
export function ScreensPage() {
  return (
    <>
      <PageHeader
        title={strings.pages.screens.title}
        description={strings.pages.screens.description}
      />
      <EmptyState icon={Monitor} {...strings.empty.screens} />
    </>
  )
}
