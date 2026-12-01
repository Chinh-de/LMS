import * as React from "react"
import { cva, type VariantProps } from "class-variance-authority"
import { cn } from "cn"
import { Slot } from "radix-ui"

const clay =
  "border-[3px] border-border-strong shadow-clay hover:translate-x-0.5 hover:translate-y-0.5 hover:shadow-clay-pressed"

const buttonVariants = cva(
  "inline-flex shrink-0 cursor-pointer items-center justify-center gap-2 rounded-lg text-base font-bold whitespace-nowrap transition-all disabled:pointer-events-none disabled:opacity-50 [&_svg]:pointer-events-none [&_svg]:shrink-0 [&_svg:not([class*='size-'])]:size-5",
  {
    variants: {
      variant: {
        default: `bg-primary text-primary-foreground ${clay}`,
        secondary: `bg-secondary text-secondary-foreground ${clay}`,
        destructive: "bg-destructive text-destructive-foreground hover:bg-destructive/90",
        // Mức "Gọn": dùng trong bảng và form nghiệp vụ
        outline: "rounded-md border-2 border-border-strong bg-background hover:bg-accent",
        ghost: "rounded-md hover:bg-accent",
        link: "text-link underline-offset-4 hover:underline",
      },
      size: {
        default: "h-11 px-5",
        sm: "h-11 px-3 text-sm",
        lg: "h-12 px-7",
        icon: "size-11",
      },
    },
    defaultVariants: {
      variant: "default",
      size: "default",
    },
  }
)

function Button({
  className,
  variant = "default",
  size = "default",
  asChild = false,
  ...props
}: React.ComponentProps<"button"> &
  VariantProps<typeof buttonVariants> & {
    asChild?: boolean
  }) {
  const Comp = asChild ? Slot.Root : "button"

  return (
    <Comp
      data-slot="button"
      data-variant={variant}
      data-size={size}
      className={cn(buttonVariants({ variant, size, className }))}
      {...props}
    />
  )
}

export { Button, buttonVariants }
