"use client";

import React, { useCallback, useEffect, useState } from "react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { AnimatePresence, motion, useReducedMotion } from "framer-motion";
import {
  AlertCircle,
  ArrowRight,
  BookOpen,
  CheckCircle2,
  ChevronRight,
  Lightbulb,
  Loader2,
  Plus,
  Search,
  SearchX,
  X,
} from "lucide-react";
import { AppSidebar } from "@/components/layout/AppSidebar";
import { useAuth } from "@/contexts/AuthContext";
import {
  ApiError,
  promptApi,
  type TaskType,
  type WritingPrompt,
} from "@/lib/api";
import { cn } from "@/lib/utils";

const TOPIC_FILTERS = [
  "All",
  "Education",
  "Technology",
  "Environment",
  "Society",
  "Work & Health",
] as const;

const QUESTION_TYPE_OPTIONS = [
  { value: "All", label: "All Task 2 Types" },
  { value: "Opinion", label: "Opinion (Agree/Disagree)" },
  { value: "Discussion", label: "Discussion (Both Views)" },
  { value: "Problem/Solution", label: "Problem / Solution" },
  { value: "Two-Part", label: "Two-Part Question" },
] as const;

const CUSTOM_TOPICS = [
  "Education",
  "Technology",
  "Environment",
  "Society",
  "Work & Health",
] as const;

const CUSTOM_TASK_TYPES: { value: TaskType; label: string }[] = [
  { value: "IELTS_TASK_2", label: "IELTS Task 2" },
  { value: "IELTS_TASK_1", label: "IELTS Task 1" },
  { value: "GENERAL_ESSAY", label: "General Essay" },
];

function topicBadgeStyle(topic: string): string {
  switch (topic.toLowerCase()) {
    case "environment":
      return "bg-secondary-fixed/70 text-on-secondary-fixed-variant";
    case "society":
      return "bg-tertiary-fixed text-on-tertiary-fixed-variant";
    case "work & health":
      return "bg-surface-container-high text-primary";
    default:
      return "bg-primary-fixed text-on-primary-fixed-variant";
  }
}

function difficultyBadgeStyle(prompt: WritingPrompt): string {
  if (prompt.isCustom) {
    return "bg-secondary-container/60 text-on-secondary-container";
  }
  if (prompt.difficultyBand >= 8.0) {
    return "bg-secondary-fixed text-on-secondary-fixed-variant";
  }
  return "bg-tertiary-fixed text-on-tertiary-fixed-variant";
}

interface ToastMessage {
  id: number;
  text: string;
}

