import { ListVideo } from 'lucide-react'
import { EmptyState } from '@/components/EmptyState'
import { PageHeader } from '@/components/PageHeader'
import { strings } from '@/strings'

// Filled by F-14 (playlist management).
export function PlaylistsPage() {
  return (
    <>
      <PageHeader
        title={strings.pages.playlists.title}
        description={strings.pages.playlists.description}
      />
      <EmptyState icon={ListVideo} {...strings.empty.playlists} />
    </>
  )
}
