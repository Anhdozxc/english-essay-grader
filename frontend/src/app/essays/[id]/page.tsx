"use client";

import React, { useCallback, useEffect, useMemo, useState } from "react";
import Link from "next/link";
import { useParams, useRouter } from "next/navigation";
import { AnimatePresence, motion, useReducedMotion } from "framer-motion";
import {
  AlertCircle,
  ArrowDown,
  ArrowLeft,
  BookOpen,
  Check,
  CheckCircle2,
  Copy,
  Download,
  FileText,
  Layers,
  Loader2,
  RefreshCw,
  RotateCw,
  ShieldCheck,
  Sparkles,
} from "lucide-react";
import { AppSidebar } from "@/components/layout/AppSidebar";
import { ScoreRingGauge } from "@/components/grading/ScoreRingGauge";
import { useAuth } from "@/contexts/AuthContext";
import {
  ApiError,
  gradingApi,
  type CriterionScore,
  type GradingEvaluationResponse,
} from "@/lib/api";
import { cn } from "@/lib/utils";

function formatElapsedMMSS(totalSeconds: number): string {
  const safe = Math.max(0, Math.floor(totalSeconds));
  const mins = Math.floor(safe / 60);
  const secs = safe % 60;
  return `${String(mins).padStart(2, "0")}:${String(secs).padStart(2, "0")}`;
}

function getCriterionBarColor(ratio: number): string {
  if (ratio >= 0.78) return "bg-secondary";
  if (ratio >= 0.62) return "bg-primary-container";
  return "bg-semantic-vocab";
}

function formatCefrBadge(evaluation: GradingEvaluationResponse): string {
  if (evaluation.examSystem === "VSTEP_MOET") {
    if (evaluation.cefrLevel === "BELOW_B1") {
      return "Below VSTEP B1";
    }
    return `VSTEP ${evaluation.cefrLevel}`;
  }
  return `Band ${evaluation.overallScore.toFixed(1)} · CEFR ${evaluation.cefrLevel}`;
}

