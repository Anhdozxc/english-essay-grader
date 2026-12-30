"use client";

import React, {
  Suspense,
  useCallback,
  useEffect,
  useMemo,
  useRef,
  useState,
} from "react";
import Link from "next/link";
import { useRouter, useSearchParams } from "next/navigation";
import { AnimatePresence, motion, useReducedMotion } from "framer-motion";
import {
  AlertCircle,
  AlertTriangle,
  BookOpen,
  Check,
  CheckCircle2,
  Clock,
  Copy,
  FileText,
  Lightbulb,
  Loader2,
  PanelLeftClose,
  PanelLeftOpen,
  Pause,
  Play,
  RotateCcw,
  Sparkles,
  X,
} from "lucide-react";
import { AppSidebar } from "@/components/layout/AppSidebar";
import { GradingProgressOverlay } from "@/components/grading/GradingProgressOverlay";
import { useAuth } from "@/contexts/AuthContext";
import {
  ApiError,
  essayApi,
  gradingApi,
  promptApi,
  type EssayDraft,
  type ExamSystem,
  type TaskType,
  type WritingPrompt,
} from "@/lib/api";
import { cn } from "@/lib/utils";

const EXAM_DURATION_SECONDS = 40 * 60; // 40:00 IELTS Writing Task 2
const AUTOSAVE_DEBOUNCE_MS = 2000;
const MIN_GRADE_WORDS = 50;
const SOFT_MIN_WORDS = 150;
const TARGET_WORDS = 250;
const MAX_GRADE_WORDS = 1000;

type SaveState = "idle" | "unsaved" | "saving" | "saved" | "offline";

interface LocalDraftSnapshot {
  essayId: string | null;
  promptId: string | null;
  title: string;
  customPromptText: string;
  draftContent: string;
  timeSpentSeconds: number;
  updatedAtMs: number;
}

function countWords(text: string): number {
  const trimmed = text.trim();
  if (!trimmed) return 0;
  return trimmed.split(/\s+/).length;
}

function countParagraphs(text: string): number {
  const trimmed = text.trim();
  if (!trimmed) return 0;
  return trimmed
    .split(/\n\s*\n+/)
    .map((segment) => segment.trim())
    .filter(Boolean).length;
}

function formatMMSS(totalSeconds: number): string {
  const safe = Math.max(0, Math.floor(totalSeconds));
  const mins = Math.floor(safe / 60);
  const secs = safe % 60;
  return `${String(mins).padStart(2, "0")}:${String(secs).padStart(2, "0")}`;
}

function formatTimeHHmm(date: Date): string {
  return date.toLocaleTimeString([], {
    hour: "2-digit",
    minute: "2-digit",
    hour12: false,
  });
}

function buildLocalStorageKey(
  userId: string,
  promptId: string | null,
  essayId: string | null
): string {
  if (essayId) return `bandcraft_draft_${userId}_essay_${essayId}`;
  if (promptId) return `bandcraft_draft_${userId}_prompt_${promptId}`;
  return `bandcraft_draft_${userId}_freeform`;
}

function readLocalDraft(key: string): LocalDraftSnapshot | null {
  if (typeof window === "undefined") return null;
  try {
    const raw = window.localStorage.getItem(key);
    if (!raw) return null;
    return JSON.parse(raw) as LocalDraftSnapshot;
  } catch {
    return null;
  }
}

function writeLocalDraft(key: string, snapshot: LocalDraftSnapshot): void {
  if (typeof window === "undefined") return;
  try {
    window.localStorage.setItem(key, JSON.stringify(snapshot));
  } catch {
    // Ignore storage quota or private mode failures safely
  }
}

function removeLocalDraft(key: string): void {
  if (typeof window === "undefined") return;
  try {
    window.localStorage.removeItem(key);
  } catch {
    // Ignore storage errors safely
  }
}

