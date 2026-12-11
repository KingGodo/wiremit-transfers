"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";
import type { ReactNode } from "react";

export function SiteHeader({ children }: { children?: ReactNode }) {
  const pathname = usePathname();
  const onAdmin = pathname.startsWith("/admin");

  return (
    <header className="flex items-center justify-between gap-4">
      <Link href="/" className="shrink-0">
        <img src="/wiremit-logo.png?v=2" alt="Wiremit" className="h-14 w-auto" />
      </Link>
      <div className="flex items-center gap-4">
        {children}
        <nav className="flex items-center gap-3 text-sm font-medium">
          <Link href="/" className={onAdmin ? "text-[#4d6570]" : "text-[#022731] underline underline-offset-4"}>
            Send
          </Link>
          <Link
            href="/admin"
            className={onAdmin ? "text-[#022731] underline underline-offset-4" : "text-[#4d6570]"}
          >
            Admin
          </Link>
        </nav>
      </div>
    </header>
  );
}
