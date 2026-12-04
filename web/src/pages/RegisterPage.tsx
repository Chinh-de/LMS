import { Link, Navigate } from 'react-router'
import { RegisterForm, useProfile } from '@/features/auth'
import { AuthCard } from './AuthCard'

export default function RegisterPage() {
  const { token } = useProfile()
  if (token) return <Navigate to="/home" replace />

  return (
    <AuthCard title="Đăng ký học viên" description="Tài khoản giảng viên do quản trị viên cấp.">
      <RegisterForm />
      <p className="mt-4">
        Đã có tài khoản? <Link to="/login" className="text-link underline">Đăng nhập</Link>
      </p>
    </AuthCard>
  )
}
