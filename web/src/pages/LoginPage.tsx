import { Navigate, useSearchParams } from 'react-router'
import { LoginForm, useProfile } from '@/features/auth'
import { safeReturnTo } from '@/shared/lib/returnTo'
import { Card, CardContent } from '@/shared/ui/card'

export default function LoginPage() {
  const [params] = useSearchParams()
  const { token } = useProfile()
  if (token) return <Navigate to={safeReturnTo(params.get('returnTo'))} replace />

  return (
    <main className="grid min-h-dvh place-items-center bg-muted p-4">
      <Card variant="clay" className="w-full max-w-md">
        <CardContent>
          <h1 className="mb-1 text-3xl font-bold">Đăng nhập</h1>
          <p className="mb-5 text-muted-foreground">Dùng tài khoản được cấp để vào lớp học.</p>
          <LoginForm />
        </CardContent>
      </Card>
    </main>
  )
}
