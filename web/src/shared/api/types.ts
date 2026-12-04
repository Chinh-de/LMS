// Khớp với response của backend (xem controller và record tương ứng)

export type Page<T> = { items: T[]; page: number; size: number; total: number }
export type Created = { id: string }
export type LessonType = 'VIDEO' | 'ARTICLE' | 'DOCUMENT' | 'QUIZ'
export type Attachment = { assetId: string; name: string }

export type Role = 'ADMIN' | 'INSTRUCTOR' | 'STUDENT'
export type Permission = 'USER_MANAGE' | 'CATEGORY_MANAGE' | 'PROMOTION_MANAGE' | 'REVIEW_MODERATE' | 'COURSE_CREATE' | 'COURSE_ENROLL'
export type CoursePermission = 'COURSE_MANAGE' | 'SUBMISSION_GRADE' | 'DISCUSSION_MODERATE' | 'REPORT_VIEW'
export type CourseRole = 'INSTRUCTOR' | 'ASSISTANT'
export type Profile = { id: string; email: string; displayName: string; role: Role; permissions: Permission[] }
export type ManagedCourse = CourseSummary & { myRole: CourseRole }
export type CourseSummary = { id: string; title: string; status: 'DRAFT' | 'PUBLISHED' }
export type Category = { id: string; name: string }
export type CourseCardData = { id: string; title: string; summary: string; categoryName: string | null; coverUrl: string | null; subject?: string }

export type CourseTree = {
  id: string
  title: string
  status: 'DRAFT' | 'PUBLISHED'
  categoryId: string | null
  subject: string
  enrollmentCode: string | null
  myRole: CourseRole
  permissions: CoursePermission[]
  summary: string
  description: string
  coverAssetId: string | null
  sections: {
    id: string
    title: string
    lessons: {
      id: string
      title: string
      type: LessonType
      data: Record<string, string>
      availableFrom: string | null
      attachments: Attachment[]
    }[]
  }[]
}

export type LearningLesson = {
  lessonId: string
  position: number
  title: string
  sectionId: string
  sectionTitle: string
  type: LessonType
  availableFrom: string | null
  completed: boolean
  lockReason: 'NOT_YET_OPEN' | 'PREVIOUS_NOT_COMPLETED' | null
  watchedPercent: number
  positionSeconds: number
}

export type LearningPage = {
  enrollmentId: string
  courseId: string
  title: string
  progressPercent: number
  completed: boolean
  lessons: LearningLesson[]
}

export type LessonDetail = {
  lessonId: string
  title: string
  type: LessonType
  data: Record<string, string>
  attachments: Attachment[]
}

export type Assignment = {
  id: string
  courseId: string
  title: string
  instructions: string
  maxScore: number
  dueAt: string
}

export type QuestionType = 'SINGLE_CHOICE' | 'MULTIPLE_CHOICE' | 'TRUE_FALSE' | 'SHORT_ANSWER'
export type Difficulty = 'EASY' | 'MEDIUM' | 'HARD'
