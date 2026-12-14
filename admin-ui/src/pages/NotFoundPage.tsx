import { Link } from 'react-router'
import { PageHeader } from '@/components/PageHeader'
import { Button } from '@/components/ui/button'
import { strings } from '@/strings'

export function NotFoundPage() {
  return (
    <>
      <PageHeader
        title={strings.pages.notFound.title}
        description={strings.pages.notFound.description}
      />
      <Button asChild variant="outline">
        <Link to="/media">{strings.pages.notFound.back}</Link>
      </Button>
    </>
  )
}
