import { CheckCircle, CloudArrowUp, FileArrowUp, LockOpen, PlayCircle, Sparkle } from '@phosphor-icons/react'
import { Link } from 'react-router'
import { OpenCourses } from '@/features/catalog'
import { Button } from '@/shared/ui/button'
import { PublicHeader } from './PublicHeader'

// Chỉ mô tả chức năng có thật, không số liệu hay lời chứng thực
const FEATURES = [
  { icon: LockOpen, title: 'Mở bài theo lộ trình', text: 'Học xong bài trước thì bài sau mở. Giảng viên có thể hẹn ngày mở từng bài.', tone: 'bg-tint-peach', span: 'md:col-span-3' },
  { icon: PlayCircle, title: 'Video nhớ chỗ đang xem', text: 'Quay lại là xem tiếp. Xem đủ 80% thì bài được tính hoàn thành.', tone: 'bg-background', span: 'md:col-span-2' },
  { icon: CloudArrowUp, title: 'Bài kiểm tra tự lưu', text: 'Câu trả lời được lưu trong lúc làm. Hết giờ hệ thống tự nộp.', tone: 'bg-background', span: 'md:col-span-2' },
  { icon: CheckCircle, title: 'Chứng chỉ khi học xong', text: 'Hoàn thành đủ bài thì tải chứng chỉ PDF có tên của bạn.', tone: 'bg-secondary', span: 'md:col-span-3' },
  { icon: FileArrowUp, title: 'Bài tập nộp file', text: 'Nộp bài trước hạn, xem điểm và nhận xét của giảng viên hoặc trợ giảng ngay trong khóa.', tone: 'bg-background', span: 'md:col-span-3' },
  { icon: Sparkle, title: 'Tóm tắt và nhận xét bằng AI', text: 'Tính năng tùy chọn, chỉ có khi nhà trường bật. Nội dung AI luôn được ghi rõ để bạn đối chiếu.', tone: 'bg-tint-peach', span: 'md:col-span-2' },
]

export default function LandingPage() {
  return (
    <>
      <PublicHeader />
      <main className="mx-auto max-w-7xl space-y-16 px-4 pb-16">
        <section className="banner mt-6 grid items-center gap-8 px-5 py-8 sm:px-8 lg:grid-cols-[5fr_6fr]">
          <div>
            <h1 className="text-4xl font-bold text-balance sm:text-5xl">Học theo lộ trình, biết mình đang ở đâu</h1>
            <p className="mt-4 max-w-[45ch] text-lg">Khóa học trực tuyến cho lớp học, với tiến độ và điểm số hiện ngay.</p>
            <div className="mt-7 flex flex-wrap gap-3">
              <Button asChild size="lg"><Link to="/courses">Xem khóa học</Link></Button>
              <Button asChild size="lg" variant="outline"><Link to="/home">Vào lớp của tôi</Link></Button>
            </div>
          </div>
          <img src="/landing/hoc-bai.png" width={1280} height={800} alt="Trang học: mục lục khóa và tiến độ bên trái, nội dung bài bên phải"
            className="h-auto w-full rounded-xl border-[3px] border-border-strong bg-background shadow-clay-lg" />
        </section>

        <OpenCourses />

        <section aria-labelledby="how" className="space-y-5">
          <h2 id="how" className="surface w-fit px-4 py-1 text-2xl font-bold sm:text-3xl">Bạn học như thế nào</h2>
          <ul className="grid gap-5 md:grid-cols-5">
            {FEATURES.map(({ icon: Icon, title, text, tone, span }) => (
              <li key={title} className={`rounded-xl border-[3px] border-border-strong p-6 shadow-clay ${tone} ${span}`}>
                <Icon aria-hidden size={36} weight="duotone" />
                <h3 className="mt-3 text-xl font-bold">{title}</h3>
                <p className="mt-2 max-w-[48ch]">{text}</p>
              </li>
            ))}
          </ul>
        </section>

        <section aria-labelledby="teach" className="surface grid items-center gap-8 p-5 sm:p-8 lg:grid-cols-[6fr_5fr]">
          <img src="/landing/soan-khoa.png" width={1280} height={800} loading="lazy" alt="Trang soạn khóa: các chương, bài học và các tab quản lý"
            className="order-last h-auto w-full rounded-xl border-[3px] border-border-strong lg:order-first" />
          <div>
            <h2 id="teach" className="text-3xl font-bold">Dành cho giảng viên</h2>
            <ul className="mt-4 list-disc space-y-2 pl-5">
              <li>Soạn khóa gồm video, bài đọc, tài liệu và bài kiểm tra.</li>
              <li>Sinh đề từ ngân hàng câu hỏi theo chủ đề và độ khó; có thể nhờ AI soạn câu nháp rồi tự duyệt.</li>
              <li>Chấm bài tập cùng trợ giảng, tìm học viên trong lớp, xuất báo cáo PDF hoặc Excel.</li>
              <li>Xem tổng quan: số học viên, khóa đông nhất, học viên mới theo tháng.</li>
            </ul>
            <p className="mt-4 text-muted-foreground">Tài khoản giảng viên và trợ giảng do quản trị viên cấp; ai cũng đăng ký học viên được.</p>
          </div>
        </section>
      </main>
      <footer className="border-t-[3px] border-border-strong bg-background">
        <div className="mx-auto flex max-w-7xl flex-wrap justify-between gap-3 px-4 py-5">
          <p>LMS, đồ án môn Kiến trúc phần mềm.</p>
          <nav aria-label="Chân trang" className="flex gap-4">
            <Link to="/courses" className="text-link underline">Khóa học</Link>
            <Link to="/login" className="text-link underline">Đăng nhập</Link>
          </nav>
        </div>
      </footer>
    </>
  )
}
