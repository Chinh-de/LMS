import { useMutation, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { api } from '@/shared/api/http'
import type { Profile } from '@/shared/api/types'
import { field } from '@/shared/lib/format'
import { session } from '@/shared/lib/session'
import { Button } from '@/shared/ui/button'
import { onSubmit, TextField } from '@/shared/ui/form'
import { Panel } from '@/shared/ui/layout'
import { ErrorNote } from '@/shared/ui/states'

export function AccountSettings({ profile }: { profile: Profile }) {
  const client = useQueryClient()
  const [mismatch, setMismatch] = useState(false)
  const rename = useMutation({
    mutationFn: (displayName: string) => api('/auth/me', { method: 'PUT', body: { displayName } }),
    onSuccess: () => client.invalidateQueries({ queryKey: ['me'] }),
  })
  const password = useMutation({
    mutationFn: ({ currentPassword, newPassword }: { currentPassword: string; newPassword: string; form: HTMLFormElement }) =>
      api('/auth/me/password', { method: 'PUT', body: { currentPassword, newPassword } }),
    // Máy chủ hủy mọi token cũ khi đổi mật khẩu, nên kết thúc phiên để đăng nhập lại
    onSuccess: () => session.clear(),
  })

  return (
    <div className="grid gap-4 lg:grid-cols-2">
      <Panel title="Hồ sơ">
        <p className="mb-3 text-muted-foreground">Email đăng nhập: {profile.email}</p>
        <form className="space-y-3" onSubmit={onSubmit((data) => rename.mutate(field(data, 'displayName')))}>
          <TextField label="Họ tên" name="displayName" defaultValue={profile.displayName} maxLength={200} autoComplete="name" required hint="Tên này in trên chứng chỉ." />
          <ErrorNote error={rename.error} />
          {rename.isSuccess && <p role="status">Đã lưu họ tên.</p>}
          <Button type="submit" disabled={rename.isPending}>Lưu họ tên</Button>
        </form>
      </Panel>
      <Panel title="Đổi mật khẩu">
        <form
          className="space-y-3"
          onSubmit={onSubmit((data, form) => {
            const newPassword = String(data.get('newPassword'))
            const matches = newPassword === String(data.get('repeated'))
            setMismatch(!matches)
            if (matches) password.mutate({ currentPassword: String(data.get('currentPassword')), newPassword, form })
          })}
        >
          <TextField label="Mật khẩu hiện tại" name="currentPassword" type="password" autoComplete="current-password" required />
          <TextField label="Mật khẩu mới" name="newPassword" type="password" autoComplete="new-password" minLength={8} maxLength={128} required hint="Ít nhất 8 ký tự." />
          <TextField label="Nhập lại mật khẩu mới" name="repeated" type="password" autoComplete="new-password" required />
          {mismatch && <p role="alert" className="text-destructive">Hai lần nhập mật khẩu mới không giống nhau.</p>}
          <ErrorNote error={password.error} />
          <p className="text-sm text-muted-foreground">Đổi xong, bạn cần đăng nhập lại bằng mật khẩu mới.</p>
          <Button type="submit" disabled={password.isPending}>Đổi mật khẩu</Button>
        </form>
      </Panel>
    </div>
  )
}