export default function PromptsPage() {
  const router = useRouter();
  const prefersReducedMotion = useReducedMotion();
  const { isAuthenticated, isLoading: authLoading } = useAuth();

  const [prompts, setPrompts] = useState<WritingPrompt[]>([]);
  const [loading, setLoading] = useState<boolean>(true);
  const [fetchError, setFetchError] = useState<string | null>(null);

  const [searchInput, setSearchInput] = useState<string>("");
  const [debouncedQuery, setDebouncedQuery] = useState<string>("");
  const [selectedTopic, setSelectedTopic] = useState<string>("All");
  const [selectedQuestionType, setSelectedQuestionType] =
    useState<string>("All");

  // Custom Prompt Modal state
  const [modalOpen, setModalOpen] = useState<boolean>(false);
  const [customTitle, setCustomTitle] = useState<string>("");
  const [customTopic, setCustomTopic] = useState<string>("Education");
  const [customTaskType, setCustomTaskType] =
    useState<TaskType>("IELTS_TASK_2");
  const [customQuestionType, setCustomQuestionType] =
    useState<string>("Opinion");
  const [customPromptText, setCustomPromptText] = useState<string>("");
  const [submittingCustom, setSubmittingCustom] = useState<boolean>(false);
  const [customFormError, setCustomFormError] = useState<string | null>(null);
  const [customFieldErrors, setCustomFieldErrors] = useState<
    Record<string, string>
  >({});

  const [toast, setToast] = useState<ToastMessage | null>(null);

  // Protect route
  useEffect(() => {
    if (!authLoading && !isAuthenticated) {
      router.replace("/login");
    }
  }, [authLoading, isAuthenticated, router]);

  // Debounce search query for smooth real-time filtering against backend API
  useEffect(() => {
    const timer = window.setTimeout(() => {
      setDebouncedQuery(searchInput.trim());
    }, 220);
    return () => window.clearTimeout(timer);
  }, [searchInput]);

  // Close modal on Escape key
  useEffect(() => {
    if (!modalOpen) return;
    const onKeyDown = (event: KeyboardEvent) => {
      if (event.key === "Escape") {
        setModalOpen(false);
      }
    };
    window.addEventListener("keydown", onKeyDown);
    return () => window.removeEventListener("keydown", onKeyDown);
  }, [modalOpen]);

  const showToast = useCallback((text: string) => {
    const id = Date.now();
    setToast({ id, text });
    window.setTimeout(() => {
      setToast((curr) => (curr?.id === id ? null : curr));
    }, 3200);
  }, []);

  const loadPrompts = useCallback(async () => {
    if (!isAuthenticated) return;
    setLoading(true);
    setFetchError(null);
    try {
      const data = await promptApi.list({
        topic: selectedTopic,
        questionType: selectedQuestionType,
        q: debouncedQuery,
      });
      setPrompts(data);
    } catch (error) {
      if (error instanceof ApiError) {
        setFetchError(error.message);
      } else {
        setFetchError("Unable to load writing prompts. Please try again.");
      }
    } finally {
      setLoading(false);
    }
  }, [isAuthenticated, selectedTopic, selectedQuestionType, debouncedQuery]);

  useEffect(() => {
    if (!authLoading && isAuthenticated) {
      void loadPrompts();
    }
  }, [authLoading, isAuthenticated, loadPrompts]);

  const resetCustomForm = () => {
    setCustomTitle("");
    setCustomTopic("Education");
    setCustomTaskType("IELTS_TASK_2");
    setCustomQuestionType("Opinion");
    setCustomPromptText("");
    setCustomFormError(null);
    setCustomFieldErrors({});
  };

  const handleOpenModal = () => {
    resetCustomForm();
    setModalOpen(true);
  };

  const handleCreateCustomPrompt = async (
    event: React.FormEvent<HTMLFormElement>
  ) => {
    event.preventDefault();
    setCustomFormError(null);
    setCustomFieldErrors({});

    const nextErrors: Record<string, string> = {};
    if (customTitle.trim().length < 3) {
      nextErrors.title = "Title must be at least 3 characters.";
    }
    if (customPromptText.trim().length < 10) {
      nextErrors.promptText = "Prompt question must be at least 10 characters.";
    }
    if (Object.keys(nextErrors).length > 0) {
      setCustomFieldErrors(nextErrors);
      return;
    }

    setSubmittingCustom(true);
    try {
      const created = await promptApi.createCustom({
        title: customTitle.trim(),
        taskType: customTaskType,
        topicCategory: customTopic,
        questionType: customQuestionType,
        promptText: customPromptText.trim(),
      });

      setModalOpen(false);
      resetCustomForm();

      // Ensure user immediately sees their new custom prompt
      const matchesCurrentFilters =
        (selectedTopic === "All" ||
          selectedTopic.toLowerCase() ===
            created.topicCategory.toLowerCase()) &&
        (selectedQuestionType === "All" ||
          selectedQuestionType.toLowerCase() ===
            created.questionType.toLowerCase()) &&
        (!debouncedQuery ||
          created.title.toLowerCase().includes(debouncedQuery.toLowerCase()) ||
          created.promptText
            .toLowerCase()
            .includes(debouncedQuery.toLowerCase()));

      if (matchesCurrentFilters) {
        setPrompts((prev) => [created, ...prev]);
      } else {
        setSelectedTopic("All");
        setSelectedQuestionType("All");
        setSearchInput("");
      }

      showToast(`Custom prompt "${created.title}" added to your library.`);
    } catch (error) {
      if (error instanceof ApiError) {
        if (error.fieldErrors) {
          setCustomFieldErrors(error.fieldErrors);
        }
        setCustomFormError(error.message);
      } else {
        setCustomFormError("Unable to create custom prompt right now.");
      }
    } finally {
      setSubmittingCustom(false);
    }
  };

  const handleResetFilters = () => {
    setSearchInput("");
    setDebouncedQuery("");
    setSelectedTopic("All");
    setSelectedQuestionType("All");
  };

  if (authLoading || !isAuthenticated) {
    return (
      <div className="flex min-h-screen items-center justify-center bg-surface">
        <div className="flex items-center gap-3 rounded-xl border border-hairline bg-surface-container-lowest px-5 py-3.5 shadow-card-resting">
          <Loader2 className="h-4 w-4 animate-spin text-primary-container" />
          <span className="text-body-md text-on-surface-variant">
            Loading Prompt Library...
          </span>
        </div>
      </div>
    );
  }

  return (
    <div className="flex min-h-screen flex-col bg-surface text-on-surface md:flex-row">
      <AppSidebar />

      <main className="min-w-0 flex-1 bg-surface px-4 py-6 sm:px-6 lg:px-8 lg:py-8">
        <div className="mx-auto flex max-w-7xl flex-col gap-6">
          {/* Page Header */}
          <header className="flex flex-col gap-5">
            <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-end">
              <div className="flex flex-col gap-1">
                <div className="flex items-center gap-1.5 text-label-md text-on-surface-variant">
                  <span>Workspace</span>
                  <ChevronRight className="h-3.5 w-3.5 text-outline" />
                  <span className="font-semibold text-primary">
                    Prompt Library
                  </span>
                </div>
                <h1 className="font-display text-headline-lg-mobile tracking-tight text-on-surface lg:text-headline-md">
                  Prompt Library
                </h1>
                <p className="text-body-md text-on-surface-variant">
                  Curated IELTS Writing Task 2 prompts calibrated for Band 7.0+
                  and Band 8.0+ practice, complete with lexical hints.
                </p>
              </div>

              <button
                type="button"
                onClick={handleOpenModal}
                className="inline-flex shrink-0 items-center justify-center gap-2 rounded-lg bg-primary-container px-4 py-2.5 text-label-lg text-on-primary shadow-sm transition-all duration-150 hover:bg-primary active:scale-[0.98]"
              >
                <Plus className="h-4 w-4" />
                <span>Custom Prompt</span>
              </button>
            </div>

            {/* Search, Topic Filter Pills & Task Type Dropdown */}
            <div className="flex flex-col gap-4 rounded-xl border border-hairline bg-surface-container-lowest p-4 shadow-card-resting">
              <div className="flex flex-col justify-between gap-3 lg:flex-row lg:items-center">
                {/* Real-time Search Input */}
                <div className="relative w-full lg:w-80">
                  <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-on-surface-variant" />
                  <input
                    type="text"
                    value={searchInput}
                    onChange={(e) => setSearchInput(e.target.value)}
                    placeholder="Search prompts by keyword..."
                    aria-label="Search prompts by keyword"
                    className="w-full rounded-lg border border-outline-variant bg-surface-container-lowest py-2 pl-9 pr-9 text-body-md text-on-surface placeholder:text-on-surface-variant/70 transition-colors focus:border-primary-container focus:outline-none focus:ring-2 focus:ring-primary-container/20"
                  />
                  {searchInput && (
                    <button
                      type="button"
                      onClick={() => setSearchInput("")}
                      aria-label="Clear search query"
                      className="absolute right-2.5 top-1/2 -translate-y-1/2 rounded p-0.5 text-on-surface-variant hover:bg-surface-container-low hover:text-on-surface"
                    >
                      <X className="h-3.5 w-3.5" />
                    </button>
                  )}
                </div>

                {/* Task / Question Type Dropdown + Result Counter */}
                <div className="flex flex-wrap items-center gap-3">
                  <select
                    aria-label="Filter by Task 2 Question Type"
                    value={selectedQuestionType}
                    onChange={(e) => setSelectedQuestionType(e.target.value)}
                    className="w-full rounded-lg border border-outline-variant bg-surface-container-lowest px-3 py-2 text-body-md text-on-surface transition-colors focus:border-primary-container focus:outline-none focus:ring-2 focus:ring-primary-container/20 sm:w-56"
                  >
                    {QUESTION_TYPE_OPTIONS.map((opt) => (
                      <option key={opt.value} value={opt.value}>
                        {opt.label}
                      </option>
                    ))}
                  </select>

                  <span className="inline-flex items-center gap-1.5 rounded-full bg-surface-container-low px-3 py-1.5 text-label-md tabular-nums text-on-surface-variant">
                    <BookOpen className="h-3.5 w-3.5 text-primary" />
                    <span>
                      {loading
                        ? "Loading..."
                        : `${prompts.length} ${prompts.length === 1 ? "prompt" : "prompts"}`}
                    </span>
                  </span>
                </div>
              </div>

              {/* Topic Filter Pills */}
              <div
                role="group"
                aria-label="Filter prompts by topic"
                className="flex flex-wrap items-center gap-2 border-t border-outline-variant/40 pt-3"
              >
                {TOPIC_FILTERS.map((topic) => {
                  const isActive = selectedTopic === topic;
                  return (
                    <button
                      key={topic}
                      type="button"
                      onClick={() => setSelectedTopic(topic)}
                      aria-pressed={isActive}
                      className={cn(
                        "rounded-full px-3.5 py-1.5 text-label-md transition-all duration-150",
                        isActive
                          ? "bg-primary-container font-semibold text-on-primary shadow-sm"
                          : "bg-surface-container-low text-on-surface-variant hover:bg-surface-container hover:text-on-surface"
                      )}
                    >
                      {topic}
                    </button>
                  );
                })}
              </div>
            </div>
          </header>

          {/* Fetch Error Banner */}
          {fetchError && (
            <div
              role="alert"
              className="flex items-center justify-between gap-4 rounded-xl border border-semantic-grammar/30 bg-semantic-grammar-bg px-4 py-3 text-body-sm text-red-800"
            >
              <div className="flex items-center gap-2.5">
                <AlertCircle className="h-4 w-4 shrink-0 text-semantic-grammar" />
                <span>{fetchError}</span>
              </div>
              <button
                type="button"
                onClick={() => void loadPrompts()}
                className="rounded-lg border border-red-300 bg-white px-3 py-1 text-label-md font-medium text-red-700 hover:bg-red-50"
              >
                Retry
              </button>
            </div>
          )}

          {/* 3-Column Grid of IELTS Prompt Cards */}
          {loading ? (
            <section
              aria-label="Loading prompts"
              className="grid grid-cols-1 gap-gutter md:grid-cols-2 xl:grid-cols-3"
            >
              {Array.from({ length: 6 }).map((_, idx) => (
                <div
                  key={idx}
                  className="flex h-64 animate-pulse flex-col justify-between rounded-2xl border border-hairline bg-surface-container-lowest p-space-lg"
                >
                  <div className="space-y-3">
                    <div className="flex justify-between">
                      <div className="h-6 w-24 rounded-full bg-surface-container-low" />
                      <div className="h-6 w-20 rounded-full bg-surface-container-low" />
                    </div>
                    <div className="h-5 w-3/4 rounded bg-surface-container-low" />
                    <div className="space-y-2 pt-1">
                      <div className="h-4 w-full rounded bg-surface-container-low" />
                      <div className="h-4 w-full rounded bg-surface-container-low" />
                      <div className="h-4 w-2/3 rounded bg-surface-container-low" />
                    </div>
                  </div>
                  <div className="flex items-center justify-between border-t border-outline-variant/40 pt-4">
                    <div className="h-4 w-28 rounded bg-surface-container-low" />
                    <div className="h-9 w-28 rounded-lg bg-surface-container-low" />
                  </div>
                </div>
              ))}
            </section>
          ) : prompts.length === 0 ? (
            <section className="flex flex-col items-center justify-center rounded-2xl border border-hairline bg-surface-container-lowest px-6 py-16 text-center shadow-card-resting">
              <div className="mb-3 flex h-12 w-12 items-center justify-center rounded-full bg-surface-container-low text-on-surface-variant">
                <SearchX className="h-6 w-6" />
              </div>
              <h2 className="font-display text-headline-sm text-on-surface">
                No matching prompts found
              </h2>
              <p className="mt-1 max-w-md text-body-md text-on-surface-variant">
                Try adjusting your topic filter, question type, or search
                keywords, or create your own custom writing prompt.
              </p>
              <div className="mt-5 flex flex-wrap items-center justify-center gap-3">
                <button
                  type="button"
                  onClick={handleResetFilters}
                  className="rounded-lg border border-outline-variant bg-surface-container-lowest px-4 py-2 text-label-lg text-on-surface transition-colors hover:bg-surface-container-low"
                >
                  Reset Filters
                </button>
                <button
                  type="button"
                  onClick={handleOpenModal}
                  className="inline-flex items-center gap-1.5 rounded-lg bg-primary-container px-4 py-2 text-label-lg text-on-primary transition-colors hover:bg-primary"
                >
                  <Plus className="h-4 w-4" />
                  <span>Create Custom Prompt</span>
                </button>
              </div>
            </section>
          ) : (
            <section
              aria-label="IELTS Writing Prompts"
              className="grid grid-cols-1 gap-gutter md:grid-cols-2 xl:grid-cols-3"
            >
              {prompts.map((prompt) => (
                <article
                  key={prompt.id}
                  className="group flex flex-col justify-between rounded-2xl border border-hairline bg-surface-container-lowest p-space-lg shadow-card-resting transition-all duration-150 hover:border-slate-300 hover:shadow-card-elevated"
                >
                  <div className="flex flex-col gap-3.5">
                    {/* Badges Row */}
                    <div className="flex items-center justify-between gap-2">
                      <span
                        className={cn(
                          "rounded-full px-2.5 py-1 text-label-sm",
                          topicBadgeStyle(prompt.topicCategory)
                        )}
                      >
                        {prompt.topicCategory}
                      </span>
                      <span
                        className={cn(
                          "rounded-full px-2.5 py-1 text-label-sm tabular-nums",
                          difficultyBadgeStyle(prompt)
                        )}
                      >
                        {prompt.isCustom
                          ? "Custom"
                          : `Band ${prompt.difficultyBand.toFixed(1)}+`}
                      </span>
                    </div>

                    {/* Title */}
                    <h2 className="font-display text-label-lg font-semibold leading-snug text-on-surface">
                      {prompt.title}
                    </h2>

                    {/* Prompt Excerpt in Newsreader Serif */}
                    <p className="line-clamp-4 font-essay text-[16.5px] leading-[1.65] text-on-surface-variant">
                      {prompt.promptText}
                    </p>

                    {prompt.vocabHints.length > 0 && (
                      <div className="inline-flex items-center gap-1.5 text-body-sm text-on-surface-variant">
                        <Lightbulb className="h-3.5 w-3.5 text-primary-container" />
                        <span className="tabular-nums">
                          {prompt.vocabHints.length} Band 8 vocabulary hints
                        </span>
                      </div>
                    )}
                  </div>

                  {/* Card Footer */}
                  <div className="mt-5 flex items-center justify-between border-t border-outline-variant/40 pt-4">
                    <span className="text-label-md text-on-surface-variant">
                      {prompt.questionType} &middot; 40 mins
                    </span>
                    <Link
                      href={`/studio?promptId=${prompt.id}`}
                      className="inline-flex items-center gap-1.5 rounded-lg bg-surface-container-low px-3.5 py-2 text-label-md font-semibold text-primary transition-all duration-150 hover:bg-primary-container hover:text-on-primary active:scale-[0.98]"
                    >
                      <span>Start Writing</span>
                      <ArrowRight className="h-3.5 w-3.5 transition-transform duration-150 group-hover:translate-x-0.5" />
                    </Link>
                  </div>
                </article>
              ))}
            </section>
          )}
        </div>
      </main>

      {/* Custom Prompt Modal */}
      <AnimatePresence>
        {modalOpen && (
          <div
            role="dialog"
            aria-modal="true"
            aria-labelledby="custom-prompt-modal-title"
            className="fixed inset-0 z-50 flex items-center justify-center p-4"
          >
            <motion.div
              initial={{ opacity: 0 }}
              animate={{ opacity: 1 }}
              exit={{ opacity: 0 }}
              transition={{ duration: prefersReducedMotion ? 0.05 : 0.16 }}
              onClick={() => setModalOpen(false)}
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
              className="relative z-10 w-full max-w-xl rounded-2xl border border-hairline bg-surface-container-lowest p-space-lg shadow-card-elevated"
            >
              <div className="flex items-center justify-between border-b border-outline-variant/60 pb-4">
                <div>
                  <h2
                    id="custom-prompt-modal-title"
                    className="font-display text-headline-sm text-on-surface"
                  >
                    Create Custom Prompt
                  </h2>
                  <p className="mt-0.5 text-body-sm text-on-surface-variant">
                    Saved privately to your account for Writing Studio practice.
                  </p>
                </div>
                <button
                  type="button"
                  onClick={() => setModalOpen(false)}
                  aria-label="Close modal"
                  className="rounded-lg p-1.5 text-on-surface-variant transition-colors hover:bg-surface-container-low hover:text-on-surface"
                >
                  <X className="h-5 w-5" />
                </button>
              </div>

              {customFormError && (
                <div
                  role="alert"
                  className="mt-4 flex items-start gap-2 rounded-lg border border-semantic-grammar/30 bg-semantic-grammar-bg px-3 py-2.5 text-body-sm text-red-800"
                >
                  <AlertCircle className="mt-0.5 h-4 w-4 shrink-0 text-semantic-grammar" />
                  <span>{customFormError}</span>
                </div>
              )}

              <form
                onSubmit={handleCreateCustomPrompt}
                className="mt-4 flex flex-col gap-4"
              >
                <div>
                  <label
                    htmlFor="custom-title"
                    className="mb-1.5 block text-label-md text-on-surface"
                  >
                    Prompt Title
                  </label>
                  <input
                    id="custom-title"
                    type="text"
                    value={customTitle}
                    onChange={(e) => {
                      setCustomTitle(e.target.value);
                      if (customFieldErrors.title) {
                        setCustomFieldErrors((prev) => ({
                          ...prev,
                          title: "",
                        }));
                      }
                    }}
                    placeholder="e.g., Remote Learning in Secondary Schools"
                    required
                    className={cn(
                      "w-full rounded-lg border bg-surface-container-lowest px-3 py-2 text-body-md text-on-surface placeholder:text-outline focus:outline-none focus:ring-2",
                      customFieldErrors.title
                        ? "border-semantic-grammar focus:border-semantic-grammar focus:ring-semantic-grammar/20"
                        : "border-outline-variant focus:border-primary-container focus:ring-primary-container/20"
                    )}
                  />
                  {customFieldErrors.title && (
                    <p className="mt-1 text-body-sm text-red-700">
                      {customFieldErrors.title}
                    </p>
                  )}
                </div>

                <div className="grid grid-cols-1 gap-3 sm:grid-cols-3">
                  <div>
                    <label
                      htmlFor="custom-topic"
                      className="mb-1.5 block text-label-md text-on-surface"
                    >
                      Topic
                    </label>
                    <select
                      id="custom-topic"
                      value={customTopic}
                      onChange={(e) => setCustomTopic(e.target.value)}
                      className="h-10 w-full whitespace-nowrap rounded-lg border border-outline-variant bg-surface-container-lowest px-3 py-2 text-body-md text-on-surface focus:border-primary-container focus:outline-none focus:ring-2 focus:ring-primary-container/20"
                    >
                      {CUSTOM_TOPICS.map((topic) => (
                        <option key={topic} value={topic}>
                          {topic}
                        </option>
                      ))}
                    </select>
                  </div>

                  <div>
                    <label
                      htmlFor="custom-question-type"
                      className="mb-1.5 block text-label-md text-on-surface"
                    >
                      Question Type
                    </label>
                    <select
                      id="custom-question-type"
                      value={customQuestionType}
                      onChange={(e) => setCustomQuestionType(e.target.value)}
                      className="h-10 w-full whitespace-nowrap rounded-lg border border-outline-variant bg-surface-container-lowest px-3 py-2 text-body-md text-on-surface focus:border-primary-container focus:outline-none focus:ring-2 focus:ring-primary-container/20"
                    >
                      <option value="Opinion">Opinion</option>
                      <option value="Discussion">Discussion</option>
                      <option value="Problem/Solution">Problem/Solution</option>
                      <option value="Two-Part">Two-Part</option>
                    </select>
                  </div>

                  <div>
                    <label
                      htmlFor="custom-task-type"
                      className="mb-1.5 block text-label-md text-on-surface"
                    >
                      Task Category
                    </label>
                    <select
                      id="custom-task-type"
                      value={customTaskType}
                      onChange={(e) =>
                        setCustomTaskType(e.target.value as TaskType)
                      }
                      className="h-10 w-full whitespace-nowrap rounded-lg border border-outline-variant bg-surface-container-lowest px-3 py-2 text-body-md text-on-surface focus:border-primary-container focus:outline-none focus:ring-2 focus:ring-primary-container/20"
                    >
                      {CUSTOM_TASK_TYPES.map((t) => (
                        <option key={t.value} value={t.value}>
                          {t.label}
                        </option>
                      ))}
                    </select>
                  </div>
                </div>

                <div>
                  <label
                    htmlFor="custom-question"
                    className="mb-1.5 block text-label-md text-on-surface"
                  >
                    Prompt Question
                  </label>
                  <textarea
                    id="custom-question"
                    rows={4}
                    value={customPromptText}
                    onChange={(e) => {
                      setCustomPromptText(e.target.value);
                      if (customFieldErrors.promptText) {
                        setCustomFieldErrors((prev) => ({
                          ...prev,
                          promptText: "",
                        }));
                      }
                    }}
                    placeholder="Enter the full IELTS Writing prompt statement and task question..."
                    required
                    className={cn(
                      "w-full rounded-lg border bg-surface-container-lowest px-3 py-2 text-body-md text-on-surface placeholder:text-outline focus:outline-none focus:ring-2",
                      customFieldErrors.promptText
                        ? "border-semantic-grammar focus:border-semantic-grammar focus:ring-semantic-grammar/20"
                        : "border-outline-variant focus:border-primary-container focus:ring-primary-container/20"
                    )}
                  />
                  {customFieldErrors.promptText && (
                    <p className="mt-1 text-body-sm text-red-700">
                      {customFieldErrors.promptText}
                    </p>
                  )}
                </div>

                <div className="flex items-center justify-end gap-3 border-t border-outline-variant/50 pt-4">
                  <button
                    type="button"
                    onClick={() => setModalOpen(false)}
                    className="rounded-lg border border-outline-variant bg-surface-container-lowest px-4 py-2 text-label-lg text-on-surface transition-colors hover:bg-surface-container-low"
                  >
                    Cancel
                  </button>
                  <button
                    type="submit"
                    disabled={submittingCustom}
                    className="inline-flex items-center gap-2 rounded-lg bg-primary-container px-4 py-2 text-label-lg text-on-primary transition-colors hover:bg-primary disabled:cursor-not-allowed disabled:opacity-70"
                  >
                    {submittingCustom ? (
                      <>
                        <Loader2 className="h-4 w-4 animate-spin" />
                        <span>Saving...</span>
                      </>
                    ) : (
                      <span>Add Prompt</span>
                    )}
                  </button>
                </div>
              </form>
            </motion.div>
          </div>
        )}
      </AnimatePresence>

      {/* Smooth Toast Feedback */}
      <AnimatePresence>
        {toast && (
          <motion.div
            key={toast.id}
            role="status"
            aria-live="polite"
            initial={
              prefersReducedMotion ? { opacity: 1 } : { opacity: 0, y: 14 }
            }
            animate={{ opacity: 1, y: 0 }}
            exit={prefersReducedMotion ? { opacity: 0 } : { opacity: 0, y: 10 }}
            transition={{ duration: 0.18 }}
            className="fixed bottom-6 right-6 z-50 flex items-center gap-2.5 rounded-xl border border-hairline bg-inverse-surface px-4 py-3 text-body-sm text-inverse-on-surface shadow-card-elevated"
          >
            <CheckCircle2 className="h-4 w-4 shrink-0 text-secondary-fixed-dim" />
            <span>{toast.text}</span>
          </motion.div>
        )}
      </AnimatePresence>
    </div>
  );
}
