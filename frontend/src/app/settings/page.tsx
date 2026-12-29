"use client";

import React, { useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import { AnimatePresence, motion, useReducedMotion } from "framer-motion";
import {
  AlertCircle,
  Calendar,
  Check,
  CheckCircle2,
  ChevronRight,
  Copy,
  Globe,
  GraduationCap,
  Loader2,
  QrCode,
  Zap,
} from "lucide-react";
import { AppSidebar } from "@/components/layout/AppSidebar";
import { useAuth } from "@/contexts/AuthContext";
import { ApiError, type FeedbackLanguage } from "@/lib/api";
import { cn } from "@/lib/utils";

const TARGET_BAND_OPTIONS = [
  4.0, 4.5, 5.0, 5.5, 6.0, 6.5, 7.0, 7.5, 8.0, 8.5, 9.0,
];

const CURRENT_LEVEL_OPTIONS = [
  { value: "", label: "Select your current level" },
  { value: "4.5", label: "Band 4.5 — Limited User" },
  { value: "5.0", label: "Band 5.0 — Modest User" },
  { value: "5.5", label: "Band 5.5 — Modest+ User" },
  { value: "6.0", label: "Band 6.0 — Competent User" },
  { value: "6.5", label: "Band 6.5 — Competent+ User" },
  { value: "7.0", label: "Band 7.0 — Good User" },
  { value: "7.5", label: "Band 7.5 — Very Good User" },
  { value: "8.0", label: "Band 8.0 — Very Good+ User" },
  { value: "8.5", label: "Band 8.5 — Expert Candidate" },
];

interface ToastState {
  id: number;
  tone: "success" | "info";
  message: string;
}

function VietQrPreviewGlyph() {
  return (
    <svg
      viewBox="0 0 120 120"
      aria-label="VietQR payment code preview"
      className="h-full w-full"
    >
      <rect width="120" height="120" rx="6" fill="#FFFFFF" />
      {/* Top-left finder */}
      <rect x="8" y="8" width="28" height="28" rx="4" fill="none" stroke="#131B2E" strokeWidth="4" />
      <rect x="16" y="16" width="12" height="12" rx="2" fill="#4F46E5" />
      {/* Top-right finder */}
      <rect x="84" y="8" width="28" height="28" rx="4" fill="none" stroke="#131B2E" strokeWidth="4" />
      <rect x="92" y="16" width="12" height="12" rx="2" fill="#4F46E5" />
      {/* Bottom-left finder */}
      <rect x="8" y="84" width="28" height="28" rx="4" fill="none" stroke="#131B2E" strokeWidth="4" />
      <rect x="16" y="92" width="12" height="12" rx="2" fill="#131B2E" />
      {/* Crisp geometric data modules */}
      <rect x="44" y="10" width="8" height="8" rx="1.5" fill="#131B2E" />
      <rect x="58" y="10" width="8" height="8" rx="1.5" fill="#131B2E" />
      <rect x="70" y="16" width="8" height="8" rx="1.5" fill="#131B2E" />
      <rect x="44" y="24" width="14" height="8" rx="1.5" fill="#131B2E" />
      <rect x="64" y="30" width="10" height="8" rx="1.5" fill="#131B2E" />

      <rect x="10" y="46" width="10" height="8" rx="1.5" fill="#131B2E" />
      <rect x="26" y="46" width="8" height="16" rx="1.5" fill="#131B2E" />
      <rect x="10" y="62" width="10" height="10" rx="1.5" fill="#131B2E" />

      <rect x="44" y="44" width="32" height="32" rx="6" fill="#EEF2FF" stroke="#4F46E5" strokeWidth="2" />
      <text
        x="60"
        y="64"
        textAnchor="middle"
        fill="#3525CD"
        fontSize="11"
        fontWeight="700"
        fontFamily="sans-serif"
      >
        BC
      </text>

      <rect x="86" y="44" width="8" height="14" rx="1.5" fill="#131B2E" />
      <rect x="100" y="46" width="12" height="8" rx="1.5" fill="#131B2E" />
      <rect x="86" y="64" width="16" height="8" rx="1.5" fill="#131B2E" />
      <rect x="106" y="60" width="6" height="16" rx="1.5" fill="#131B2E" />

      <rect x="44" y="84" width="12" height="8" rx="1.5" fill="#131B2E" />
      <rect x="62" y="84" width="8" height="16" rx="1.5" fill="#131B2E" />
      <rect x="44" y="98" width="10" height="14" rx="1.5" fill="#131B2E" />
      <rect x="78" y="86" width="10" height="10" rx="1.5" fill="#131B2E" />
      <rect x="94" y="86" width="18" height="8" rx="1.5" fill="#131B2E" />
      <rect x="78" y="102" width="16" height="10" rx="1.5" fill="#131B2E" />
      <rect x="100" y="100" width="12" height="12" rx="1.5" fill="#4F46E5" />
    </svg>
  );
}

export default function SettingsPage() {
  const router = useRouter();
  const prefersReducedMotion = useReducedMotion();
  const { user, isAuthenticated, isLoading, updateProfile } = useAuth();

  const [fullName, setFullName] = useState("");
  const [currentLevel, setCurrentLevel] = useState("");
  const [targetBand, setTargetBand] = useState<number>(7.0);
  const [targetExamDate, setTargetExamDate] = useState("");
  const [feedbackLanguage, setFeedbackLanguage] =
    useState<FeedbackLanguage>("VI");

  const [saving, setSaving] = useState(false);
  const [formError, setFormError] = useState<string | null>(null);
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});
  const [toast, setToast] = useState<ToastState | null>(null);
  const [copiedMemo, setCopiedMemo] = useState(false);

  // Protect route: redirect unauthenticated users to /login
  useEffect(() => {
    if (!isLoading && !isAuthenticated) {
      router.replace("/login");
    }
  }, [isLoading, isAuthenticated, router]);

  // Populate form from authenticated user profile
  useEffect(() => {
    if (user) {
      setFullName(user.fullName ?? "");
      setCurrentLevel(user.currentLevel ?? "");
      setTargetBand(
        typeof user.targetBand === "number" ? user.targetBand : 7.0
      );
      setTargetExamDate(user.targetExamDate ?? "");
      setFeedbackLanguage(user.feedbackLanguage ?? "VI");
    }
  }, [user]);

  const showToast = (message: string, tone: "success" | "info" = "success") => {
    const id = Date.now();
    setToast({ id, tone, message });
    window.setTimeout(() => {
      setToast((current) => (current?.id === id ? null : current));
    }, 3200);
  };

  const handleSaveProfile = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    setFormError(null);
    setFieldErrors({});

    if (!fullName.trim()) {
      setFieldErrors({ fullName: "Full name is required." });
      return;
    }

    setSaving(true);
    try {
      await updateProfile({
        fullName: fullName.trim(),
        currentLevel: currentLevel.trim() ? currentLevel.trim() : null,
        targetBand,
        targetExamDate: targetExamDate.trim() ? targetExamDate.trim() : null,
        feedbackLanguage,
      });
      showToast("Profile & learning goals saved to your account.", "success");
    } catch (error) {
      if (error instanceof ApiError) {
        if (error.fieldErrors) {
          setFieldErrors(error.fieldErrors);
        }
        setFormError(error.message);
      } else {
        setFormError("Unable to save changes. Please try again.");
      }
    } finally {
      setSaving(false);
    }
  };

  const handleCopyMemo = async () => {
    const memoCode = `BC-PRO-${user?.id.slice(0, 6).toUpperCase() ?? "8492"}`;
    try {
      await navigator.clipboard.writeText(memoCode);
      setCopiedMemo(true);
      showToast(`Copied transfer memo: ${memoCode}`, "info");
      window.setTimeout(() => setCopiedMemo(false), 1800);
    } catch {
      showToast(`Transfer memo: ${memoCode}`, "info");
    }
  };

  if (isLoading || !isAuthenticated || !user) {
    return (
      <div className="flex min-h-screen items-center justify-center bg-background">
        <div className="flex items-center gap-3 rounded-xl border border-hairline bg-surface-container-lowest px-5 py-3.5 shadow-card-resting">
          <Loader2 className="h-4 w-4 animate-spin text-primary-container" />
          <span className="text-body-md text-on-surface-variant">
            Loading your workspace profile...
          </span>
        </div>
      </div>
    );
  }

  const dailyLimit = user.dailyCreditsLimit ?? 2;
  const dailyRemaining =
    user.planType === "PRO"
      ? null
      : (user.dailyCreditsRemaining ?? Math.max(0, dailyLimit - user.dailyCreditsUsed));
  const remainingRatio =
    user.planType === "PRO"
      ? 1
      : Math.max(0, Math.min(1, (dailyRemaining ?? 0) / dailyLimit));
  const memoCode = `BC-PRO-${user.id.slice(0, 6).toUpperCase()}`;

  return (
    <div className="flex min-h-screen flex-col bg-background text-on-background md:flex-row">
      <AppSidebar />

      {/* Main Calm Focus Workspace */}
      <div className="flex min-w-0 flex-1 flex-col">
        <main className="mx-auto flex w-full max-w-5xl flex-1 flex-col gap-space-xl px-4 py-8 md:px-margin md:py-10">
          {/* Page Header */}
          <div className="flex flex-col gap-1.5">
            <div className="flex items-center gap-1.5 text-label-md text-on-surface-variant">
              <span>Workspace</span>
              <ChevronRight className="h-3.5 w-3.5 text-outline" />
              <span className="font-semibold text-primary">Settings</span>
            </div>
            <h1 className="font-display text-headline-lg-mobile text-on-surface md:text-headline-lg">
              Profile &amp; Billing Settings
            </h1>
            <p className="max-w-2xl text-body-md text-on-surface-variant">
              Configure your IELTS academic targets for personalized AI grading
              calibration, and manage your workspace subscription.
            </p>
          </div>

          {/* Section 1: Profile & Learning Goals Card */}
          <section
            aria-labelledby="profile-goals-heading"
            className="rounded-2xl border border-hairline bg-surface-container-lowest p-space-lg shadow-card-resting"
          >
            <div className="flex flex-col justify-between gap-4 border-b border-outline-variant/60 pb-5 sm:flex-row sm:items-center">
              <div>
                <h2
                  id="profile-goals-heading"
                  className="font-display text-headline-sm text-on-surface"
                >
                  Profile &amp; Learning Goals
                </h2>
                <p className="mt-0.5 text-body-sm text-on-surface-variant">
                  Used to tailor BandCraft AI feedback and Band 8.0+ lexical
                  upgrade suggestions.
                </p>
              </div>
              <span className="inline-flex items-center gap-1.5 self-start rounded-full bg-surface-container-low px-3 py-1 text-label-sm text-primary sm:self-auto">
                <GraduationCap className="h-3.5 w-3.5" />
                <span>IELTS Academic</span>
              </span>
            </div>

            {formError && (
              <div
                role="alert"
                className="mt-5 flex items-start gap-2.5 rounded-xl border border-semantic-grammar/30 bg-semantic-grammar-bg px-3.5 py-3 text-body-sm text-red-800"
              >
                <AlertCircle className="mt-0.5 h-4 w-4 shrink-0 text-semantic-grammar" />
                <span>{formError}</span>
              </div>
            )}

            <form
              onSubmit={handleSaveProfile}
              className="mt-6 grid grid-cols-1 gap-6 md:grid-cols-2"
            >
              {/* Full Name */}
              <div className="flex flex-col gap-2">
                <label
                  htmlFor="full-name"
                  className="text-label-lg text-on-surface"
                >
                  Full Name
                </label>
                <input
                  id="full-name"
                  type="text"
                  value={fullName}
                  onChange={(e) => {
                    setFullName(e.target.value);
                    if (fieldErrors.fullName) {
                      setFieldErrors((prev) => ({ ...prev, fullName: "" }));
                    }
                  }}
                  placeholder="Enter your full name"
                  className={cn(
                    "w-full rounded-lg border bg-surface-container-lowest px-3.5 py-2.5 text-body-md text-on-surface placeholder:text-outline transition-colors focus:outline-none focus:ring-2",
                    fieldErrors.fullName
                      ? "border-semantic-grammar focus:border-semantic-grammar focus:ring-semantic-grammar/20"
                      : "border-outline-variant focus:border-primary-container focus:ring-primary-container/20"
                  )}
                />
                {fieldErrors.fullName && (
                  <p className="text-body-sm text-red-700">
                    {fieldErrors.fullName}
                  </p>
                )}
              </div>

              {/* Current English Level */}
              <div className="flex flex-col gap-2">
                <label
                  htmlFor="current-level"
                  className="text-label-lg text-on-surface"
                >
                  Current English Level
                </label>
                <select
                  id="current-level"
                  value={currentLevel}
                  onChange={(e) => setCurrentLevel(e.target.value)}
                  className="w-full rounded-lg border border-outline-variant bg-surface-container-lowest px-3.5 py-2.5 text-body-md text-on-surface transition-colors focus:border-primary-container focus:outline-none focus:ring-2 focus:ring-primary-container/20"
                >
                  {CURRENT_LEVEL_OPTIONS.map((option) => (
                    <option key={option.value || "empty"} value={option.value}>
                      {option.label}
                    </option>
                  ))}
                </select>
              </div>

              {/* Target IELTS Band Selector (4.0 to 9.0 in 0.5 increments) */}
              <div className="flex flex-col gap-2.5 md:col-span-2">
                <div className="flex items-center justify-between">
                  <label className="text-label-lg text-on-surface">
                    Target IELTS Band
                  </label>
                  <span className="inline-flex items-center gap-1.5 rounded-full bg-primary-fixed px-3 py-0.5 font-display text-label-lg font-bold tabular-nums text-primary">
                    Band {targetBand.toFixed(1)}
                  </span>
                </div>
                <div
                  role="radiogroup"
                  aria-label="Target IELTS Band"
                  className="grid grid-cols-4 gap-2 sm:grid-cols-6 md:grid-cols-11"
                >
                  {TARGET_BAND_OPTIONS.map((band) => {
                    const isSelected = Math.abs(targetBand - band) < 0.01;
                    return (
                      <button
                        key={band}
                        type="button"
                        role="radio"
                        aria-checked={isSelected}
                        onClick={() => setTargetBand(band)}
                        className={cn(
                          "rounded-lg border py-2 text-label-md tabular-nums transition-all duration-150 active:scale-[0.97]",
                          isSelected
                            ? "border-primary-container bg-primary-fixed font-semibold text-primary shadow-sm"
                            : "border-outline-variant bg-surface-container-lowest text-on-surface-variant hover:border-slate-400 hover:bg-surface-container-low hover:text-on-surface"
                        )}
                      >
                        {band.toFixed(1)}
                      </button>
                    );
                  })}
                </div>
                {fieldErrors.targetBand && (
                  <p className="text-body-sm text-red-700">
                    {fieldErrors.targetBand}
                  </p>
                )}
              </div>

              {/* Target Exam Date Picker */}
              <div className="flex flex-col gap-2">
                <div className="flex items-center justify-between">
                  <label
                    htmlFor="exam-date"
                    className="inline-flex items-center gap-1.5 text-label-lg text-on-surface"
                  >
                    <Calendar className="h-4 w-4 text-outline" />
                    <span>Target Exam Date</span>
                  </label>
                  {targetExamDate && (
                    <button
                      type="button"
                      onClick={() => setTargetExamDate("")}
                      className="text-label-md text-on-surface-variant hover:text-primary"
                    >
                      Clear
                    </button>
                  )}
                </div>
                <input
                  id="exam-date"
                  type="date"
                  value={targetExamDate}
                  onChange={(e) => setTargetExamDate(e.target.value)}
                  className="w-full rounded-lg border border-outline-variant bg-surface-container-lowest px-3.5 py-2.5 text-body-md text-on-surface transition-colors focus:border-primary-container focus:outline-none focus:ring-2 focus:ring-primary-container/20"
                />
              </div>

              {/* AI Feedback Language Selector */}
              <div className="flex flex-col gap-2">
                <label className="inline-flex items-center gap-1.5 text-label-lg text-on-surface">
                  <Globe className="h-4 w-4 text-outline" />
                  <span>AI Feedback Language</span>
                </label>
                <div
                  role="radiogroup"
                  aria-label="AI Feedback Language"
                  className="grid grid-cols-2 gap-2.5"
                >
                  {(
                    [
                      {
                        value: "VI",
                        title: "Tiếng Việt",
                        subtitle: "Giải thích lỗi bằng tiếng Việt",
                      },
                      {
                        value: "EN",
                        title: "English",
                        subtitle: "Academic examiner feedback",
                      },
                    ] as const
                  ).map((lang) => {
                    const isSelected = feedbackLanguage === lang.value;
                    return (
                      <button
                        key={lang.value}
                        type="button"
                        role="radio"
                        aria-checked={isSelected}
                        onClick={() => setFeedbackLanguage(lang.value)}
                        className={cn(
                          "flex flex-col items-start rounded-xl border px-3.5 py-2.5 text-left transition-all duration-150",
                          isSelected
                            ? "border-primary-container bg-primary-fixed/50 text-on-surface ring-1 ring-primary-container/25"
                            : "border-outline-variant bg-surface-container-lowest text-on-surface-variant hover:bg-surface-container-low"
                        )}
                      >
                        <span
                          className={cn(
                            "text-label-lg",
                            isSelected ? "font-semibold text-primary" : "text-on-surface"
                          )}
                        >
                          {lang.title}
                        </span>
                        <span className="mt-0.5 text-[11px] text-on-surface-variant">
                          {lang.subtitle}
                        </span>
                      </button>
                    );
                  })}
                </div>
              </div>

              {/* Save Footer */}
              <div className="flex flex-wrap items-center justify-between gap-4 border-t border-outline-variant/60 pt-4 md:col-span-2">
                <p className="text-body-sm text-on-surface-variant">
                  Signed in as{" "}
                  <span className="font-medium text-on-surface">
                    {user.email}
                  </span>
                </p>

                <button
                  type="submit"
                  disabled={saving}
                  className="inline-flex items-center gap-2 rounded-lg bg-primary-container px-5 py-2.5 text-label-lg text-on-primary shadow-sm transition-all duration-150 hover:bg-primary active:scale-[0.98] disabled:cursor-not-allowed disabled:opacity-70"
                >
                  {saving ? (
                    <>
                      <Loader2 className="h-4 w-4 animate-spin" />
                      <span>Saving...</span>
                    </>
                  ) : (
                    <span>Save Changes</span>
                  )}
                </button>
              </div>
            </form>
          </section>

          {/* Section 2: Plan & Billing */}
          <section
            aria-labelledby="plan-billing-heading"
            className="grid grid-cols-1 items-stretch gap-gutter lg:grid-cols-12"
          >
            {/* Left: Current Plan & Daily Credits (5 cols) */}
            <div className="flex flex-col justify-between gap-6 rounded-2xl border border-hairline bg-surface-container-lowest p-space-lg shadow-card-resting lg:col-span-5">
              <div className="flex flex-col gap-4">
                <div className="flex items-center justify-between">
                  <h2
                    id="plan-billing-heading"
                    className="font-display text-headline-sm text-on-surface"
                  >
                    Plan &amp; Billing
                  </h2>
                  <span className="rounded-full bg-surface-container-low px-2.5 py-1 text-label-sm text-on-surface-variant">
                    Current Plan
                  </span>
                </div>

                <div className="flex flex-col gap-3 rounded-xl border border-outline-variant/70 bg-surface-container-low/70 p-4">
                  <div className="flex items-center justify-between gap-2">
                    <span className="text-label-lg font-semibold text-on-surface">
                      {user.planType === "PRO"
                        ? "Pro Plan — Unlimited credits"
                        : `Free Plan — ${dailyRemaining}/${dailyLimit} daily credits`}
                    </span>
                    <span className="text-label-md font-semibold tabular-nums text-primary">
                      {Math.round(remainingRatio * 100)}%
                    </span>
                  </div>

                  {/* GPU-accelerated Progress Bar */}
                  <div
                    role="progressbar"
                    aria-valuemin={0}
                    aria-valuemax={dailyLimit}
                    aria-valuenow={dailyRemaining ?? dailyLimit}
                    className="h-2 w-full overflow-hidden rounded-full bg-surface-container-highest"
                  >
                    <motion.div
                      initial={false}
                      animate={{ scaleX: remainingRatio }}
                      transition={
                        prefersReducedMotion
                          ? { duration: 0.05 }
                          : { type: "spring", stiffness: 320, damping: 30 }
                      }
                      className="h-full w-full origin-left rounded-full bg-primary-container"
                    />
                  </div>

                  <p className="text-body-sm text-on-surface-variant">
                    Daily credits reset at 00:00 UTC+7. Upgrade to Pro for
                    unlimited essay evaluations and Band 8.0+ lexical rewrites.
                  </p>
                </div>

                {/* Pro Benefits Checklist */}
                <div className="flex flex-col gap-2.5 pt-1">
                  <span className="text-label-sm uppercase text-on-surface-variant">
                    Included in Pro
                  </span>
                  <ul className="flex flex-col gap-2.5 text-body-sm text-on-surface">
                    {[
                      "Unlimited Task 1 & Task 2 AI grading",
                      "Line-by-line Band 8.0+ vocabulary upgrades",
                      "Full IELTS rubric breakdown & progress analytics",
                    ].map((benefit) => (
                      <li key={benefit} className="flex items-center gap-2.5">
                        <CheckCircle2 className="h-4 w-4 shrink-0 text-secondary" />
                        <span>{benefit}</span>
                      </li>
                    ))}
                  </ul>
                </div>
              </div>

              <div className="flex items-center justify-between border-t border-outline-variant/60 pt-4 text-body-sm text-on-surface-variant">
                <span>Role: {user.role}</span>
                <span className="font-medium tabular-nums text-on-surface">
                  Credit balance: {user.creditBalance}
                </span>
              </div>
            </div>

            {/* Right: Upgrade to Pro (VietQR Preview for Stage 5) (7 cols) */}
            <div className="flex flex-col justify-between gap-6 rounded-2xl border border-hairline bg-surface-container-lowest p-space-lg shadow-card-resting lg:col-span-7">
              <div className="flex flex-col justify-between gap-3 border-b border-outline-variant/60 pb-4 sm:flex-row sm:items-center">
                <div>
                  <div className="flex flex-wrap items-center gap-2.5">
                    <h3 className="font-display text-headline-sm text-on-surface">
                      Upgrade to Pro
                    </h3>
                    <span className="inline-flex items-center gap-1 rounded-full bg-secondary-fixed/50 px-2.5 py-0.5 text-label-sm text-on-secondary-fixed-variant">
                      <Zap className="h-3 w-3" />
                      <span>VietQR · Stage 5 Preview</span>
                    </span>
                  </div>
                  <p className="mt-0.5 text-body-sm text-on-surface-variant">
                    Scan with any Vietnamese banking app via VietQR once billing
                    activates in Stage 5.
                  </p>
                </div>
                <div className="text-left sm:text-right">
                  <div className="font-display text-headline-md tabular-nums text-on-surface">
                    99,000 VND
                    <span className="font-sans text-body-sm font-normal text-on-surface-variant">
                      /month
                    </span>
                  </div>
                </div>
              </div>

              {/* VietQR Panel Preview */}
              <div className="grid grid-cols-1 items-center gap-6 sm:grid-cols-12">
                <div className="flex flex-col items-center justify-center rounded-xl border border-outline-variant bg-surface-container-low/60 p-4 sm:col-span-5">
                  <div className="flex h-36 w-36 items-center justify-center rounded-lg border border-outline-variant bg-surface-container-lowest p-2 shadow-card-elevated">
                    <VietQrPreviewGlyph />
                  </div>
                  <span className="mt-2.5 text-label-sm text-on-surface-variant">
                    VIETQR &middot; NAPAS 24/7
                  </span>
                </div>

                <div className="flex flex-col gap-3.5 sm:col-span-7">
                  <div className="flex flex-col gap-2 rounded-xl border border-outline-variant/70 bg-surface-container-low/50 p-3.5 text-body-sm">
                    <div className="flex items-center justify-between">
                      <span className="text-on-surface-variant">Bank</span>
                      <span className="font-medium text-on-surface">
                        MB Bank (Military Bank)
                      </span>
                    </div>
                    <div className="flex items-center justify-between">
                      <span className="text-on-surface-variant">
                        Account Name
                      </span>
                      <span className="font-medium text-on-surface">
                        BANDCRAFT AI TECH
                      </span>
                    </div>
                    <div className="flex items-center justify-between">
                      <span className="text-on-surface-variant">Amount</span>
                      <span className="font-semibold tabular-nums text-primary">
                        99,000 VND
                      </span>
                    </div>
                    <div className="mt-1 flex items-center justify-between border-t border-outline-variant/60 pt-2">
                      <span className="text-on-surface-variant">
                        Transfer Memo
                      </span>
                      <button
                        type="button"
                        onClick={() => void handleCopyMemo()}
                        className="inline-flex items-center gap-1.5 font-semibold text-on-surface transition-colors hover:text-primary"
                      >
                        <span className="tabular-nums">{memoCode}</span>
                        {copiedMemo ? (
                          <Check className="h-3.5 w-3.5 text-secondary" />
                        ) : (
                          <Copy className="h-3.5 w-3.5" />
                        )}
                      </button>
                    </div>
                  </div>

                  <button
                    type="button"
                    onClick={() =>
                      showToast(
                        "VietQR payment verification & Pro activation will be connected in Stage 5.",
                        "info"
                      )
                    }
                    className="inline-flex w-full items-center justify-center gap-2 rounded-lg border border-primary-container/30 bg-primary-fixed/40 px-4 py-2.5 text-label-lg font-medium text-primary transition-colors duration-150 hover:bg-primary-fixed"
                  >
                    <QrCode className="h-4 w-4" />
                    <span>Preview Pro Checkout (Stage 5)</span>
                  </button>
                </div>
              </div>
            </div>
          </section>
        </main>
      </div>

      {/* Smooth Toast Notification */}
      <AnimatePresence>
        {toast && (
          <motion.div
            key={toast.id}
            role="status"
            aria-live="polite"
            initial={
              prefersReducedMotion ? { opacity: 1 } : { opacity: 0, y: 16 }
            }
            animate={{ opacity: 1, y: 0 }}
            exit={prefersReducedMotion ? { opacity: 0 } : { opacity: 0, y: 12 }}
            transition={{ duration: 0.2, ease: [0.16, 1, 0.3, 1] }}
            className="fixed bottom-6 right-6 z-50 flex items-center gap-2.5 rounded-xl border border-hairline bg-inverse-surface px-4 py-3 text-body-sm text-inverse-on-surface shadow-card-elevated"
          >
            <CheckCircle2
              className={cn(
                "h-4 w-4 shrink-0",
                toast.tone === "success"
                  ? "text-secondary-fixed-dim"
                  : "text-inverse-primary"
              )}
            />
            <span>{toast.message}</span>
          </motion.div>
        )}
      </AnimatePresence>
    </div>
  );
}
