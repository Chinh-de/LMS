import { useMutation } from '@tanstack/react-query'
import { api } from '@/shared/api/http'
import { field } from '@/shared/lib/format'
import { session } from '@/shared/lib/session'
import { Button } from '@/shared/ui/button'
import { onSubmit, TextField } from '@/shared/ui/form'
import { ErrorNote } from '@/shared/ui/states'

type Account = { email: string; displayName: string; password: string }

export function RegisterForm() {
  const register = useMutation({
    mutationFn: async (account: Account) => {
      await api('/auth/register', { method: 'POST', body: account })
      return api<{ accessToken: string }>('/auth/login', { method: 'POST', body: { email: account.email, password: account.password } })
    },
    onSuccess: ({ accessToken }) => session.start(accessToken),
  })

  return (
    <form
      className="space-y-4"
      onSubmit={onSubmit((data) =>
        register.mutate({ email: field(data, 'email'), displayName: field(data, 'displayName'), password: String(data.get('password')) }),
      )}
    >
      <TextField label="Họ tên" name="displayName" autoComplete="name" maxLength={200} required hint="Tên này in trên chứng chỉ." />
      <TextField label="Email" name="email" type="email" autoComplete="email" required />
      <TextField label="Mật khẩu" name="password" type="password" autoComplete="new-password" minLength={8} maxLength={128} required hint="Ít nhất 8 ký tự." />
      <ErrorNote error={register.error} />
      <Button type="submit" className="w-full" disabled={register.isPending}>
        {register.isPending ? 'Đang tạo tài khoản' : 'Tạo tài khoản'}
      </Button>
    </form>
  )
}
