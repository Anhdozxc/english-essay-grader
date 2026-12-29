"use client";

import React, { useCallback, useEffect, useState } from "react";
import Link from "next/link";
import {
  motion,
  useReducedMotion,
  useScroll,
  useTransform,
} from "framer-motion";
import {
  Activity,
  ArrowRight,
  ArrowUpRight,
  BookOpen,
  CheckCircle2,
  Eye,
  Layers,
  LogOut,
  RefreshCw,
  Server,
  Settings,
  Sparkles,
  WifiOff,
} from "lucide-react";
import { AuroraBackground } from "@/components/motion/AuroraBackground";
import { SpotlightCard } from "@/components/motion/SpotlightCard";
import { SmoothScrollProvider } from "@/components/motion/SmoothScrollProvider";
import { useAuth } from "@/contexts/AuthContext";
import { API_BASE_URL } from "@/lib/api";
import { cn } from "@/lib/utils";

interface HealthPayload {
  status: string;
  service: string;
}

type ConnectionState = "checking" | "online" | "offline";

const HERO_WORDS = [
  "Master",
  "IELTS",
  "Writing",
  "with",
  "Examiner-Grade",
  "Craft.",
];

export default function LandingShowcasePage() {
  const prefersReducedMotion = useReducedMotion();
  const { user, isAuthenticated, logout } = useAuth();
  const [motionMode, setMotionMode] = useState<"showcase" | "calm">("showcase");
  const [connectionState, setConnectionState] =
    useState<ConnectionState>("checking");
  const [healthData, setHealthData] = useState<HealthPayload | null>(null);
  const [latencyMs, setLatencyMs] = useState<number | null>(null);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);

  const { scrollY } = useScroll();
  const parallaxY = useTransform(
    scrollY,
    [0, 500],
    prefersReducedMotion || motionMode === "calm" ? [0, 0] : [0, 85]
  );

  const checkBackendHealth = useCallback(async () => {
    setConnectionState("checking");
    setErrorMessage(null);
    const startedAt = performance.now();

    try {
      const response = await fetch(`${API_BASE_URL}/api/health`, {
        method: "GET",
        headers: { Accept: "application/json" },
        cache: "no-store",
      });

      if (!response.ok) {
        throw new Error(`HTTP ${response.status}`);
      }

      const payload = (await response.json()) as HealthPayload;
      setLatencyMs(Math.round(performance.now() - startedAt));
      setHealthData(payload);
      setConnectionState("online");
    } catch (err) {
      setLatencyMs(null);
      setHealthData(null);
      setConnectionState("offline");
      setErrorMessage(
        err instanceof Error
          ? err.message
          : "Unable to reach Spring Boot backend"
      );
    }
  }, []);

  useEffect(() => {
    void checkBackendHealth();
  }, [checkBackendHealth]);

  const primaryDestination = isAuthenticated
    ? "/prompts"
    : "/login?mode=register";

  return (
    <SmoothScrollProvider enabled={motionMode === "showcase"}>
      <AuroraBackground
        intensity={motionMode === "showcase" ? "showcase" : "calm"}
      >
        {/* Sticky Top Editorial Header */}
        <header className="sticky top-0 z-30 border-b border-hairline/80 bg-white/75 backdrop-blur-xl">
          <div className="mx-auto flex max-w-6xl items-center justify-between gap-4 px-margin py-3.5">
            <Link href="/" className="flex items-center gap-2.5">
              <div className="flex h-9 w-9 items-center justify-center rounded-lg bg-brand-indigo text-white shadow-band-glow">
                <Sparkles className="h-4 w-4" />
              </div>
              <div className="flex items-center gap-2">
                <span className="font-display text-base font-bold tracking-tight text-ink">
                  BandCraft AI
                </span>
                <span className="hidden rounded-full border border-indigo-200 bg-indigo-50 px-2 py-0.5 text-[11px] font-semibold uppercase tracking-wider text-brand-indigo sm:inline-block">
                  Stage 3A Writing Studio
                </span>
              </div>
            </Link>

            {/* Right Controls: Motion Switcher + Auth Actions */}
            <div className="flex items-center gap-3">
              <div
                role="group"
                aria-label="Motion mode toggle"
                className="hidden items-center rounded-full border border-hairline bg-canvas p-1 text-xs font-medium md:inline-flex"
              >
                <button
                  type="button"
                  onClick={() => setMotionMode("showcase")}
                  className={cn(
                    "rounded-full px-3 py-1 transition-all",
                    motionMode === "showcase"
                      ? "bg-white text-brand-indigo shadow-sm"
                      : "text-ink-secondary hover:text-ink"
                  )}
                >
                  Showcase Craft
                </button>
                <button
                  type="button"
                  onClick={() => setMotionMode("calm")}
                  className={cn(
                    "rounded-full px-3 py-1 transition-all",
                    motionMode === "calm"
                      ? "bg-white text-ink shadow-sm"
                      : "text-ink-secondary hover:text-ink"
                  )}
                >
                  Calm Focus
                </button>
              </div>

              {isAuthenticated && user ? (
                <div className="flex items-center gap-2">
                  <Link
                    href="/settings"
                    className="inline-flex items-center gap-2 rounded-lg border border-hairline bg-white px-3.5 py-2 text-label-md font-medium text-ink transition-colors hover:bg-surface-container-low"
                  >
                    <Settings className="h-3.5 w-3.5 text-brand-indigo" />
                    <span className="max-w-[140px] truncate">
                      {user.fullName}
                    </span>
                  </Link>
                  <button
                    type="button"
                    onClick={logout}
                    aria-label="Sign out"
                    className="inline-flex items-center gap-1.5 rounded-lg border border-hairline bg-white px-3 py-2 text-label-md font-medium text-ink-secondary transition-colors hover:border-red-200 hover:bg-semantic-grammar-bg hover:text-red-700"
                  >
                    <LogOut className="h-3.5 w-3.5" />
                    <span className="hidden sm:inline">Sign Out</span>
                  </button>
                </div>
              ) : (
                <div className="flex items-center gap-2">
                  <Link
                    href="/login"
                    className="rounded-lg px-3.5 py-2 text-label-md font-medium text-ink-secondary transition-colors hover:bg-surface-container-low hover:text-ink"
                  >
                    Sign In
                  </Link>
                  <Link
                    href="/login?mode=register"
                    className="inline-flex items-center gap-1.5 rounded-lg bg-brand-indigo px-4 py-2 text-label-md font-semibold text-white shadow-sm transition-colors hover:bg-brand-indigo-hover"
                  >
                    <span>Start Writing</span>
                    <ArrowRight className="h-3.5 w-3.5" />
                  </Link>
                </div>
              )}
            </div>
          </div>
        </header>

        <main className="mx-auto max-w-6xl px-margin pb-24 pt-14">
          {/* Hero Section: Parallax Oversized Watermark + Glassmorphism Card */}
          <section className="relative pb-16 pt-4">
            {/* Parallax Display Typography sitting behind frosted glass */}
            <motion.div
              aria-hidden="true"
              style={{ y: parallaxY }}
              className="pointer-events-none select-none overflow-hidden text-center"
            >
              <p className="font-display text-[clamp(3.6rem,11vw,8.5rem)] font-extrabold leading-none tracking-[-0.04em] text-indigo-950/[0.055]">
                EDITORIAL 8.5+
              </p>
            </motion.div>

            {/* Glassmorphism Hero Surface */}
            <div className="-mt-6 rounded-3xl border border-white/80 bg-white/75 p-8 shadow-card-elevated backdrop-blur-xl md:-mt-12 md:p-12">
              <div className="grid gap-10 lg:grid-cols-12 lg:items-center">
                <div className="lg:col-span-7">
                  <div className="mb-4 inline-flex items-center gap-2 rounded-full border border-indigo-200/80 bg-indigo-50/80 px-3 py-1 text-label-md text-brand-indigo">
                    <Layers className="h-3.5 w-3.5" />
                    <span>Editorial Precision · IELTS Writing Diagnostics</span>
                  </div>

                  {/* Kinetic Staggered Headline Reveal */}
                  <h1 className="font-display text-headline-lg-mobile text-ink md:text-[44px] md:leading-[52px]">
                    {HERO_WORDS.map((word, idx) => (
                      <motion.span
                        key={word}
                        initial={
                          prefersReducedMotion
                            ? false
                            : { opacity: 0.99, y: 12 }
                        }
                        animate={{ opacity: 1, y: 0 }}
                        transition={{
                          duration: 0.42,
                          delay: prefersReducedMotion ? 0 : idx * 0.045,
                          ease: [0.16, 1, 0.3, 1],
                        }}
                        className={cn(
                          "mr-2.5 inline-block",
                          word === "Examiner-Grade" && "text-brand-indigo"
                        )}
                      >
                        {word}
                      </motion.span>
                    ))}
                  </h1>

                  <p className="mt-4 max-w-xl text-body-lg text-ink-secondary">
                    Receive structured 4-criteria IELTS band diagnostics, inline
                    grammar &amp; lexical highlights, and Band 8.0+ rewrites
                    calibrated to your personal target band and exam timeline.
                  </p>

                  {/* Primary & Secondary CTAs */}
                  <div className="mt-7 flex flex-wrap items-center gap-4">
                    <Link
                      href={primaryDestination}
                      className="group relative inline-flex overflow-hidden rounded-xl p-[1.5px] shadow-band-glow focus:outline-none focus:ring-2 focus:ring-brand-indigo/40"
                    >
                      <span
                        aria-hidden="true"
                        className="absolute inset-[-180%] animate-border-spin bg-[conic-gradient(from_90deg_at_50%_50%,#4F46E5_0%,#818CF8_35%,#10B981_65%,#4F46E5_100%)]"
                      />
                      <span className="relative inline-flex items-center gap-2 rounded-[10.5px] bg-brand-indigo px-5 py-2.5 text-label-lg text-white transition-colors group-hover:bg-brand-indigo-hover">
                        <span>
                          {isAuthenticated
                            ? "Open Prompt Library"
                            : "Start Writing Free"}
                        </span>
                        <ArrowRight className="h-4 w-4" />
                      </span>
                    </Link>

                    {!isAuthenticated && (
                      <Link
                        href="/login"
                        className="inline-flex items-center gap-1.5 rounded-xl border border-hairline bg-white px-4 py-2.5 text-label-lg text-ink transition-colors hover:bg-slate-50"
                      >
                        <span>Sign In</span>
                      </Link>
                    )}

                    <a
                      href={`${API_BASE_URL}/swagger-ui.html`}
                      target="_blank"
                      rel="noreferrer"
                      className="inline-flex items-center gap-1.5 rounded-xl border border-hairline bg-white px-4 py-2.5 text-label-lg text-ink-secondary transition-colors hover:bg-slate-50 hover:text-ink"
                    >
                      <span>Open Swagger UI</span>
                      <ArrowUpRight className="h-4 w-4 text-ink-muted" />
                    </a>
                  </div>
                </div>

                {/* Live /api/health Diagnostics Inspector */}
                <div className="lg:col-span-5">
                  <div className="rounded-2xl border border-hairline bg-canvas/90 p-5 shadow-card-resting">
                    <div className="flex items-center justify-between border-b border-hairline pb-3.5">
                      <div className="flex items-center gap-2">
                        <Server className="h-4 w-4 text-brand-indigo" />
                        <span className="text-label-lg font-semibold text-ink">
                          Spring Boot Health Probe
                        </span>
                      </div>

                      {connectionState === "online" && (
                        <span className="inline-flex items-center gap-1.5 rounded-full bg-semantic-upgrade-bg px-2.5 py-0.5 text-label-sm text-emerald-700">
                          <CheckCircle2 className="h-3.5 w-3.5" />
                          CONNECTED
                        </span>
                      )}
                      {connectionState === "checking" && (
                        <span className="inline-flex items-center gap-1.5 rounded-full bg-indigo-50 px-2.5 py-0.5 text-label-sm text-brand-indigo">
                          <Activity className="h-3.5 w-3.5 animate-pulse" />
                          CHECKING
                        </span>
                      )}
                      {connectionState === "offline" && (
                        <span className="inline-flex items-center gap-1.5 rounded-full bg-semantic-vocab-bg px-2.5 py-0.5 text-label-sm text-amber-700">
                          <WifiOff className="h-3.5 w-3.5" />
                          BACKEND OFFLINE
                        </span>
                      )}
                    </div>

                    <div className="mt-4 space-y-3 text-body-sm">
                      <div className="flex items-center justify-between text-ink-secondary">
                        <span>Endpoint</span>
                        <code className="rounded border border-hairline bg-white px-2 py-0.5 font-mono text-xs text-ink">
                          GET {API_BASE_URL}/api/health
                        </code>
                      </div>

                      <div className="flex items-center justify-between text-ink-secondary">
                        <span>Round-trip Latency</span>
                        <span className="font-mono text-xs font-semibold tabular-nums text-ink">
                          {latencyMs !== null ? `${latencyMs} ms` : "—"}
                        </span>
                      </div>

                      <div className="rounded-xl border border-hairline bg-slate-950 p-3.5 font-mono text-xs leading-relaxed text-slate-100">
                        {connectionState === "online" && healthData ? (
                          <pre className="overflow-x-auto text-emerald-300">
                            {JSON.stringify(healthData, null, 2)}
                          </pre>
                        ) : connectionState === "checking" ? (
                          <p className="text-indigo-300">
                            Probing /api/health...
                          </p>
                        ) : (
                          <div className="space-y-1 text-amber-200">
                            <p>// Backend not reachable yet ({errorMessage})</p>
                            <p className="text-slate-400">
                              Start Spring Boot on :8080 then click &quot;Ping
                              Backend&quot;.
                            </p>
                          </div>
                        )}
                      </div>

                      <button
                        type="button"
                        onClick={() => void checkBackendHealth()}
                        className="inline-flex w-full items-center justify-center gap-2 rounded-lg border border-hairline bg-white px-3 py-2 text-label-md font-medium text-ink transition-colors hover:bg-surface-container-low"
                      >
                        <RefreshCw
                          className={cn(
                            "h-3.5 w-3.5 text-brand-indigo",
                            connectionState === "checking" && "animate-spin"
                          )}
                        />
                        <span>Ping Backend /api/health</span>
                      </button>
                    </div>
                  </div>
                </div>
              </div>
            </div>
          </section>

          {/* 3 Cursor-Tracking Spotlight Cards Demonstrating Design System Tokens */}
          <section aria-label="Architecture and Design System Preview">
            <div className="mb-6 flex items-end justify-between">
              <div>
                <p className="text-label-sm uppercase text-brand-indigo">
                  Interactive Motion Primitives
                </p>
                <h2 className="mt-1 font-display text-headline-md text-ink">
                  Hover across cards to preview Cursor Spotlight &amp; Typography
                </h2>
              </div>
              <span className="hidden text-body-sm text-ink-muted sm:inline">
                Plus Jakarta Sans &middot; Inter &middot; Newsreader
              </span>
            </div>

            <div className="grid gap-gutter md:grid-cols-3">
              {/* Card 1: 4-Criteria Tabular Score Preview */}
              <SpotlightCard spotlightColor="rgba(79, 70, 229, 0.14)">
                <div className="flex items-center justify-between">
                  <span className="inline-flex items-center gap-1.5 rounded-full bg-indigo-50 px-2.5 py-1 text-label-sm text-brand-indigo">
                    <Activity className="h-3.5 w-3.5" />
                    IELTS 4-Criteria Rubric
                  </span>
                  <span className="font-display text-2xl font-bold tabular-nums text-brand-indigo">
                    7.5
                  </span>
                </div>

                <h3 className="mt-4 font-display text-headline-sm text-ink">
                  Half-Band Rounding Engine
                </h3>
                <p className="mt-1.5 text-body-md text-ink-secondary">
                  Strict IELTS nearest-0.5 rounding contract (6.25 to 6.5, 6.125
                  to 6.0, 6.75 to 7.0) enforced via TDD.
                </p>

                <dl className="mt-5 divide-y divide-slate-100 border-t border-slate-100 text-body-sm">
                  {[
                    ["Task Response", "7.5"],
                    ["Coherence & Cohesion", "7.5"],
                    ["Lexical Resource", "7.0"],
                    ["Grammatical Range", "7.5"],
                  ].map(([label, score]) => (
                    <div
                      key={label}
                      className="flex items-center justify-between py-2"
                    >
                      <dt className="text-ink-secondary">{label}</dt>
                      <dd className="font-semibold tabular-nums text-ink">
                        {score}
                      </dd>
                    </div>
                  ))}
                </dl>
              </SpotlightCard>

              {/* Card 2: Newsreader Literary Reading Pane & Semantic Inline Highlights */}
              <SpotlightCard spotlightColor="rgba(16, 185, 129, 0.14)">
                <div className="flex items-center justify-between">
                  <span className="inline-flex items-center gap-1.5 rounded-full bg-semantic-upgrade-bg px-2.5 py-1 text-label-sm text-emerald-700">
                    <BookOpen className="h-3.5 w-3.5" />
                    Newsreader Serif Pane
                  </span>
                  <span className="text-label-md text-ink-muted">18px / 30px</span>
                </div>

                <h3 className="mt-4 font-display text-headline-sm text-ink">
                  Semantic Inline Diagnostics
                </h3>

                <blockquote className="mt-3 rounded-xl border border-hairline bg-canvas p-4 font-essay text-essay-reading text-ink">
                  &ldquo;Remote work{" "}
                  <span className="border-b-2 border-semantic-grammar bg-semantic-grammar-bg px-1 text-red-700">
                    have reshaped
                  </span>{" "}
                  urban life, creating{" "}
                  <span className="border-b-2 border-semantic-vocab bg-semantic-vocab-bg px-1 text-amber-800">
                    big changes
                  </span>{" "}
                  while fostering{" "}
                  <span className="border-b-2 border-semantic-upgrade bg-semantic-upgrade-bg px-1 text-emerald-800">
                    polycentric civic resilience
                  </span>
                  .&rdquo;
                </blockquote>

                <div className="mt-4 flex flex-wrap gap-2 text-label-sm">
                  <span className="rounded-full bg-semantic-grammar-bg px-2.5 py-0.5 text-red-700">
                    Grammar
                  </span>
                  <span className="rounded-full bg-semantic-vocab-bg px-2.5 py-0.5 text-amber-700">
                    Vocabulary
                  </span>
                  <span className="rounded-full bg-semantic-upgrade-bg px-2.5 py-0.5 text-emerald-700">
                    Band 8.0+ Upgrade
                  </span>
                </div>
              </SpotlightCard>

              {/* Card 3: Calm Focus vs Showcase Craft */}
              <SpotlightCard spotlightColor="rgba(245, 158, 11, 0.13)">
                <div className="flex items-center justify-between">
                  <span className="inline-flex items-center gap-1.5 rounded-full bg-semantic-vocab-bg px-2.5 py-1 text-label-sm text-amber-700">
                    <Eye className="h-3.5 w-3.5" />
                    Ergonomic Guardrails
                  </span>
                  <span className="font-mono text-xs font-semibold tabular-nums text-ink-secondary">
                    60 FPS
                  </span>
                </div>

                <h3 className="mt-4 font-display text-headline-sm text-ink">
                  Dual-Mode Motion System
                </h3>
                <p className="mt-1.5 text-body-md text-ink-secondary">
                  High-craft Aurora, Parallax, and Lenis inertia power Showcase
                  views, while Settings and Writing Studio shift to
                  distraction-free Calm Focus and honor{" "}
                  <code className="rounded bg-slate-100 px-1 py-0.5 text-xs">
                    prefers-reduced-motion
                  </code>
                  .
                </p>

                <div className="mt-5 rounded-xl border border-hairline bg-canvas p-3.5 text-body-sm text-ink-secondary">
                  <div className="flex items-center justify-between">
                    <span>Active Mode</span>
                    <span className="font-semibold capitalize text-brand-indigo">
                      {motionMode}
                    </span>
                  </div>
                  <div className="mt-1.5 flex items-center justify-between">
                    <span>Free Tier Quota Spec</span>
                    <span className="font-semibold tabular-nums text-ink">
                      2 essays / day &middot; 50–1000w
                    </span>
                  </div>
                </div>
              </SpotlightCard>
            </div>
          </section>
        </main>
      </AuroraBackground>
    </SmoothScrollProvider>
  );
}
