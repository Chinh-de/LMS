import { FlashcardStudy } from '@/features/flashcard'
import { PageHeader } from '@/shared/ui/layout'

export default function FlashcardStudyPage() {
  return (
    <>
      <PageHeader title="Ôn thẻ" description="Ôn các thẻ đến hạn." />
      <FlashcardStudy />
    </>
  )
}
