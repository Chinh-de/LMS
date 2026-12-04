import { NavLink } from 'react-router'
import { can } from '@/shared/lib/access'
import { Button } from '@/shared/ui/button'
import { useProfile } from './session'

const TABS = [['/teach', 'Khóa hỗ trợ'], ['/teach/grading', 'Chấm bài'], ['/teach/questions', 'Hỏi đáp']] as const

/** Trợ giảng chỉ có một mục "Trợ giảng" trên menu; ba việc của họ chuyển qua lại ở đây. */
export function AssistantTabs() {
  const { profile } = useProfile()
  if (!profile || can(profile, 'COURSE_CREATE')) return null
  return (
    <nav aria-label="Trợ giảng" className="surface mb-5 flex flex-wrap gap-1 p-2">
      {TABS.map(([to, label]) => (
        <Button key={to} asChild variant="ghost" className="aria-[current=page]:bg-secondary">
          <NavLink to={to} end>{label}</NavLink>
        </Button>
      ))}
    </nav>
  )
}