function WritingStudioInner() {
  const router = useRouter();
  const searchParams = useSearchParams();
  const prefersReducedMotion = useReducedMotion();
  const { user, isAuthenticated, isLoading: authLoading } = useAuth();

  const promptIdParam = searchParams.get("promptId");
  const essayIdParam = searchParams.get("essayId");

  const [panelOpen, setPanelOpen] = useState<boolean>(true);
  const [hydrating, setHydrating] = useState<boolean>(true);
  const [loadError, setLoadError] = useState<string | null>(null);

  const [selectedPrompt, setSelectedPrompt] = useState<WritingPrompt | null>(
    null
  );
  const [essayId, setEssayId] = useState<string | null>(essayIdParam);
  const [title, setTitle] = useState<string>("Untitled IELTS Essay");
  const [customPromptText, setCustomPromptText] = useState<string>("");
  const [draftContent, setDraftContent] = useState<string>("");

  // 40:00 Exam Countdown Timer
  const [secondsRemaining, setSecondsRemaining] = useState<number>(
    EXAM_DURATION_SECONDS
  );
  const [timerRunning, setTimerRunning] = useState<boolean>(false);

  // Auto-save state
  const [saveState, setSaveState] = useState<SaveState>("idle");
  const [savedTimeLabel, setSavedTimeLabel] = useState<string | null>(null);

  // Copy hint feedback, exam system selector & real AI grading overlay state
  const [examSystem, setExamSystem] = useState<ExamSystem>("IELTS_TASK2");
  const [copiedPhrase, setCopiedPhrase] = useState<string | null>(null);
  const [toastText, setToastText] = useState<string | null>(null);
  const [gradeSubmitting, setGradeSubmitting] = useState<boolean>(false);
  const [gradingOverlayOpen, setGradingOverlayOpen] = useState<boolean>(false);
  const [gradingStep, setGradingStep] = useState<number>(0);
  const [gradingError, setGradingError] = useState<string | null>(null);
  const [gradeDialog, setGradeDialog] = useState<{
    mode: "warning" | "ready";
    title: string;
    message: string;
    savedEssayId?: string | null;
  } | null>(null);

  // Mutable refs for race-free debounced auto-save
  const essayIdRef = useRef<string | null>(essayIdParam);
  const promptRef = useRef<WritingPrompt | null>(null);
  const hydratedRef = useRef<boolean>(false);
  const debounceTimerRef = useRef<number | null>(null);
  const inFlightSyncRef = useRef<Promise<EssayDraft | null> | null>(null);
  const latestPayloadRef = useRef({
    title: "Untitled IELTS Essay",
    customPromptText: "",
    draftContent: "",
    timeSpentSeconds: 0,
  });

  const elapsedSeconds = Math.max(0, EXAM_DURATION_SECONDS - secondsRemaining);

  useEffect(() => {
    latestPayloadRef.current = {
      title,
      customPromptText,
      draftContent,
      timeSpentSeconds: elapsedSeconds,
    };
  }, [title, customPromptText, draftContent, elapsedSeconds]);

  useEffect(() => {
    essayIdRef.current = essayId;
  }, [essayId]);

  useEffect(() => {
    promptRef.current = selectedPrompt;
  }, [selectedPrompt]);

  // Protect route
  useEffect(() => {
    if (!authLoading && !isAuthenticated) {
      router.replace("/login");
    }
  }, [authLoading, isAuthenticated, router]);

  // Timer tick interval
  useEffect(() => {
    if (!timerRunning) return;
    const intervalId = window.setInterval(() => {
      setSecondsRemaining((prev) => {
        if (prev <= 1) {
          setTimerRunning(false);
          return 0;
        }
        return prev - 1;
      });
    }, 1000);
    return () => window.clearInterval(intervalId);
  }, [timerRunning]);

  // Close grade dialog on Escape
  useEffect(() => {
    if (!gradeDialog) return;
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key === "Escape") setGradeDialog(null);
    };
    window.addEventListener("keydown", onKeyDown);
    return () => window.removeEventListener("keydown", onKeyDown);
  }, [gradeDialog]);

  const showToast = useCallback((message: string) => {
    setToastText(message);
    window.setTimeout(() => {
      setToastText((curr) => (curr === message ? null : curr));
    }, 2400);
  }, []);

  // Hydrate initial workspace from URL params + backend + localStorage
  useEffect(() => {
    if (authLoading || !isAuthenticated || !user) return;
    // Skip redundant re-hydration when replaceState reflects the essayId just created in-session
    if (
      essayIdParam &&
      essayIdParam === essayIdRef.current &&
      hydratedRef.current
    ) {
      return;
    }
    const activeUserId = user.id;
    let cancelled = false;

    async function hydrateStudio() {
      hydratedRef.current = false;
      setHydrating(true);
      setLoadError(null);
      if (debounceTimerRef.current) {
        window.clearTimeout(debounceTimerRef.current);
      }

      try {
        let loadedPrompt: WritingPrompt | null = null;
        let loadedEssay: EssayDraft | null = null;

        if (essayIdParam) {
          loadedEssay = await essayApi.getById(essayIdParam);
          loadedPrompt = loadedEssay.prompt;
        } else if (promptIdParam) {
          loadedPrompt = await promptApi.getById(promptIdParam);
          // Check if user already has a draft for this prompt to resume smoothly
          const existingDrafts = await essayApi.list(promptIdParam);
          const latestDraft = existingDrafts.find((e) => e.status === "DRAFT");
          if (latestDraft) {
            loadedEssay = latestDraft;
          }
        }

        if (cancelled) return;

        const storageKey = buildLocalStorageKey(
          activeUserId,
          loadedPrompt?.id ?? promptIdParam,
          loadedEssay?.id ?? essayIdParam
        );
        const localSnap = readLocalDraft(storageKey);
        const serverUpdatedMs = loadedEssay
          ? Date.parse(loadedEssay.updatedAt)
          : 0;
        const preferLocal =
          localSnap !== null && localSnap.updatedAtMs > serverUpdatedMs;

        const resolvedEssayId = loadedEssay?.id ?? localSnap?.essayId ?? null;
        const resolvedTitle = preferLocal
          ? localSnap.title
          : loadedEssay?.title ??
            loadedPrompt?.title ??
            "Untitled IELTS Essay";
        const resolvedCustomPrompt = preferLocal
          ? localSnap.customPromptText
          : loadedEssay?.customPromptText ?? "";
        const resolvedContent = preferLocal
          ? localSnap.draftContent
          : loadedEssay?.draftContent ?? "";
        const resolvedElapsed = preferLocal
          ? localSnap.timeSpentSeconds
          : loadedEssay?.timeSpentSeconds ?? 0;

        setSelectedPrompt(loadedPrompt);
        promptRef.current = loadedPrompt;
        setEssayId(resolvedEssayId);
        essayIdRef.current = resolvedEssayId;
        setTitle(resolvedTitle);
        setCustomPromptText(resolvedCustomPrompt);
        setDraftContent(resolvedContent);
        setSecondsRemaining(
          Math.max(0, EXAM_DURATION_SECONDS - Math.min(resolvedElapsed, EXAM_DURATION_SECONDS))
        );
        setTimerRunning(false);

        if (loadedEssay && !preferLocal) {
          setSaveState("saved");
          setSavedTimeLabel(formatTimeHHmm(new Date(loadedEssay.updatedAt)));
        } else if (preferLocal && resolvedContent.trim().length > 0) {
          setSaveState("unsaved");
          setSavedTimeLabel(null);
        } else {
          setSaveState("idle");
          setSavedTimeLabel(null);
        }
      } catch (error) {
        if (cancelled) return;
        if (error instanceof ApiError) {
          setLoadError(error.message);
        } else {
          setLoadError(
            "Unable to load the selected prompt or draft. You can still write below."
          );
        }
      } finally {
        if (!cancelled) {
          setHydrating(false);
          hydratedRef.current = true;
        }
      }
    }

    void hydrateStudio();

    return () => {
      cancelled = true;
    };
  }, [authLoading, isAuthenticated, user, promptIdParam, essayIdParam]);

  // Core backend sync function (race-safe: chains behind any in-flight create/save)
  const syncDraftToBackend = useCallback(async (): Promise<EssayDraft | null> => {
    if (!user) return null;

    if (inFlightSyncRef.current) {
      await inFlightSyncRef.current;
    }

    const executeSync = async (): Promise<EssayDraft | null> => {
      const snapshot = latestPayloadRef.current;
      const currentPrompt = promptRef.current;
      const cleanTitle =
        snapshot.title.trim() ||
        currentPrompt?.title ||
        "Untitled IELTS Essay";

      setSaveState("saving");
      try {
        let saved: EssayDraft;
        if (!essayIdRef.current) {
          const taskType: TaskType =
            currentPrompt?.taskType ?? "IELTS_TASK_2";
          saved = await essayApi.create({
            promptId: currentPrompt?.id ?? null,
            title: cleanTitle,
            taskType,
            customPromptText: currentPrompt
              ? null
              : snapshot.customPromptText.trim() || null,
            draftContent: snapshot.draftContent,
            timeSpentSeconds: snapshot.timeSpentSeconds,
          });
          essayIdRef.current = saved.id;
          setEssayId(saved.id);

          // Update URL query cleanly without remounting editor or losing focus
          const nextUrl = new URL(window.location.href);
          nextUrl.searchParams.set("essayId", saved.id);
          if (currentPrompt?.id) {
            nextUrl.searchParams.set("promptId", currentPrompt.id);
          }
          window.history.replaceState(null, "", nextUrl.toString());
        } else {
          saved = await essayApi.saveDraft(essayIdRef.current, {
            title: cleanTitle,
            customPromptText: currentPrompt
              ? null
              : snapshot.customPromptText.trim() || null,
            draftContent: snapshot.draftContent,
            timeSpentSeconds: snapshot.timeSpentSeconds,
          });
        }

        // Persist confirmed snapshot to localStorage keys
        const nowMs = Date.parse(saved.updatedAt) || Date.now();
        const localRecord: LocalDraftSnapshot = {
          essayId: saved.id,
          promptId: currentPrompt?.id ?? null,
          title: saved.title,
          customPromptText: saved.customPromptText ?? "",
          draftContent: saved.draftContent,
          timeSpentSeconds: saved.timeSpentSeconds,
          updatedAtMs: nowMs,
        };
        writeLocalDraft(
          buildLocalStorageKey(user.id, currentPrompt?.id ?? null, saved.id),
          localRecord
        );
        if (currentPrompt?.id) {
          writeLocalDraft(
            buildLocalStorageKey(user.id, currentPrompt.id, null),
            localRecord
          );
        } else {
          // Clear temporary pre-sync freeform buffer so "+ New Essay" starts clean
          removeLocalDraft(buildLocalStorageKey(user.id, null, null));
        }

        setSaveState("saved");
        setSavedTimeLabel(formatTimeHHmm(new Date(nowMs)));
        return saved;
      } catch {
        setSaveState("offline");
        return null;
      }
    };

    const promise = executeSync();
    inFlightSyncRef.current = promise;
    try {
      return await promise;
    } finally {
      if (inFlightSyncRef.current === promise) {
        inFlightSyncRef.current = null;
      }
    }
  }, [user]);

  // Dual-layer auto-save trigger: instant localStorage + 2s debounced backend sync
  const scheduleAutoSave = useCallback(
    (nextTitle: string, nextCustomPrompt: string, nextContent: string) => {
      if (!hydratedRef.current || !user) return;

      const currentPromptId = promptRef.current?.id ?? promptIdParam ?? null;
      const currentEssayId = essayIdRef.current;
      const nowMs = Date.now();

      const localRecord: LocalDraftSnapshot = {
        essayId: currentEssayId,
        promptId: currentPromptId,
        title: nextTitle,
        customPromptText: nextCustomPrompt,
        draftContent: nextContent,
        timeSpentSeconds: latestPayloadRef.current.timeSpentSeconds,
        updatedAtMs: nowMs,
      };

      // 1. Instant local backup
      writeLocalDraft(
        buildLocalStorageKey(user.id, currentPromptId, currentEssayId),
        localRecord
      );
      if (currentPromptId && currentEssayId) {
        writeLocalDraft(
          buildLocalStorageKey(user.id, currentPromptId, null),
          localRecord
        );
      }

      setSaveState("unsaved");

      // 2. Debounced PostgreSQL backend sync after 2 seconds of pause
      if (debounceTimerRef.current) {
        window.clearTimeout(debounceTimerRef.current);
      }
      debounceTimerRef.current = window.setTimeout(() => {
        void syncDraftToBackend();
      }, AUTOSAVE_DEBOUNCE_MS);
    },
    [user, promptIdParam, syncDraftToBackend]
  );

  // Clean up debounce timer on unmount
  useEffect(() => {
    return () => {
      if (debounceTimerRef.current) {
        window.clearTimeout(debounceTimerRef.current);
      }
    };
  }, []);

  const handleTitleChange = (value: string) => {
    setTitle(value);
    latestPayloadRef.current.title = value;
    scheduleAutoSave(value, customPromptText, draftContent);
  };

  const handleCustomPromptChange = (value: string) => {
    setCustomPromptText(value);
    latestPayloadRef.current.customPromptText = value;
    scheduleAutoSave(title, value, draftContent);
  };

  const handleDraftChange = (value: string) => {
    setDraftContent(value);
    latestPayloadRef.current.draftContent = value;
    scheduleAutoSave(title, customPromptText, value);
  };

  const handleCopyHint = async (phrase: string) => {
    try {
      await navigator.clipboard.writeText(phrase);
      setCopiedPhrase(phrase);
      showToast(`Copied "${phrase}" to clipboard`);
      window.setTimeout(() => {
        setCopiedPhrase((curr) => (curr === phrase ? null : curr));
      }, 1600);
    } catch {
      showToast(`Selected phrase: "${phrase}"`);
    }
  };

  const handleResetTimer = () => {
    setTimerRunning(false);
    setSecondsRemaining(EXAM_DURATION_SECONDS);
  };

  const wordCount = useMemo(() => countWords(draftContent), [draftContent]);
  const paragraphCount = useMemo(
    () => countParagraphs(draftContent),
    [draftContent]
  );

  const handleGradeEssay = async () => {
    if (gradeSubmitting) return;
    if (debounceTimerRef.current) {
      window.clearTimeout(debounceTimerRef.current);
    }

    if (wordCount < MIN_GRADE_WORDS) {
      setGradeSubmitting(true);
      try {
        const saved = await syncDraftToBackend();
        setGradeDialog({
          mode: "warning",
          title: "Essay is too short to grade",
          message: `Your draft currently has ${wordCount} ${wordCount === 1 ? "word" : "words"}. BandCraft AI requires at least ${MIN_GRADE_WORDS} words (and recommends 250+ words for IELTS/VSTEP Task 2) to evaluate your essay reliably.`,
          savedEssayId: saved?.id ?? essayIdRef.current,
        });
      } finally {
        setGradeSubmitting(false);
      }
      return;
    }

    if (wordCount > MAX_GRADE_WORDS) {
      setGradeSubmitting(true);
      try {
        const saved = await syncDraftToBackend();
        setGradeDialog({
          mode: "warning",
          title: "Essay exceeds maximum grading length",
          message: `Your draft currently has ${wordCount} words, which exceeds the ${MAX_GRADE_WORDS}-word submission cap. Please condense your arguments before submitting for grading.`,
          savedEssayId: saved?.id ?? essayIdRef.current,
        });
      } finally {
        setGradeSubmitting(false);
      }
      return;
    }

    // Lock button, open Framer Motion progress stepper, save draft & invoke real Gemini grading
    setGradeSubmitting(true);
    setGradingError(null);
    setGradingStep(0);
    setGradingOverlayOpen(true);

    const stepTimers: number[] = [];
    try {
      const saved = await syncDraftToBackend();
      const targetEssayId = saved?.id ?? essayIdRef.current;
      if (!targetEssayId) {
        setGradingError(
          "Could not save your draft to the server before grading. Please check your connection and retry."
        );
        return;
      }

      // Step 2: Loading Official Rubric & Anchor Essays
      setGradingStep(1);
      stepTimers.push(
        window.setTimeout(() => {
          setGradingStep((prev) => (prev < 2 ? 2 : prev));
        }, 700)
      );
      stepTimers.push(
        window.setTimeout(() => {
          setGradingStep((prev) => (prev < 3 ? 3 : prev));
        }, 3200)
      );

      await gradingApi.gradeEssay(targetEssayId, {
        examSystem,
        content: latestPayloadRef.current.draftContent,
        timeSpentSeconds: latestPayloadRef.current.timeSpentSeconds,
      });

      stepTimers.forEach((id) => window.clearTimeout(id));
      setGradingStep(4);

      window.setTimeout(() => {
        router.push(`/essays/${targetEssayId}`);
      }, 320);
    } catch (error) {
      stepTimers.forEach((id) => window.clearTimeout(id));
      if (error instanceof ApiError) {
        setGradingError(error.message);
      } else {
        setGradingError(
          "Our AI examiner encountered an unexpected error. Your draft is safely preserved—please try again."
        );
      }
    } finally {
      setGradeSubmitting(false);
    }
  };

  if (authLoading || !isAuthenticated || !user) {
    return (
      <div className="flex min-h-screen items-center justify-center bg-background">
        <div className="flex items-center gap-3 rounded-xl border border-hairline bg-surface-container-lowest px-5 py-3.5 shadow-card-resting">
          <Loader2 className="h-4 w-4 animate-spin text-primary-container" />
          <span className="text-body-md text-on-surface-variant">
            Opening Writing Studio...
          </span>
        </div>
      </div>
    );
  }

  const wordStatusBadge = (() => {
    if (wordCount > MAX_GRADE_WORDS) {
      return {
        wrapper: "bg-semantic-grammar-bg text-red-700 border border-red-200",
        dot: "bg-semantic-grammar",
        label: `Over ${MAX_GRADE_WORDS}-word limit`,
      };
    }
    if (wordCount >= TARGET_WORDS) {
      return {
        wrapper: "bg-secondary-container/45 text-on-secondary-container",
        dot: "bg-secondary",
        label: "Target met",
      };
    }
    if (wordCount >= SOFT_MIN_WORDS) {
      return {
        wrapper: "bg-primary-fixed/60 text-on-primary-fixed-variant",
        dot: "bg-primary-container",
        label: `${TARGET_WORDS - wordCount} words to 250 target`,
      };
    }
    if (wordCount > 0) {
      return {
        wrapper: "bg-semantic-vocab-bg text-amber-800 border border-amber-200",
        dot: "bg-semantic-vocab",
        label: "Under 150 words",
      };
    }
    return {
      wrapper:
        "bg-surface-container-low text-on-surface-variant border border-outline-variant/40",
      dot: "bg-outline",
      label: "250 words recommended",
    };
  })();

  const isLowTime = secondsRemaining > 0 && secondsRemaining <= 300;
  const isTimeUp = secondsRemaining === 0;

  return (
    <div className="flex min-h-screen flex-col bg-background text-on-surface md:h-screen md:max-h-screen md:flex-row md:overflow-hidden">
      <AppSidebar />

      {/* Calm Focus Split-Screen Writing Studio */}
      <div className="flex min-h-0 min-w-0 flex-1 flex-col md:h-screen md:overflow-hidden">
        {/* Top Studio Toolbar — Single-Row Desktop Ergonomics at 1280px+ */}
        <header className="z-20 flex shrink-0 flex-wrap items-center justify-between gap-2 border-b border-hairline bg-surface-container-lowest px-4 py-2.5 lg:flex-nowrap lg:px-5">
          {/* Left: Collapse Panel Toggle + Editable Essay Title */}
          <div className="flex min-w-0 flex-1 items-center gap-2">
            <button
              type="button"
              onClick={() => setPanelOpen((prev) => !prev)}
              aria-label={
                panelOpen
                  ? "Collapse prompt and hints panel"
                  : "Expand prompt and hints panel"
              }
              title={
                panelOpen
                  ? "Collapse Prompt & Hints Panel"
                  : "Expand Prompt & Hints Panel"
              }
              className="inline-flex h-8 w-8 shrink-0 items-center justify-center rounded-lg border border-hairline bg-surface-container-lowest text-on-surface-variant transition-colors hover:bg-surface-container-low hover:text-on-surface"
            >
              {panelOpen ? (
                <PanelLeftClose className="h-4 w-4" />
              ) : (
                <PanelLeftOpen className="h-4 w-4" />
              )}
            </button>

            <input
              type="text"
              aria-label="Essay title"
              value={title}
              onChange={(e) => handleTitleChange(e.target.value)}
              placeholder="Enter essay title..."
              className="min-w-0 flex-1 truncate rounded-lg border border-transparent bg-transparent px-2 py-1 font-display text-label-lg font-semibold text-on-surface transition-colors hover:border-outline-variant/60 focus:border-primary-container focus:bg-surface-container-lowest focus:outline-none focus:ring-2 focus:ring-primary-container/15"
            />
          </div>

          {/* Right: Exam System Selector, Auto-save Status, 40:00 Countdown Timer, Grade CTA */}
          <div className="flex shrink-0 flex-wrap items-center gap-2 lg:flex-nowrap">
            {/* Compact Exam System Selector (IELTS Task 2 vs VSTEP MOET) */}
            <div
              role="radiogroup"
              aria-label="Grading exam system"
              className="inline-flex shrink-0 items-center rounded-lg border border-outline-variant/80 bg-surface-container-low/80 p-0.5"
            >
              <button
                type="button"
                role="radio"
                aria-checked={examSystem === "IELTS_TASK2"}
                disabled={gradeSubmitting}
                onClick={() => setExamSystem("IELTS_TASK2")}
                className={cn(
                  "whitespace-nowrap rounded-md px-2 py-1 text-[11px] font-semibold transition-all duration-150",
                  examSystem === "IELTS_TASK2"
                    ? "bg-surface-container-lowest text-primary shadow-sm"
                    : "text-on-surface-variant hover:text-on-surface"
                )}
              >
                IELTS Task 2 (0–9.0)
              </button>
              <button
                type="button"
                role="radio"
                aria-checked={examSystem === "VSTEP_MOET"}
                disabled={gradeSubmitting}
                onClick={() => setExamSystem("VSTEP_MOET")}
                className={cn(
                  "whitespace-nowrap rounded-md px-2 py-1 text-[11px] font-semibold transition-all duration-150",
                  examSystem === "VSTEP_MOET"
                    ? "bg-surface-container-lowest text-secondary shadow-sm"
                    : "text-on-surface-variant hover:text-on-surface"
                )}
              >
                VSTEP - Bộ GD&amp;ĐT (0–10.0)
              </button>
            </div>

            {/* Auto-save indicator */}
            <div
              role="status"
              aria-live="polite"
              className="flex shrink-0 items-center gap-1.5 whitespace-nowrap rounded-full border border-outline-variant/50 bg-surface-container-low/80 px-2.5 py-1 text-[11px] font-medium text-on-surface-variant"
            >
              {saveState === "saving" ? (
                <>
                  <Loader2 className="h-3 w-3 animate-spin text-primary-container" />
                  <span>Saving...</span>
                </>
              ) : saveState === "saved" ? (
                <>
                  <span className="h-1.5 w-1.5 rounded-full bg-secondary" />
                  <span className="tabular-nums">
                    {savedTimeLabel ? `Saved ${savedTimeLabel}` : "Saved"}
                  </span>
                </>
              ) : saveState === "unsaved" ? (
                <>
                  <span className="h-1.5 w-1.5 rounded-full bg-semantic-vocab" />
                  <span>Unsaved</span>
                </>
              ) : saveState === "offline" ? (
                <>
                  <span className="h-1.5 w-1.5 rounded-full bg-semantic-grammar" />
                  <span>Local</span>
                </>
              ) : (
                <>
                  <span className="h-1.5 w-1.5 rounded-full bg-outline/60" />
                  <span>Ready</span>
                </>
              )}
            </div>

            {/* 40:00 Exam Countdown Timer with Start / Pause / Reset */}
            <div
              className={cn(
                "flex shrink-0 items-center gap-1 rounded-lg border bg-surface-container-lowest px-1.5 py-1 transition-colors",
                isTimeUp
                  ? "border-semantic-grammar/60 bg-semantic-grammar-bg/50"
                  : isLowTime
                    ? "border-semantic-vocab/60 bg-semantic-vocab-bg/50"
                    : "border-outline-variant/80"
              )}
            >
              <Clock
                className={cn(
                  "ml-0.5 h-3.5 w-3.5",
                  isTimeUp
                    ? "text-semantic-grammar"
                    : isLowTime
                      ? "text-semantic-vocab"
                      : "text-primary-container"
                )}
              />
              <span
                aria-label="Exam countdown timer"
                className={cn(
                  "px-1 text-label-md font-semibold tabular-nums",
                  isTimeUp
                    ? "text-red-700"
                    : isLowTime
                      ? "text-amber-800"
                      : "text-on-surface"
                )}
              >
                {formatMMSS(secondsRemaining)}
              </span>

              <button
                type="button"
                onClick={() => setTimerRunning((prev) => !prev)}
                disabled={isTimeUp}
                aria-label={timerRunning ? "Pause timer" : "Start timer"}
                title={timerRunning ? "Pause timer" : "Start 40-minute timer"}
                className="inline-flex h-6 items-center gap-1 rounded-md bg-surface-container-low px-1.5 text-label-sm font-semibold text-on-surface transition-colors hover:bg-surface-container disabled:opacity-50"
              >
                {timerRunning ? (
                  <>
                    <Pause className="h-3 w-3" />
                    <span className="hidden 2xl:inline">Pause</span>
                  </>
                ) : (
                  <>
                    <Play className="h-3 w-3" />
                    <span className="hidden 2xl:inline">Start</span>
                  </>
                )}
              </button>

              <button
                type="button"
                onClick={handleResetTimer}
                aria-label="Reset timer to 40:00"
                title="Reset timer to 40:00"
                className="inline-flex h-6 w-6 items-center justify-center rounded-md text-on-surface-variant transition-colors hover:bg-surface-container-low hover:text-on-surface"
              >
                <RotateCcw className="h-3 w-3" />
              </button>
            </div>

            {/* Primary CTA: Grade My Essay */}
            <button
              type="button"
              onClick={() => void handleGradeEssay()}
              disabled={gradeSubmitting}
              className="inline-flex shrink-0 items-center gap-1.5 whitespace-nowrap rounded-lg bg-primary-container px-3.5 py-1.5 text-label-md font-semibold text-on-primary shadow-sm transition-all duration-150 hover:bg-primary active:scale-[0.98] disabled:cursor-not-allowed disabled:opacity-70"
            >
              {gradeSubmitting ? (
                <Loader2 className="h-4 w-4 animate-spin" />
              ) : (
                <Sparkles className="h-4 w-4" />
              )}
              <span>Grade My Essay</span>
            </button>
          </div>
        </header>

        {/* Main Split-Pane Workspace */}
        <div className="flex min-h-0 flex-1 flex-col lg:flex-row lg:overflow-hidden">
          {/* Collapsible Left Prompt & Vocabulary Hints Panel */}
          <AnimatePresence initial={false}>
            {panelOpen && (
              <motion.aside
                key="studio-left-panel"
                initial={
                  prefersReducedMotion
                    ? { opacity: 1 }
                    : { opacity: 0, x: -12 }
                }
                animate={{ opacity: 1, x: 0 }}
                exit={
                  prefersReducedMotion
                    ? { opacity: 0 }
                    : { opacity: 0, x: -12 }
                }
                transition={{
                  type: "spring",
                  stiffness: 380,
                  damping: 32,
                  mass: 0.8,
                }}
                className="w-full shrink-0 border-b border-hairline bg-surface-container-lowest lg:w-[300px] lg:overflow-y-auto lg:border-b-0 lg:border-r xl:w-[340px]"
              >
                <div className="flex flex-col gap-6 p-5 sm:p-6">
                  {hydrating ? (
                    <div className="space-y-4 animate-pulse">
                      <div className="h-6 w-36 rounded-full bg-surface-container-low" />
                      <div className="h-32 w-full rounded-xl bg-surface-container-low" />
                      <div className="h-5 w-44 rounded bg-surface-container-low" />
                      <div className="h-16 w-full rounded-xl bg-surface-container-low" />
                      <div className="h-16 w-full rounded-xl bg-surface-container-low" />
                    </div>
                  ) : selectedPrompt ? (
                    <>
                      {/* Selected Prompt Topic & Difficulty Tags */}
                      <div className="flex flex-wrap items-center gap-2">
                        <span className="inline-flex items-center rounded-full bg-primary-fixed px-2.5 py-1 text-label-sm text-on-primary-fixed-variant">
                          Task 2 &middot; {selectedPrompt.topicCategory}
                        </span>
                        <span className="inline-flex items-center rounded-full border border-outline-variant/50 bg-surface-container-low px-2.5 py-1 text-label-sm text-on-surface-variant">
                          {selectedPrompt.questionType}
                        </span>
                        <span className="inline-flex items-center rounded-full bg-secondary-fixed/70 px-2.5 py-1 text-label-sm tabular-nums text-on-secondary-fixed-variant">
                          {selectedPrompt.isCustom
                            ? "Custom"
                            : `Band ${selectedPrompt.difficultyBand.toFixed(1)}+`}
                        </span>
                      </div>

                      {/* Prompt Statement Box */}
                      <section className="space-y-2.5">
                        <div className="flex items-center justify-between gap-2">
                          <h2 className="font-display text-headline-sm text-on-surface">
                            Essay Prompt
                          </h2>
                          <Link
                            href="/prompts"
                            className="text-label-md font-medium text-primary hover:underline"
                          >
                            Change
                          </Link>
                        </div>

                        <div className="rounded-xl border border-outline-variant/60 bg-background p-4">
                          <p className="font-essay text-[16px] leading-[1.65] text-on-surface">
                            {selectedPrompt.promptText}
                          </p>
                        </div>
                      </section>

                      <div className="h-px bg-outline-variant/50" />

                      {/* Band 8 Vocabulary Hints */}
                      <section className="space-y-3">
                        <div className="flex items-center gap-2">
                          <Lightbulb className="h-[18px] w-[18px] text-primary-container" />
                          <h3 className="font-display text-headline-sm text-on-surface">
                            Band 8 Vocabulary Hints
                          </h3>
                        </div>

                        {selectedPrompt.vocabHints.length > 0 ? (
                          <>
                            <p className="text-body-sm text-on-surface-variant">
                              Click any collocation to copy it to your
                              clipboard.
                            </p>
                            <div className="space-y-2.5">
                              {selectedPrompt.vocabHints.map((hint) => {
                                const isCopied = copiedPhrase === hint.phrase;
                                return (
                                  <button
                                    key={hint.phrase}
                                    type="button"
                                    onClick={() =>
                                      void handleCopyHint(hint.phrase)
                                    }
                                    className={cn(
                                      "group w-full rounded-xl border p-3 text-left transition-all duration-150",
                                      isCopied
                                        ? "border-secondary bg-secondary-container/25"
                                        : "border-outline-variant/60 bg-surface-container-lowest hover:border-primary-container/60 hover:bg-surface-container-low/60"
                                    )}
                                  >
                                    <div className="flex items-center justify-between gap-2">
                                      <span
                                        className={cn(
                                          "text-label-lg font-medium transition-colors",
                                          isCopied
                                            ? "text-on-secondary-container"
                                            : "text-on-surface group-hover:text-primary-container"
                                        )}
                                      >
                                        {hint.phrase}
                                      </span>
                                      {isCopied ? (
                                        <span className="inline-flex items-center gap-1 text-label-sm text-secondary">
                                          <Check className="h-3.5 w-3.5" />
                                          <span>Copied</span>
                                        </span>
                                      ) : (
                                        <Copy className="h-3.5 w-3.5 shrink-0 text-on-surface-variant opacity-50 transition-opacity group-hover:opacity-100" />
                                      )}
                                    </div>
                                    <p className="mt-0.5 text-body-sm text-on-surface-variant">
                                      {hint.meaning}
                                    </p>
                                  </button>
                                );
                              })}
                            </div>
                          </>
                        ) : (
                          <p className="rounded-xl border border-outline-variant/50 bg-background p-3.5 text-body-sm text-on-surface-variant">
                            This custom prompt has no pre-defined vocabulary
                            hints. Write naturally and submit in Stage 3B for
                            AI-generated Band 8.0+ lexical upgrades.
                          </p>
                        )}
                      </section>
                    </>
                  ) : (
                    /* No prompt selected yet: browse library OR enter quick custom prompt */
                    <div className="flex flex-col gap-5">
                      <div className="space-y-1.5">
                        <span className="inline-flex items-center rounded-full bg-surface-container-low px-2.5 py-1 text-label-sm text-primary">
                          Freeform Writing Mode
                        </span>
                        <h2 className="font-display text-headline-sm text-on-surface">
                          Choose or Enter a Prompt
                        </h2>
                        <p className="text-body-sm text-on-surface-variant">
                          Select a curated IELTS Task 2 prompt with Band 8
                          vocabulary hints, or type your own prompt directly
                          below.
                        </p>
                      </div>

                      <Link
                        href="/prompts"
                        className="inline-flex w-full items-center justify-center gap-2 rounded-lg border border-primary-container/30 bg-primary-fixed/40 px-4 py-2.5 text-label-lg font-medium text-primary transition-colors hover:bg-primary-fixed"
                      >
                        <BookOpen className="h-4 w-4" />
                        <span>Browse 20+ IELTS Prompts</span>
                      </Link>

                      <div className="h-px bg-outline-variant/50" />

                      <div className="space-y-2">
                        <label
                          htmlFor="quick-custom-prompt"
                          className="block text-label-md font-semibold text-on-surface"
                        >
                          Quick Custom Prompt
                        </label>
                        <textarea
                          id="quick-custom-prompt"
                          rows={5}
                          value={customPromptText}
                          onChange={(e) =>
                            handleCustomPromptChange(e.target.value)
                          }
                          placeholder="Paste or type your essay prompt here... It auto-saves with your draft."
                          className="w-full resize-none rounded-xl border border-outline-variant bg-background p-3.5 text-body-md text-on-surface placeholder:text-outline focus:border-primary-container focus:outline-none focus:ring-2 focus:ring-primary-container/20"
                        />
                      </div>
                    </div>
                  )}
                </div>
              </motion.aside>
            )}
          </AnimatePresence>

          {/* Center Distraction-Free Essay Canvas */}
          <main className="relative flex min-w-0 flex-1 flex-col bg-background">
            {loadError && (
              <div
                role="alert"
                className="mx-4 mt-4 flex items-center gap-2.5 rounded-xl border border-semantic-grammar/30 bg-semantic-grammar-bg px-4 py-2.5 text-body-sm text-red-800 sm:mx-8"
              >
                <AlertCircle className="h-4 w-4 shrink-0 text-semantic-grammar" />
                <span>{loadError}</span>
              </div>
            )}

            {/* Soft Length Advisory Banners (< 150 words or > 1000 words) */}
            {wordCount > 0 && wordCount < SOFT_MIN_WORDS && (
              <div
                role="status"
                className="mx-4 mt-4 flex items-center gap-2.5 rounded-xl border border-amber-200 bg-semantic-vocab-bg px-4 py-2.5 text-body-sm text-amber-900 sm:mx-8"
              >
                <AlertTriangle className="h-4 w-4 shrink-0 text-semantic-vocab" />
                <span>
                  Your essay currently has{" "}
                  <strong className="tabular-nums">{wordCount}</strong> words.
                  Aim for at least{" "}
                  <strong className="tabular-nums">250</strong> words for IELTS
                  Task 2 (minimum 50 words required for AI grading).
                </span>
              </div>
            )}

            {wordCount > MAX_GRADE_WORDS && (
              <div
                role="alert"
                className="mx-4 mt-4 flex items-center gap-2.5 rounded-xl border border-red-200 bg-semantic-grammar-bg px-4 py-2.5 text-body-sm text-red-800 sm:mx-8"
              >
                <AlertCircle className="h-4 w-4 shrink-0 text-semantic-grammar" />
                <span>
                  Word count limit exceeded (
                  <strong className="tabular-nums">{wordCount}</strong> /{" "}
                  {MAX_GRADE_WORDS} words). AI grading supports essays between
                  50 and {MAX_GRADE_WORDS} words.
                </span>
              </div>
            )}

            {/* Scrollable Paper Sheet */}
            <div className="min-h-0 flex-1 overflow-y-auto px-4 py-5 sm:px-8 lg:px-10 lg:py-6">
              <div className="mx-auto flex h-full min-h-[420px] max-w-3xl flex-col rounded-2xl border border-hairline bg-surface-container-lowest px-6 py-6 shadow-card-resting sm:px-9 sm:py-8">
                <div className="mb-5 flex items-center justify-between border-b border-outline-variant/40 pb-3.5">
                  <span className="text-label-md text-on-surface-variant">
                    {examSystem === "VSTEP_MOET"
                      ? "VSTEP - Bộ GD&ĐT · Writing Task 2 (0–10.0)"
                      : "IELTS Academic · Writing Task 2 (0–9.0)"}
                  </span>
                  <span className="text-label-md tabular-nums text-on-surface-variant">
                    Target: Band {user.targetBand.toFixed(1)}
                  </span>
                </div>

                {/* Newsreader Serif Writing Textarea */}
                <textarea
                  id="essay-editor"
                  aria-label="Essay writing editor"
                  value={draftContent}
                  onChange={(e) => handleDraftChange(e.target.value)}
                  placeholder="Begin writing your IELTS essay here. Focus on a clear thesis statement, cohesive topic sentences, and precise academic collocations..."
                  spellCheck
                  className="min-h-[320px] w-full flex-1 resize-none border-0 bg-transparent p-0 font-essay text-essay-reading leading-[1.8] text-on-surface placeholder:text-outline/60 focus:outline-none focus:ring-0"
                />
              </div>
            </div>

            {/* Bottom Real-Time Metrics Status Bar */}
            <footer className="flex shrink-0 flex-wrap items-center justify-between gap-2 border-t border-hairline bg-surface-container-lowest px-4 py-2.5 sm:px-5">
              <div className="flex items-center gap-3 whitespace-nowrap text-body-sm text-on-surface-variant">
                <span className="hidden xl:inline">Calm Focus Mode</span>
                <span className="hidden h-3.5 w-px bg-outline-variant/60 xl:inline" />
                <span className="inline-flex items-center gap-1.5 tabular-nums">
                  <FileText className="h-3.5 w-3.5 text-outline" />
                  <span>
                    {paragraphCount}{" "}
                    {paragraphCount === 1 ? "paragraph" : "paragraphs"}
                  </span>
                </span>
              </div>

              <div className="flex items-center gap-2.5 whitespace-nowrap">
                <div
                  className={cn(
                    "inline-flex items-center gap-1.5 rounded-full px-2.5 py-1 text-label-md",
                    wordStatusBadge.wrapper
                  )}
                >
                  <span
                    className={cn("h-2 w-2 rounded-full", wordStatusBadge.dot)}
                  />
                  <span>{wordStatusBadge.label}</span>
                </div>

                <div className="text-label-md tabular-nums text-on-surface sm:text-label-lg">
                  <span className="font-semibold">{wordCount}</span>
                  <span className="font-normal text-on-surface-variant">
                    {" "}
                    / {TARGET_WORDS} words
                  </span>
                </div>
              </div>
            </footer>
          </main>
        </div>
      </div>

      {/* AI Grading Framer Motion Progress Stepper Overlay */}
      <GradingProgressOverlay
        open={gradingOverlayOpen}
        activeStep={gradingStep}
        examSystem={examSystem}
        errorMessage={gradingError}
        onRetry={() => void handleGradeEssay()}
        onClose={() => {
          setGradingOverlayOpen(false);
          setGradingError(null);
        }}
      />

      {/* Grade My Essay Word-Count Advisory Dialog */}
      <AnimatePresence>
        {gradeDialog && (
          <div
            role="dialog"
            aria-modal="true"
            aria-labelledby="grade-dialog-title"
            className="fixed inset-0 z-50 flex items-center justify-center p-4"
          >
            <motion.div
              initial={{ opacity: 0 }}
              animate={{ opacity: 1 }}
              exit={{ opacity: 0 }}
              transition={{ duration: prefersReducedMotion ? 0.05 : 0.15 }}
              onClick={() => setGradeDialog(null)}
              className="fixed inset-0 bg-on-surface/40 backdrop-blur-[2px]"
            />

            <motion.div
              initial={
                prefersReducedMotion
                  ? { opacity: 0 }
                  : { opacity: 0, scale: 0.97, y: 8 }
              }
              animate={{ opacity: 1, scale: 1, y: 0 }}
              exit={
                prefersReducedMotion
                  ? { opacity: 0 }
                  : { opacity: 0, scale: 0.98, y: 6 }
              }
              transition={{ duration: prefersReducedMotion ? 0.05 : 0.18 }}
              className="relative z-10 w-full max-w-md rounded-2xl border border-hairline bg-surface-container-lowest p-space-lg shadow-card-elevated"
            >
              <div className="flex items-start justify-between gap-3">
                <div className="flex items-center gap-2.5">
                  {gradeDialog.mode === "ready" ? (
                    <div className="flex h-9 w-9 shrink-0 items-center justify-center rounded-full bg-secondary-container/50 text-secondary">
                      <CheckCircle2 className="h-5 w-5" />
                    </div>
                  ) : (
                    <div className="flex h-9 w-9 shrink-0 items-center justify-center rounded-full bg-semantic-vocab-bg text-semantic-vocab">
                      <AlertTriangle className="h-5 w-5" />
                    </div>
                  )}
                  <h2
                    id="grade-dialog-title"
                    className="font-display text-headline-sm text-on-surface"
                  >
                    {gradeDialog.title}
                  </h2>
                </div>
                <button
                  type="button"
                  onClick={() => setGradeDialog(null)}
                  aria-label="Close dialog"
                  className="rounded-lg p-1 text-on-surface-variant hover:bg-surface-container-low hover:text-on-surface"
                >
                  <X className="h-4 w-4" />
                </button>
              </div>

              <p className="mt-3 text-body-md text-on-surface-variant">
                {gradeDialog.message}
              </p>

              <div className="mt-4 grid grid-cols-3 gap-2 rounded-xl border border-outline-variant/50 bg-surface-container-low/60 p-3 text-center">
                <div>
                  <div className="text-label-sm text-on-surface-variant">
                    Words
                  </div>
                  <div className="mt-0.5 font-display text-label-lg font-bold tabular-nums text-on-surface">
                    {wordCount}
                  </div>
                </div>
                <div>
                  <div className="text-label-sm text-on-surface-variant">
                    Paragraphs
                  </div>
                  <div className="mt-0.5 font-display text-label-lg font-bold tabular-nums text-on-surface">
                    {paragraphCount}
                  </div>
                </div>
                <div>
                  <div className="text-label-sm text-on-surface-variant">
                    Time Spent
                  </div>
                  <div className="mt-0.5 font-display text-label-lg font-bold tabular-nums text-on-surface">
                    {formatMMSS(elapsedSeconds)}
                  </div>
                </div>
              </div>

              <div className="mt-5 flex items-center justify-end gap-2.5">
                <button
                  type="button"
                  onClick={() => setGradeDialog(null)}
                  className="rounded-lg bg-primary-container px-4 py-2 text-label-lg text-on-primary transition-colors hover:bg-primary"
                >
                  Continue Editing
                </button>
              </div>
            </motion.div>
          </div>
        )}
      </AnimatePresence>

      {/* Subtle Copy Feedback Toast */}
      <AnimatePresence>
        {toastText && (
          <motion.div
            key={toastText}
            role="status"
            aria-live="polite"
            initial={
              prefersReducedMotion ? { opacity: 1 } : { opacity: 0, y: 10 }
            }
            animate={{ opacity: 1, y: 0 }}
            exit={prefersReducedMotion ? { opacity: 0 } : { opacity: 0, y: 8 }}
            transition={{ duration: 0.16 }}
            className="fixed bottom-14 left-6 z-50 flex items-center gap-2 rounded-lg bg-inverse-surface px-3.5 py-2 text-label-md text-inverse-on-surface shadow-card-elevated"
          >
            <Check className="h-3.5 w-3.5 text-secondary-fixed-dim" />
            <span>{toastText}</span>
          </motion.div>
        )}
      </AnimatePresence>
    </div>
  );
}

export default function WritingStudioPage() {
  return (
    <Suspense
      fallback={
        <div className="flex min-h-screen items-center justify-center bg-background">
          <div className="flex items-center gap-3 rounded-xl border border-hairline bg-surface-container-lowest px-5 py-3.5 shadow-card-resting">
            <Loader2 className="h-4 w-4 animate-spin text-primary-container" />
            <span className="text-body-md text-on-surface-variant">
              Preparing Writing Studio...
            </span>
          </div>
        </div>
      }
    >
      <WritingStudioInner />
    </Suspense>
  );
}
