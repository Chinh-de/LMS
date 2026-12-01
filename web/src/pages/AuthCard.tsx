import type { ReactNode } from 'react'
import { Card, CardContent } from '@/shared/ui/card'

export function AuthCard({ title, description, children }: { title: string; description: string; children: ReactNode }) {
  return (
    <main className="grid min-h-dvh place-items-center p-4">
      <Card variant="clay" className="w-full max-w-md overflow-hidden pt-0">
        <div aria-hidden className="stripes h-5 border-b-[3px] border-border-strong" />
        <CardContent>
          <h1 className="mb-1 text-3xl font-bold">{title}</h1>
          <p className="mb-5 text-muted-foreground">{description}</p>
          {children}
        </CardContent>
      </Card>
    </main>
  )
}
