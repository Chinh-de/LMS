import ReactMarkdown from 'react-markdown'
import { cn } from 'cn'

/** Nội dung người dùng viết bằng Markdown. react-markdown không dựng HTML thô nên không chèn được mã. */
export function Markdown({ children, className }: { children: string; className?: string }) {
  return (
    <div className={cn('prose-lesson max-w-[65ch] break-words', className)}>
      <ReactMarkdown>{children}</ReactMarkdown>
    </div>
  )
}
