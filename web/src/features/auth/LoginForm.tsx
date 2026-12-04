import { useMutation } from '@tanstack/react-query'
import { api } from '@/shared/api/http'
import { field } from '@/shared/lib/format'
import { session } from '@/shared/lib/session'
import { Button } from '@/shared/ui/button'
import { onSubmit, TextField } from '@/shared/ui/form'
import { ErrorNote } from '@/shared/ui/states'

export function LoginForm() {
  const login = useMutation({
    mutationFn: (credentials: { email: string; password: string }) =>
      api<{ accessToken: string }>('/auth/login', { method: 'POST', body: credentials }),
    onSuccess: ({ accessToken }) => session.start(accessToken),
  })

  return (
    <form
      className="space-y-4"
      onSubmit={onSubmit((data) =>
        login.mutate({ email: field(data, 'email'), password: String(data.get('password')) }),
      )}
    >
      <TextField label="Email" name="email" type="email" autoComplete="username" required />
      <TextField label="Mật khẩu" name="password" type="password" autoComplete="current-password" required />
      <ErrorNote error={login.error} />
      <Button type="submit" className="w-full" disabled={login.isPending}>
        {login.isPending ? 'Đang đăng nhập' : 'Đăng nhập'}
      </Button>
    </form>
  )
}