export default function EssayGradingResultPage() {
  const params = useParams<{ id: string }>();
  const router = useRouter();
  const prefersReducedMotion = useReducedMotion();
  const { isAuthenticated, isLoading: authLoading } = useAuth();

  const essayId = typeof params?.id === "string" ? params.id : "";

  const [evaluation, setEvaluation] =
    useState<GradingEvaluationResponse | null>(null);
  const [loading, setLoading] = useState<boolean>(true);
  const [errorState, setErrorState] = useState<{
    status: number;
    message: string;
  } | null>(null);
  const [copiedUpgradeIndex, setCopiedUpgradeIndex] = useState<number | null>(
    null
  );
  const [toastMessage, setToastMessage] = useState<string | null>(null);

  useEffect(() => {
    if (!authLoading && !isAuthenticated) {
      router.replace("/login");
    }
  }, [authLoading, isAuthenticated, router]);

  const showToast = useCallback((message: string) => {
    setToastMessage(message);
    window.setTimeout(() => {
      setToastMessage((curr) => (curr === message ? null : curr));
    }, 2600);
  }, []);

  const fetchLatestEvaluation = useCallback(async () => {
    if (!essayId) return;
    setLoading(true);
    setErrorState(null);
    try {
      const data = await gradingApi.getLatestEvaluation(essayId);
      setEvaluation(data);
    } catch (error) {
      if (error instanceof ApiError) {
        setErrorState({ status: error.status, message: error.message });
      } else {
        setErrorState({
          status: 0,
          message: "Unable to load grading results. Please try again.",
        });
      }
    } finally {
      setLoading(false);
    }
  }, [essayId]);

  useEffect(() => {
    if (authLoading || !isAuthenticated || !essayId) return;
    void fetchLatestEvaluation();
  }, [authLoading, isAuthenticated, essayId, fetchLatestEvaluation]);

  const paragraphs = useMemo(() => {
    if (!evaluation?.essayContent) return [];
    return evaluation.essayContent
      .split(/\n\s*\n+/)
      .map((segment) => segment.trim())
      .filter(Boolean);
  }, [evaluation?.essayContent]);

  const criteriaList = useMemo<CriterionScore[]>(() => {
    if (!evaluation) return [];
    return [
      evaluation.criteria.taskResponse,
      evaluation.criteria.coherenceCohesion,
      evaluation.criteria.lexicalResource,
      evaluation.criteria.grammaticalRange,
    ];
  }, [evaluation]);

  const handleCopyUpgrade = async (sentence: string, index: number) => {
    try {
      await navigator.clipboard.writeText(sentence);
      setCopiedUpgradeIndex(index);
      showToast("Upgraded sentence copied to clipboard.");
      window.setTimeout(() => {
        setCopiedUpgradeIndex((curr) => (curr === index ? null : curr));
      }, 1600);
    } catch {
      showToast("Unable to access clipboard in this browser context.");
    }
  };

  if (authLoading || !isAuthenticated) {
    return (
      <div className="flex min-h-screen items-center justify-center bg-background">
        <div className="flex items-center gap-3 rounded-xl border border-hairline bg-surface-container-lowest px-5 py-3.5 shadow-card-resting">
          <Loader2 className="h-4 w-4 animate-spin text-primary-container" />
          <span className="text-body-md text-on-surface-variant">
            Verifying session...
          </span>
        </div>
      </div>
    );
  }

  return (
    <div className="flex min-h-screen flex-col bg-background text-on-surface md:h-screen md:flex-row md:overflow-hidden">
      <AppSidebar />

      <div className="flex min-w-0 flex-1 flex-col md:h-screen md:overflow-hidden">
        {/* Top Results Header Bar */}
        <header className="z-20 flex shrink-0 flex-wrap items-center justify-between gap-3 border-b border-hairline bg-surface-container-lowest px-4 py-3.5 sm:px-6">
          <div className="flex min-w-0 flex-1 items-center gap-3">
            <Link
              href={essayId ? `/studio?essayId=${essayId}` : "/studio"}
              className="inline-flex items-center gap-1.5 rounded-lg border border-hairline bg-surface-container-lowest px-3 py-1.5 text-label-md font-medium text-on-surface-variant transition-colors hover:bg-surface-container-low hover:text-on-surface"
            >
              <ArrowLeft className="h-4 w-4" />
              <span>Back to Studio</span>
            </Link>

            {evaluation && (
              <div className="min-w-0 flex-1">
                <div className="flex flex-wrap items-center gap-2">
                  <h1 className="truncate font-display text-headline-sm font-bold text-on-surface">
                    {evaluation.essayTitle}
                  </h1>
                  <span
                    className={cn(
                      "inline-flex items-center rounded-full px-2.5 py-0.5 text-label-sm font-semibold",
                      evaluation.examSystem === "VSTEP_MOET"
                        ? "bg-secondary-fixed/70 text-on-secondary-fixed-variant"
                        : "bg-primary-fixed text-on-primary-fixed-variant"
                    )}
                  >
                    {evaluation.examSystemLabel}
                  </span>
                  <span className="inline-flex items-center rounded-full border border-outline-variant/70 bg-surface-container-low px-2.5 py-0.5 text-label-sm tabular-nums text-on-surface-variant">
                    v{evaluation.versionNo}
                  </span>
                  <span className="hidden items-center gap-1 text-label-md tabular-nums text-on-surface-variant sm:inline-flex">
                    <FileText className="h-3.5 w-3.5 text-outline" />
                    <span>{evaluation.wordCount} words</span>
                  </span>
                </div>
              </div>
            )}
          </div>

          {/* Upcoming Stage Action Controls (Stage 4A / Stage 4B placeholders) */}
          <div className="flex shrink-0 items-center gap-2.5">
            <button
              type="button"
              onClick={() =>
                showToast(
                  "Export PDF Examiner Report is scheduled for Stage 4B."
                )
              }
              className="inline-flex items-center gap-2 rounded-lg border border-outline-variant bg-surface-container-lowest px-3.5 py-2 text-label-md font-medium text-on-surface transition-colors hover:bg-surface-container-low active:scale-[0.98]"
            >
              <Download className="h-4 w-4 text-on-surface-variant" />
              <span className="hidden sm:inline">Export PDF</span>
            </button>

            <button
              type="button"
              onClick={() =>
                showToast(
                  "Revise & Rescore multi-version loop (v1 -> v2) unlocks in Stage 4A."
                )
              }
              className="inline-flex items-center gap-2 rounded-lg bg-primary-container px-4 py-2 text-label-md font-semibold text-on-primary shadow-sm transition-all duration-150 hover:bg-primary active:scale-[0.98]"
            >
              <RotateCw className="h-4 w-4" />
              <span>Revise &amp; Rescore</span>
            </button>
          </div>
        </header>

        {/* Main Body: Loading / Error / 60-40 Split-Pane Results */}
        {loading ? (
          <div className="flex flex-1 flex-col gap-6 overflow-y-auto p-6 lg:flex-row lg:p-8">
            <div className="w-full space-y-4 lg:w-[60%]">
              <div className="h-10 w-72 animate-pulse rounded-xl bg-surface-container-low" />
              <div className="h-28 w-full animate-pulse rounded-2xl bg-surface-container-lowest" />
              <div className="h-96 w-full animate-pulse rounded-2xl bg-surface-container-lowest" />
            </div>
            <div className="w-full space-y-4 lg:w-[40%]">
              <div className="h-36 w-full animate-pulse rounded-2xl bg-surface-container-lowest" />
              <div className="grid grid-cols-2 gap-3.5">
                <div className="h-36 animate-pulse rounded-2xl bg-surface-container-lowest" />
                <div className="h-36 animate-pulse rounded-2xl bg-surface-container-lowest" />
                <div className="h-36 animate-pulse rounded-2xl bg-surface-container-lowest" />
                <div className="h-36 animate-pulse rounded-2xl bg-surface-container-lowest" />
              </div>
            </div>
          </div>
        ) : errorState || !evaluation ? (
          <div className="flex flex-1 items-center justify-center p-6">
            <div className="w-full max-w-md rounded-2xl border border-hairline bg-surface-container-lowest p-6 text-center shadow-card-resting">
              <div className="mx-auto flex h-12 w-12 items-center justify-center rounded-full bg-semantic-grammar-bg text-semantic-grammar">
                <AlertCircle className="h-6 w-6" />
              </div>
              <h2 className="mt-4 font-display text-headline-sm text-on-surface">
                {errorState?.status === 404
                  ? "Evaluation not found yet"
                  : errorState?.status === 403
                    ? "Access restricted"
                    : "Could not load evaluation"}
              </h2>
              <p className="mt-2 text-body-md text-on-surface-variant">
                {errorState?.message ??
                  "This essay does not have a saved evaluation yet."}
              </p>
              <div className="mt-6 flex items-center justify-center gap-3">
                <button
                  type="button"
                  onClick={() => void fetchLatestEvaluation()}
                  className="inline-flex items-center gap-2 rounded-lg border border-outline-variant bg-surface-container-lowest px-4 py-2 text-label-lg text-on-surface hover:bg-surface-container-low"
                >
                  <RefreshCw className="h-4 w-4" />
                  <span>Retry</span>
                </button>
                <Link
                  href={essayId ? `/studio?essayId=${essayId}` : "/studio"}
                  className="inline-flex items-center gap-2 rounded-lg bg-primary-container px-4 py-2 text-label-lg text-on-primary hover:bg-primary"
                >
                  <ArrowLeft className="h-4 w-4" />
                  <span>Back to Studio</span>
                </Link>
              </div>
            </div>
          </div>
        ) : (
          <main className="flex min-h-0 flex-1 flex-col lg:flex-row lg:overflow-hidden">
            {/* LEFT PANE (60%): Calm Focus Essay Reading Pane */}
            <section className="w-full border-b border-hairline bg-background px-5 py-6 sm:px-8 lg:h-full lg:w-[60%] lg:overflow-y-auto lg:border-b-0 lg:border-r lg:px-10 lg:py-8">
              <div className="mx-auto max-w-3xl space-y-6">
                {/* 3-Group Diagnostic Count Bar (ready for Stage 4A Inline Highlights) */}
                <div className="flex flex-wrap items-center justify-between gap-3 border-b border-outline-variant/60 pb-4">
                  <div className="flex flex-wrap items-center gap-2">
                    <span className="mr-1 text-label-sm uppercase tracking-wider text-on-surface-variant">
                      Diagnostic Findings:
                    </span>

                    <span className="inline-flex items-center gap-1.5 rounded-full bg-semantic-grammar-bg px-2.5 py-1 text-label-md font-medium text-red-700 border border-red-200/70">
                      <span className="h-2 w-2 rounded-full bg-semantic-grammar" />
                      <span>Grammar</span>
                      <span className="font-semibold tabular-nums">
                        ({evaluation.annotationCounts.grammar})
                      </span>
                    </span>

                    <span className="inline-flex items-center gap-1.5 rounded-full bg-semantic-vocab-bg px-2.5 py-1 text-label-md font-medium text-amber-800 border border-amber-200/70">
                      <span className="h-2 w-2 rounded-full bg-semantic-vocab" />
                      <span>Lexical</span>
                      <span className="font-semibold tabular-nums">
                        ({evaluation.annotationCounts.lexical})
                      </span>
                    </span>

                    <span className="inline-flex items-center gap-1.5 rounded-full bg-primary-fixed/75 px-2.5 py-1 text-label-md font-medium text-on-primary-fixed-variant border border-primary-fixed-dim/70">
                      <span className="h-2 w-2 rounded-full bg-primary-container" />
                      <span>Coherence</span>
                      <span className="font-semibold tabular-nums">
                        ({evaluation.annotationCounts.coherence})
                      </span>
                    </span>
                  </div>

                  <div className="text-label-md tabular-nums text-on-surface-variant">
                    {evaluation.wordCount} words &middot; {paragraphs.length}{" "}
                    {paragraphs.length === 1 ? "paragraph" : "paragraphs"}
                    {evaluation.timeSpentSeconds > 0
                      ? ` · ${formatElapsedMMSS(evaluation.timeSpentSeconds)}`
                      : ""}
                  </div>
                </div>

                {/* Essay Prompt Callout */}
                <div className="rounded-xl border border-outline-variant/60 bg-surface-container-low/65 p-5">
                  <div className="flex items-center gap-2 text-label-sm uppercase tracking-wider text-primary">
                    <BookOpen className="h-3.5 w-3.5" />
                    <span>Essay Prompt</span>
                  </div>
                  <p className="mt-2 font-essay text-[16px] leading-[1.65] text-on-surface">
                    {evaluation.promptText}
                  </p>
                </div>

                {/* Student Essay Reading Pane (Newsreader 18px / 30px) */}
                <article className="rounded-2xl border border-hairline bg-surface-container-lowest p-7 shadow-card-resting sm:p-9 lg:p-10">
                  <div className="mb-5 flex items-center justify-between border-b border-outline-variant/40 pb-3.5">
                    <span className="text-label-md font-medium text-on-surface-variant">
                      Submitted Essay &middot; Version {evaluation.versionNo}
                    </span>
                    <span className="inline-flex items-center gap-1.5 text-label-sm text-outline">
                      <Layers className="h-3.5 w-3.5" />
                      <span>
                        Interactive 3-color inline highlights arrive in Stage 4A
                      </span>
                    </span>
                  </div>

                  <div className="space-y-6 font-essay text-essay-reading text-on-surface">
                    {paragraphs.map((paragraph, idx) => (
                      <p key={idx} className="whitespace-pre-line">
                        {paragraph}
                      </p>
                    ))}
                  </div>
                </article>
              </div>
            </section>

            {/* RIGHT PANE (40%): Score Reveal & Examiner Feedback Inspector */}
            <aside className="w-full bg-surface-container-low/45 px-5 py-6 sm:px-6 lg:h-full lg:w-[40%] lg:overflow-y-auto lg:py-8">
              <div className="mx-auto max-w-xl space-y-6">
                {/* Overall Score Reveal Hero Card */}
                <motion.section
                  initial={
                    prefersReducedMotion
                      ? { opacity: 1 }
                      : { opacity: 0, y: 12 }
                  }
                  animate={{ opacity: 1, y: 0 }}
                  transition={{
                    type: "spring",
                    stiffness: 320,
                    damping: 28,
                  }}
                  className="rounded-2xl border border-hairline bg-surface-container-lowest p-6 shadow-band-glow"
                >
                  <div className="flex flex-col gap-5 sm:flex-row sm:items-center sm:justify-between">
                    <div className="space-y-2">
                      <span className="text-label-sm uppercase tracking-wider text-primary">
                        {evaluation.examSystem === "VSTEP_MOET"
                          ? "Overall VSTEP Score"
                          : "Overall Band Score"}
                      </span>

                      <div className="flex flex-wrap items-baseline gap-2.5">
                        <span className="font-display text-headline-lg leading-none tabular-nums text-on-surface">
                          {evaluation.overallScore.toFixed(1)}
                        </span>
                        <span className="inline-flex items-center rounded-full bg-primary-fixed px-3 py-1 text-label-md font-semibold text-on-primary-fixed-variant">
                          {formatCefrBadge(evaluation)}
                        </span>
                      </div>

                      <p className="text-body-sm text-on-surface-variant">
                        {evaluation.cefrDescription}
                      </p>
                    </div>

                    <ScoreRingGauge
                      score={evaluation.overallScore}
                      scaleMax={evaluation.scaleMax}
                    />
                  </div>

                  {/* Calibration Provenance Transparency Line */}
                  <div className="mt-5 flex flex-wrap items-center justify-between gap-2 border-t border-outline-variant/45 pt-4">
                    <div className="inline-flex items-center gap-2 text-label-md font-medium text-secondary">
                      <ShieldCheck className="h-4 w-4 shrink-0" />
                      <span>
                        Calibrated against Official Rubric &amp;{" "}
                        <strong className="tabular-nums">
                          {evaluation.anchorCountUsed}
                        </strong>{" "}
                        Anchor Essays
                      </span>
                    </div>
                    <span className="text-label-sm tabular-nums text-outline">
                      {evaluation.rubricVersion}
                    </span>
                  </div>
                </motion.section>

                {/* 4 Official Criteria Cards (2x2 Bento Grid) */}
                <section className="space-y-3">
                  <div className="flex items-center justify-between">
                    <h2 className="font-display text-headline-sm text-on-surface">
                      4-Criteria Breakdown
                    </h2>
                    <span className="text-label-md tabular-nums text-on-surface-variant">
                      Scale 0.0 – {evaluation.scaleMax.toFixed(1)}
                    </span>
                  </div>

                  <div className="grid grid-cols-1 gap-3.5 sm:grid-cols-2">
                    {criteriaList.map((criterion, index) => {
                      const ratio =
                        evaluation.scaleMax > 0
                          ? Math.max(
                              0,
                              Math.min(1, criterion.score / evaluation.scaleMax)
                            )
                          : 0;
                      const barColor = getCriterionBarColor(ratio);

                      return (
                        <motion.div
                          key={criterion.code}
                          initial={
                            prefersReducedMotion
                              ? { opacity: 1 }
                              : { opacity: 0, y: 10 }
                          }
                          animate={{ opacity: 1, y: 0 }}
                          transition={{
                            duration: prefersReducedMotion ? 0.05 : 0.25,
                            delay: prefersReducedMotion ? 0 : index * 0.05,
                          }}
                          className="flex flex-col justify-between rounded-2xl border border-hairline bg-surface-container-lowest p-4 shadow-card-resting"
                        >
                          <div>
                            <div className="flex items-start justify-between gap-2">
                              <span className="text-label-md font-semibold text-on-surface">
                                {criterion.label}
                              </span>
                              <span className="font-display text-headline-sm font-bold tabular-nums text-on-surface">
                                {criterion.score.toFixed(1)}
                              </span>
                            </div>

                            <div className="mt-2.5 h-1.5 w-full overflow-hidden rounded-full bg-surface-container">
                              <motion.div
                                className={cn("h-full rounded-full", barColor)}
                                initial={{
                                  width: prefersReducedMotion
                                    ? `${Math.round(ratio * 100)}%`
                                    : "0%",
                                }}
                                animate={{
                                  width: `${Math.round(ratio * 100)}%`,
                                }}
                                transition={{
                                  duration: prefersReducedMotion ? 0.05 : 0.55,
                                  ease: [0.16, 1, 0.3, 1],
                                  delay: prefersReducedMotion ? 0 : 0.1 + index * 0.05,
                                }}
                              />
                            </div>

                            <p className="mt-3 text-body-sm text-on-surface-variant">
                              {criterion.comment}
                            </p>
                          </div>

                          {(criterion.strengths.length > 0 ||
                            criterion.weaknesses.length > 0) && (
                            <div className="mt-3 space-y-1.5 border-t border-outline-variant/40 pt-2.5 text-[12px] leading-[17px]">
                              {criterion.strengths.slice(0, 1).map((item, idx) => (
                                <div
                                  key={`s-${idx}`}
                                  className="flex items-start gap-1.5 text-on-secondary-container"
                                >
                                  <CheckCircle2 className="mt-0.5 h-3.5 w-3.5 shrink-0 text-secondary" />
                                  <span>{item}</span>
                                </div>
                              ))}
                              {criterion.weaknesses.slice(0, 1).map((item, idx) => (
                                <div
                                  key={`w-${idx}`}
                                  className="flex items-start gap-1.5 text-amber-800"
                                >
                                  <AlertCircle className="mt-0.5 h-3.5 w-3.5 shrink-0 text-semantic-vocab" />
                                  <span>{item}</span>
                                </div>
                              ))}
                            </div>
                          )}
                        </motion.div>
                      );
                    })}
                  </div>
                </section>

                {/* Overall Summary Feedback Block */}
                <section className="rounded-2xl border border-hairline bg-surface-container-lowest p-5 shadow-card-resting">
                  <div className="flex items-center justify-between gap-2">
                    <div className="flex items-center gap-2">
                      <Sparkles className="h-4 w-4 text-primary-container" />
                      <h2 className="font-display text-headline-sm text-on-surface">
                        Overall Summary Feedback
                      </h2>
                    </div>
                    <span className="rounded-full bg-surface-container-low px-2.5 py-0.5 text-label-sm font-semibold text-on-surface-variant">
                      {evaluation.feedbackLanguage}
                    </span>
                  </div>
                  <p className="mt-3 whitespace-pre-line text-body-md leading-relaxed text-on-surface-variant">
                    {evaluation.summaryFeedback}
                  </p>
                </section>

                {/* Band 8.0+ / C1 Sentence Upgrades Preview */}
                {evaluation.band8Upgrades.length > 0 && (
                  <section className="space-y-3">
                    <div className="flex items-center justify-between">
                      <h2 className="font-display text-headline-sm text-on-surface">
                        {evaluation.examSystem === "VSTEP_MOET"
                          ? "C1 Academic Sentence Upgrades"
                          : "Band 8.0+ Sentence Upgrades"}
                      </h2>
                      <span className="text-label-md tabular-nums text-on-surface-variant">
                        {evaluation.band8Upgrades.length}{" "}
                        {evaluation.band8Upgrades.length === 1
                          ? "upgrade"
                          : "upgrades"}
                      </span>
                    </div>

                    <div className="space-y-3">
                      {evaluation.band8Upgrades.map((upgrade, idx) => {
                        const isCopied = copiedUpgradeIndex === idx;
                        return (
                          <div
                            key={idx}
                            className="rounded-2xl border border-hairline bg-surface-container-lowest p-4 shadow-card-resting"
                          >
                            <div className="mb-2.5 flex items-center justify-between gap-2">
                              <span className="inline-flex items-center gap-1.5 rounded-full bg-semantic-upgrade-bg px-2.5 py-0.5 text-label-sm font-semibold text-on-secondary-container">
                                <span className="h-1.5 w-1.5 rounded-full bg-semantic-upgrade" />
                                <span>
                                  {evaluation.examSystem === "VSTEP_MOET"
                                    ? "C1 Academic Rewrite"
                                    : "Band 8.0+ Rewrite"}
                                </span>
                              </span>

                              <button
                                type="button"
                                onClick={() =>
                                  void handleCopyUpgrade(
                                    upgrade.upgradedSentence,
                                    idx
                                  )
                                }
                                className={cn(
                                  "inline-flex items-center gap-1 rounded-lg border px-2.5 py-1 text-label-md transition-colors",
                                  isCopied
                                    ? "border-secondary/40 bg-secondary-container/25 text-secondary"
                                    : "border-outline-variant/60 text-on-surface-variant hover:bg-surface-container-low hover:text-on-surface"
                                )}
                              >
                                {isCopied ? (
                                  <>
                                    <Check className="h-3.5 w-3.5" />
                                    <span>Copied</span>
                                  </>
                                ) : (
                                  <>
                                    <Copy className="h-3.5 w-3.5" />
                                    <span>Copy</span>
                                  </>
                                )}
                              </button>
                            </div>

                            <div className="space-y-2 text-body-sm">
                              <div className="rounded-lg border border-outline-variant/50 bg-surface-container-low/50 p-2.5 text-on-surface-variant line-through">
                                {upgrade.originalSentence}
                              </div>

                              <div className="flex items-center gap-1 text-label-sm text-secondary">
                                <ArrowDown className="h-3.5 w-3.5" />
                                <span>Upgraded Academic English</span>
                              </div>

                              <div className="rounded-lg border border-secondary/30 bg-semantic-upgrade-bg/75 p-3 font-essay text-[16px] leading-[1.6] text-on-secondary-fixed">
                                {upgrade.upgradedSentence}
                              </div>
                            </div>

                            {upgrade.improvements.length > 0 && (
                              <ul className="mt-2.5 list-disc space-y-1 pl-4 text-body-sm text-on-surface-variant">
                                {upgrade.improvements.map((note, noteIdx) => (
                                  <li key={noteIdx}>{note}</li>
                                ))}
                              </ul>
                            )}
                          </div>
                        );
                      })}
                    </div>
                  </section>
                )}

                {/* Subtle Model & Performance Telemetry Footer */}
                <div className="flex flex-wrap items-center justify-between gap-2 rounded-xl border border-outline-variant/45 bg-surface-container-lowest/75 px-4 py-2.5 text-label-sm text-outline">
                  <span>Engine: {evaluation.modelName}</span>
                  <span className="tabular-nums">
                    {(evaluation.latencyMs / 1000).toFixed(1)}s &middot;{" "}
                    {evaluation.promptTokens + evaluation.completionTokens} tokens
                  </span>
                </div>
              </div>
            </aside>
          </main>
        )}
      </div>

      {/* Subtle Toast Notification */}
      <AnimatePresence>
        {toastMessage && (
          <motion.div
            key={toastMessage}
            role="status"
            aria-live="polite"
            initial={
              prefersReducedMotion ? { opacity: 1 } : { opacity: 0, y: 10 }
            }
            animate={{ opacity: 1, y: 0 }}
            exit={prefersReducedMotion ? { opacity: 0 } : { opacity: 0, y: 8 }}
            transition={{ duration: 0.16 }}
            className="fixed bottom-6 right-6 z-50 flex items-center gap-2 rounded-lg bg-inverse-surface px-4 py-2.5 text-label-md text-inverse-on-surface shadow-card-elevated"
          >
            <Check className="h-4 w-4 text-secondary-fixed-dim" />
            <span>{toastMessage}</span>
          </motion.div>
        )}
      </AnimatePresence>
    </div>
  );
}
