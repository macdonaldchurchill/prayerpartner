import type { ButtonHTMLAttributes } from "react";
import { cn } from "@/lib/cn";

export function Btn({
  tone = "primary",
  className,
  children,
  ...props
}: ButtonHTMLAttributes<HTMLButtonElement> & {
  tone?: "primary" | "ghost" | "ink" | "soft";
}) {
  return (
    <button
      className={cn(
        "press inline-flex h-12 items-center justify-center gap-2 whitespace-nowrap rounded-none px-4 text-sm font-medium leading-none",
        "disabled:opacity-45",
        tone === "primary" && "bg-primary text-on-primary shadow-card",
        tone === "ghost" && "bg-cloud text-ink ring-1 ring-line",
        tone === "ink" && "bg-ink text-on-ink",
        tone === "soft" && "bg-sky text-ink",
        className,
      )}
      {...props}
    >
      {children}
    </button>
  );
}
