"use client";

import React from "react";
import { AnimatePresence, motion, useReducedMotion } from "framer-motion";
import {
  AlertCircle,
  Check,
  Loader2,
  RefreshCw,
  ShieldCheck,
  Sparkles,
  X,
} from "lucide-react";
import type { ExamSystem } from "@/lib/api";
import { cn } from "@/lib/utils";

export const GRADING_STEPS = [
  "Saving draft...",
  "Loading Official Rubric & Anchor Essays...",
  "Evaluating 4 criteria with Gemini...",
  "Validating & saving score...",
] as const;

interface GradingProgressOverlayProps {
  open: boolean;
  activeStep: number; // 0..3 while in progress, 4 when all done
  examSystem: ExamSystem;
  errorMessage: string | null;
  onRetry: () => void;
  onClose: () => void;
}

export function GradingProgressOverlay({
  open,
  activeStep,
  examSystem,
  errorMessage,
  onRetry,
  onClose,
}: GradingProgressOverlayProps) {
  const prefersReducedMotion = useReducedMotion();
  const isError = Boolean(errorMessage);
  const examLabel =
    examSystem === "VSTEP_MOET"
      ? "VSTEP - Bộ GD&ĐT (0–10.0)"
      : "IELTS Task 2 (0–9.0)";

  return (
    <AnimatePresence>
      {open && (
        <div
          role="dialog"
          aria-modal="true"
          aria-labelledby="grading-progress-title"
          className="fixed inset-0 z-50 flex items-center justify-center p-4"
        >
          <motion.div
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            transition={{ duration: prefersReducedMotion ? 0.05 : 0.18 }}
            className="fixed inset-0 bg-on-surface/45 backdrop-blur-sm"
          />

          <motion.div
            initial={
              prefersReducedMotion
                ? { opacity: 0 }
                : { opacity: 0, scale: 0.96, y: 10 }
            }
            animate={{ opacity: 1, scale: 1, y: 0 }}
            exit={
              prefersReducedMotion
                ? { opacity: 0 }
                : { opacity: 0, scale: 0.97, y: 8 }
            }
            transition={{
              type: "spring",
              stiffness: 360,
              damping: 30,
            }}
            className="relative z-10 w-full max-w-md rounded-2xl border border-hairline bg-surface-container-lowest p-6 shadow-card-elevated"
          >
            {/* Header */}
            <div className="flex items-start justify-between gap-3">
              <div className="flex items-center gap-3">
                <div
                  className={cn(
                    "flex h-10 w-10 shrink-0 items-center justify-center rounded-xl",
                    isError
                      ? "bg-semantic-grammar-bg text-semantic-grammar"
                      : "bg-primary-fixed text-primary"
                  )}
                >
                  {isError ? (
                    <AlertCircle className="h-5 w-5" />
                  ) : (
                    <Sparkles className="h-5 w-5" />
                  )}
                </div>
                <div>
                  <h2
                    id="grading-progress-title"
                    className="font-display text-headline-sm text-on-surface"
                  >
                    {isError
                      ? "Grading could not complete"
                      : "Examiner Evaluation in Progress"}
                  </h2>
                  <p className="text-label-md text-on-surface-variant">
                    {examLabel}
                  </p>
                </div>
              </div>

              {isError && (
                <button
                  type="button"
                  onClick={onClose}
                  aria-label="Close grading status dialog"
                  className="rounded-lg p-1 text-on-surface-variant hover:bg-surface-container-low hover:text-on-surface"
                >
                  <X className="h-4 w-4" />
                </button>
              )}
            </div>

            {/* Stepper List */}
            {!isError ? (
              <div className="mt-6 space-y-3">
                {GRADING_STEPS.map((label, index) => {
                  const isDone = activeStep > index;
                  const isCurrent = activeStep === index;

                  return (
                    <motion.div
                      key={label}
                      initial={
                        prefersReducedMotion
                          ? { opacity: 1 }
                          : { opacity: 0.65, x: -4 }
                      }
                      animate={{
                        opacity: isDone || isCurrent ? 1 : 0.5,
                        x: 0,
                      }}
                      transition={{ duration: 0.2 }}
                      className={cn(
                        "flex items-center gap-3 rounded-xl border px-3.5 py-2.5 transition-colors",
                        isDone
                          ? "border-secondary/35 bg-secondary-container/20"
                          : isCurrent
                            ? "border-primary-container/50 bg-surface-container-low/90"
                            : "border-outline-variant/40 bg-background/60"
                      )}
                    >
                      <div
                        className={cn(
                          "flex h-6 w-6 shrink-0 items-center justify-center rounded-full text-xs font-semibold",
                          isDone
                            ? "bg-secondary text-on-secondary"
                            : isCurrent
                              ? "bg-primary-container text-on-primary"
                              : "bg-surface-container text-outline"
                        )}
                      >
                        {isDone ? (
                          <Check className="h-3.5 w-3.5" />
                        ) : isCurrent ? (
                          <Loader2 className="h-3.5 w-3.5 animate-spin" />
                        ) : (
                          <span>{index + 1}</span>
                        )}
                      </div>

                      <span
                        className={cn(
                          "text-body-sm font-medium",
                          isDone
                            ? "text-on-secondary-container"
                            : isCurrent
                              ? "text-on-surface"
                              : "text-on-surface-variant"
                        )}
                      >
                        {label}
                      </span>
                    </motion.div>
                  );
                })}

                <div className="mt-4 flex items-center gap-2 rounded-xl border border-outline-variant/45 bg-background px-3.5 py-2.5 text-label-sm text-on-surface-variant">
                  <ShieldCheck className="h-4 w-4 shrink-0 text-secondary" />
                  <span>
                    Grounded in Official Rubric &amp; Calibration Anchor Essays
                    for consistent scoring.
                  </span>
                </div>
              </div>
            ) : (
              /* Friendly Error Recovery State — Draft 100% Preserved */
              <div className="mt-5 space-y-4">
                <div className="rounded-xl border border-red-200 bg-semantic-grammar-bg p-4 text-body-sm text-red-900">
                  {errorMessage}
                </div>

                <p className="text-body-sm text-on-surface-variant">
                  Your essay draft is completely safe and preserved in the
                  editor. You can retry grading immediately or keep refining
                  your essay.
                </p>

                <div className="flex items-center justify-end gap-2.5 pt-1">
                  <button
                    type="button"
                    onClick={onClose}
                    className="rounded-lg border border-outline-variant bg-surface-container-lowest px-4 py-2 text-label-lg text-on-surface transition-colors hover:bg-surface-container-low"
                  >
                    Back to Editor
                  </button>
                  <button
                    type="button"
                    onClick={onRetry}
                    className="inline-flex items-center gap-2 rounded-lg bg-primary-container px-4 py-2 text-label-lg text-on-primary shadow-sm transition-colors hover:bg-primary"
                  >
                    <RefreshCw className="h-4 w-4" />
                    <span>Retry Grading</span>
                  </button>
                </div>
              </div>
            )}
          </motion.div>
        </div>
      )}
    </AnimatePresence>
  );
}
