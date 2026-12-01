import { CourseCatalog, MyCourses } from '@/features/catalog'
import { PageHeader } from '@/shared/ui/layout'

export default function CoursesPage() {
  return (
    <div className="space-y-10">
      <section>
        <PageHeader title="Khóa đang học" />
        <MyCourses />
      </section>
      <section>
        <h2 className="surface mb-4 w-fit bg-tint-peach px-4 py-1 text-2xl font-bold">Tất cả khóa học</h2>
        <CourseCatalog />
      </section>
    </div>
  )
}
