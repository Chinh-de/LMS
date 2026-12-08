import { Link } from 'react-router'
import { Button } from '@/shared/ui/button'
import { Panel } from '@/shared/ui/layout'

/** Lối vào ở tab Cài đặt khi soạn khóa. */
export function FlashcardManageLink({ courseId }: { courseId: string }) {
  return (
    <Panel title="Bộ thẻ">
      <p className="mb-3 text-muted-foreground">Soạn thẻ hai mặt để học viên ôn theo lịch ngắt quãng.</p>
      <Button asChild variant="outline">
        <Link to={`/teach/${courseId}/flashcards`}>Soạn bộ thẻ</Link>
      </Button>
    </Panel>
  )
}
