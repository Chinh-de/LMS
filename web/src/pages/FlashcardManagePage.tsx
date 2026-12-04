import { FlashcardManager } from '@/features/flashcard'
import { PageHeader } from '@/shared/ui/layout'

export default function FlashcardManagePage() {
  return (
    <>
      <PageHeader title="Bộ thẻ" description="Soạn bộ thẻ cho khóa học." />
      <FlashcardManager />
    </>
  )
}
