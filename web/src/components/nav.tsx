import { Link, useRouterState } from "@tanstack/react-router";
import { BookOpen, CalendarDays, CloudSun, House, Settings } from "lucide-react";
import { haptic } from "@/lib/haptics";
import { cn } from "@/lib/cn";

const items = [
  { to: "/", label: "Home", icon: House, exact: true },
  { to: "/prayer", label: "Prayer", icon: BookOpen, exact: false },
  { to: "/journey", label: "Journey", icon: CloudSun, exact: false },
  { to: "/history", label: "History", icon: CalendarDays, exact: false },
  { to: "/settings", label: "Settings", icon: Settings, exact: false },
] as const;

export function BottomNav() {
  const path = useRouterState({ select: (s) => s.location.pathname });
  return (
    <nav className="safe-bottom px-3 pb-3 pt-1" aria-label="Main">
      <div className="flex h-14 items-center justify-between bg-cloud px-1 text-muted shadow-card ring-1 ring-line">
        {items.map((item) => {
          const active = item.exact ? path === item.to : path.startsWith(item.to);
          const Icon = item.icon;
          return (
            <Link
              key={item.to}
              to={item.to}
              onClick={() => haptic("tap")}
              aria-current={active ? "page" : undefined}
              className={cn(
                "press flex h-12 min-w-0 flex-1 flex-col items-center justify-center gap-0.5",
                active && "bg-primary text-on-primary",
              )}
            >
              <Icon className="size-[18px]" strokeWidth={1.5} aria-hidden="true" />
              <span className="text-[11px] font-normal leading-none">{item.label}</span>
            </Link>
          );
        })}
      </div>
    </nav>
  );
}
