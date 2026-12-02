import { formatDateTime } from '@/shared/lib/format'
import { Markdown } from './markdown'

export type Post = {
  id: string
  authorId: string
  authorName: string
  fromStaff: boolean
  body: string
  createdAt: string
  deleted: boolean
  replies: Post[]
}

export function PostBody({ post }: { post: Post }) {
  return (
    <>
      <p className="text-sm text-muted-foreground">
        <strong className="text-foreground">{post.authorName}</strong>
        {post.fromStaff && ' (giảng dạy)'}, {formatDateTime(post.createdAt)}
      </p>
      {post.deleted ? <p><em>Nội dung đã được xóa.</em></p> : <Markdown>{post.body}</Markdown>}
    </>
  )
}
