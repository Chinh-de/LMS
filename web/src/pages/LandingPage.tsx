import { Link } from 'react-router'
import { Button } from '@/shared/ui/button'

// Chỉ mô tả chức năng có thật, không số liệu hay lời chứng thực
const ROLES = [
  {
    title: 'Học viên',
    tone: 'bg-tint-peach',
    points: ['Học lần lượt từng bài, video nhớ chỗ đang xem.', 'Làm bài kiểm tra có tự lưu, nộp bài tập bằng file.', 'Hỏi ngay dưới bài học và tải chứng chỉ khi học xong.'],
  },
  {
    title: 'Giảng viên',
    tone: 'bg-secondary',
    points: ['Soạn khóa gồm video, bài đọc, tài liệu và bài kiểm tra.', 'Sinh đề từ ngân hàng câu hỏi theo chủ đề và độ khó.', 'Chấm bài, theo dõi tiến độ, xuất báo cáo PDF hoặc Excel.'],
  },
]

export default function LandingPage() {
  return (
    <>
      <div aria-hidden className="stripes h-3 border-b-2 border-border-strong" />
      <header className="mx-auto flex max-w-6xl items-center justify-between gap-3 px-4 py-4">
        <span className="rounded-lg border-2 border-border-strong bg-primary px-3 py-1 font-heading text-xl font-bold shadow-soft">LMS</span>
        <div className="flex gap-2">
          <Button asChild variant="ghost">
            <Link to="/register">Đăng ký</Link>
          </Button>
          <Button asChild variant="outline">
            <Link to="/login">Đăng nhập</Link>
          </Button>
        </div>
      </header>
      <main className="mx-auto max-w-6xl px-4 pb-16">
        <section className="banner my-8 px-6 py-10 sm:my-10 sm:px-10 sm:py-14">
          <h1 className="max-w-3xl text-4xl font-bold text-balance sm:text-5xl">Học theo lộ trình, biết rõ mình đang ở đâu</h1>
          <p className="mt-4 max-w-[60ch] text-lg">
            Nền tảng khóa học trực tuyến cho lớp học: bài sau mở khi xong bài trước, tiến độ và điểm số hiện ngay.
          </p>
          <Button asChild size="lg" className="mt-7">
            <Link to="/home">Vào lớp học</Link>
          </Button>
        </section>
        <div className="grid gap-6 md:grid-cols-2">
          {ROLES.map((role) => (
            <section key={role.title} className={`rounded-xl border-[3px] border-border-strong p-6 shadow-clay-lg ${role.tone}`}>
              <h2 className="mb-3 text-2xl font-bold">{role.title}</h2>
              <ul className="list-disc space-y-2 pl-5">
                {role.points.map((point) => <li key={point}>{point}</li>)}
              </ul>
            </section>
          ))}
        </div>
      </main>
    </>
  )
}
