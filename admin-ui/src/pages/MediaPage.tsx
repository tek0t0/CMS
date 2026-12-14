import { Images } from 'lucide-react'
import { EmptyState } from '@/components/EmptyState'
import { PageHeader } from '@/components/PageHeader'
import { strings } from '@/strings'

// Filled by F-13 (media upload UI).
export function MediaPage() {
  return (
    <>
      <PageHeader title={strings.pages.media.title} description={strings.pages.media.description} />
      <EmptyState icon={Images} {...strings.empty.media} />
    </>
  )
}
