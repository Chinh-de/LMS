import { Link, Navigate, useSearchParams } from 'react-router'
import { LoginForm, useProfile } from '@/features/auth'
import { safeReturnTo } from '@/shared/lib/returnTo'
import { AuthCard } from './AuthCard'

export default function LoginPage() {
  const [params] = useSearchParams()
  const { token } = useProfile()
  if (token) return <Navigate to={safeReturnTo(params.get('returnTo'))} replace />

  return (
    <AuthCard title="Đăng nhập" description="Học viên, giảng viên và quản trị dùng chung trang này.">
      <LoginForm />
      <p className="mt-4">
        Chưa có tài khoản? <Link to="/register" className="text-link underline">Đăng ký học viên</Link>
      </p>
    </AuthCard>
  )
}
