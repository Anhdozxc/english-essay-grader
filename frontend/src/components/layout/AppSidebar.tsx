"use client";

import React, { useState } from "react";
import Link from "next/link";
import { usePathname, useRouter } from "next/navigation";
import {
  BarChart3,
  BookOpen,
  FileText,
  LogOut,
  Menu,
  PenLine,
  Plus,
  Settings,
  Sparkles,
  X,
} from "lucide-react";
import { useAuth } from "@/contexts/AuthContext";
import { cn } from "@/lib/utils";

interface NavItem {
  label: string;
  href: string;
  icon: React.ComponentType<{ className?: string }>;
  available: boolean;
  stageHint?: string;
}

const NAV_ITEMS: NavItem[] = [
  {
    label: "Writing Studio",
    href: "/studio",
    icon: PenLine,
    available: false,
    stageHint: "Stage 3",
  },
  {
    label: "Prompt Library",
    href: "/prompts",
    icon: BookOpen,
    available: false,
    stageHint: "Stage 3",
  },
  {
    label: "My Essays",
    href: "/essays",
    icon: FileText,
    available: false,
    stageHint: "Stage 3",
  },
  {
    label: "Analytics",
    href: "/analytics",
    icon: BarChart3,
    available: false,
    stageHint: "Stage 4",
  },
  {
    label: "Settings",
    href: "/settings",
    icon: Settings,
    available: true,
  },
];

function getInitials(fullName?: string | null): string {
  if (!fullName) {
    return "BC";
  }
  const parts = fullName.trim().split(/\s+/).filter(Boolean);
  if (parts.length === 1) {
    return parts[0].slice(0, 2).toUpperCase();
  }
  return `${parts[0][0]}${parts[parts.length - 1][0]}`.toUpperCase();
}

