import { Link } from 'react-router'

export default function NotFoundPage() {
  return (
    <main className="surface mx-auto mt-16 w-fit p-8 text-center">
      <h1 className="text-3xl font-bold">404: Không tìm thấy trang</h1>
      <Link to="/home" className="mt-4 inline-block text-link underline">Về trang của tôi</Link>
    </main>
  )
}
