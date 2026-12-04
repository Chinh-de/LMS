import { Link } from 'react-router'
import { Button } from '@/shared/ui/button'
import { CourseCard } from './CourseCard'
import { useCategories, usePublicCourses } from './publicCourses'

/** Phần danh mục và khóa đang mở cho trang giới thiệu. Không có dữ liệu thì ẩn, không bịa nội dung. */
export function OpenCourses() {
  const categories = useCategories()
  const courses = usePublicCourses(0, 6)
  if (!courses.data?.total) return null

  return (
    <section aria-labelledby="open-courses" className="space-y-5">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h2 id="open-courses" className="surface w-fit px-4 py-1 text-2xl font-bold sm:text-3xl">Khóa đang mở</h2>
        <Button asChild variant="outline"><Link to="/courses">Xem khóa học</Link></Button>
      </div>
      {!!categories.data?.length && (
        <ul aria-label="Danh mục" className="flex flex-wrap gap-2">
          {categories.data.map((category) => (
            <li key={category.id}>
              <Button asChild variant="outline" size="sm"><Link to={`/courses?category=${category.id}`}>{category.name}</Link></Button>
            </li>
          ))}
        </ul>
      )}
      <ul className="grid gap-5 sm:grid-cols-2 lg:grid-cols-3">
        {courses.data.items.map((course) => <li key={course.id}><CourseCard course={course} /></li>)}
      </ul>
    </section>
  )
}