export function AppSidebar() {
  const pathname = usePathname();
  const router = useRouter();
  const { user, logout } = useAuth();
  const [mobileOpen, setMobileOpen] = useState(false);
  const [stageNotice, setStageNotice] = useState<string | null>(null);

  const handleSignOut = () => {
    logout();
    router.replace("/login");
  };

  const handleUnavailableClick = (label: string, stageHint?: string) => {
    setStageNotice(
      `${label} is scheduled for ${stageHint ?? "upcoming stages"}.`
    );
    window.setTimeout(() => {
      setStageNotice((current) =>
        current?.startsWith(label) ? null : current
      );
    }, 2800);
  };

  const renderSidebarBody = (onNavigate?: () => void) => (
    <div className="flex h-full flex-col justify-between">
      <div className="flex flex-col gap-6">
        {/* Brand Header */}
        <Link
          href="/"
          onClick={onNavigate}
          className="flex items-center gap-3 rounded-lg px-2 py-1 transition-colors hover:bg-surface-container-low"
        >
          <div className="flex h-9 w-9 shrink-0 items-center justify-center rounded-lg bg-primary-container text-on-primary shadow-sm">
            <Sparkles className="h-4 w-4" />
          </div>
          <div className="flex min-w-0 flex-col">
            <span className="truncate font-display text-headline-sm font-bold text-on-surface">
              BandCraft AI
            </span>
            <span className="truncate text-label-md text-on-surface-variant">
              IELTS Academic Workspace
            </span>
          </div>
        </Link>

        {/* Primary CTA */}
        <button
          type="button"
          onClick={() => handleUnavailableClick("Writing Studio", "Stage 3")}
          className="flex w-full items-center justify-center gap-2 rounded-lg bg-primary-container px-4 py-2.5 text-label-lg text-on-primary shadow-sm transition-all duration-150 hover:bg-primary active:scale-[0.98]"
        >
          <Plus className="h-4 w-4" />
          <span>New Essay</span>
        </button>

        {/* Navigation Links */}
        <nav
          aria-label="Primary Sidebar Navigation"
          className="flex flex-col gap-1"
        >
          {NAV_ITEMS.map((item) => {
            const Icon = item.icon;
            const isActive =
              pathname === item.href || pathname?.startsWith(`${item.href}/`);

            if (!item.available) {
              return (
                <button
                  key={item.label}
                  type="button"
                  onClick={() =>
                    handleUnavailableClick(item.label, item.stageHint)
                  }
                  className="group flex w-full items-center justify-between rounded-lg px-3 py-2.5 text-left text-label-md font-medium text-on-surface-variant transition-colors duration-150 hover:bg-surface-container-low hover:text-on-surface"
                >
                  <span className="flex items-center gap-3">
                    <Icon className="h-[18px] w-[18px] text-outline group-hover:text-on-surface-variant" />
                    <span>{item.label}</span>
                  </span>
                  <span className="rounded-full bg-surface-container-low px-2 py-0.5 text-[10px] font-semibold uppercase tracking-wide text-outline">
                    Soon
                  </span>
                </button>
              );
            }

            return (
              <Link
                key={item.label}
                href={item.href}
                onClick={onNavigate}
                aria-current={isActive ? "page" : undefined}
                className={cn(
                  "flex items-center gap-3 rounded-lg px-3 py-2.5 text-label-md transition-all duration-150 active:scale-[0.98]",
                  isActive
                    ? "bg-surface-container-low font-semibold text-primary"
                    : "font-medium text-on-surface-variant hover:bg-surface-container-low hover:text-on-surface"
                )}
              >
                <Icon
                  className={cn(
                    "h-[18px] w-[18px]",
                    isActive ? "text-primary" : "text-outline"
                  )}
                />
                <span>{item.label}</span>
              </Link>
            );
          })}
        </nav>

        {/* Inline subtle notice when clicking future-stage navigation */}
        {stageNotice && (
          <div
            role="status"
            className="rounded-lg border border-outline-variant/70 bg-surface-container-low px-3 py-2 text-body-sm text-on-surface-variant"
          >
            {stageNotice}
          </div>
        )}
      </div>

      {/* User Identity + Sign Out Footer */}
      <div className="flex flex-col gap-3 border-t border-outline-variant/60 pt-4">
        {user && (
          <div className="flex items-center gap-3 rounded-xl bg-surface-container-low/70 px-3 py-2.5">
            <div className="flex h-9 w-9 shrink-0 items-center justify-center rounded-lg bg-primary-fixed font-display text-xs font-bold text-primary">
              {getInitials(user.fullName)}
            </div>
            <div className="min-w-0 flex-1">
              <p className="truncate text-label-md font-semibold text-on-surface">
                {user.fullName}
              </p>
              <p className="truncate text-[11px] text-on-surface-variant">
                {user.planType === "PRO"
                  ? "Pro Plan"
                  : `Free · ${user.dailyCreditsRemaining ?? 0}/${user.dailyCreditsLimit ?? 2} credits`}
              </p>
            </div>
          </div>
        )}

        <button
          type="button"
          onClick={handleSignOut}
          className="flex w-full items-center gap-3 rounded-lg px-3 py-2.5 text-label-md font-medium text-on-surface-variant transition-colors duration-150 hover:bg-error-container/40 hover:text-error"
        >
          <LogOut className="h-[18px] w-[18px]" />
          <span>Sign Out</span>
        </button>
      </div>
    </div>
  );

  return (
    <>
      {/* Desktop Sticky Sidebar */}
      <aside className="sticky top-0 hidden h-screen w-64 shrink-0 flex-col border-r border-hairline bg-surface-container-lowest px-4 py-6 md:flex">
        {renderSidebarBody()}
      </aside>

      {/* Mobile Top Header */}
      <header className="sticky top-0 z-30 flex items-center justify-between border-b border-hairline bg-surface-container-lowest px-4 py-3 md:hidden">
        <Link href="/" className="flex items-center gap-2.5">
          <div className="flex h-8 w-8 items-center justify-center rounded-lg bg-primary-container text-on-primary">
            <Sparkles className="h-4 w-4" />
          </div>
          <span className="font-display text-headline-sm font-bold text-on-surface">
            BandCraft AI
          </span>
        </Link>

        <button
          type="button"
          aria-label="Toggle workspace menu"
          onClick={() => setMobileOpen((prev) => !prev)}
          className="inline-flex h-9 w-9 items-center justify-center rounded-lg border border-hairline text-on-surface hover:bg-surface-container-low"
        >
          {mobileOpen ? (
            <X className="h-5 w-5" />
          ) : (
            <Menu className="h-5 w-5" />
          )}
        </button>
      </header>

      {/* Mobile Drawer */}
      {mobileOpen && (
        <div className="fixed inset-0 z-40 flex md:hidden">
          <div
            className="fixed inset-0 bg-ink/30 backdrop-blur-sm"
            onClick={() => setMobileOpen(false)}
          />
          <div className="relative z-10 flex h-full w-72 max-w-[85vw] flex-col bg-surface-container-lowest px-4 py-6 shadow-card-elevated">
            {renderSidebarBody(() => setMobileOpen(false))}
          </div>
        </div>
      )}
    </>
  );
}
