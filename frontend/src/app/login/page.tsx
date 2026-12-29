"use client";

import React, { Suspense, useEffect, useState } from "react";
import Link from "next/link";
import { useRouter, useSearchParams } from "next/navigation";
import { AnimatePresence, motion, useReducedMotion } from "framer-motion";
import {
  AlertCircle,
  ArrowRight,
  Eye,
  EyeOff,
  Loader2,
  Sparkles,
  TrendingUp,
} from "lucide-react";
import { AuroraBackground } from "@/components/motion/AuroraBackground";
import { SpotlightCard } from "@/components/motion/SpotlightCard";
import { useAuth } from "@/contexts/AuthContext";
import { ApiError } from "@/lib/api";
import { cn } from "@/lib/utils";

type AuthMode = "signin" | "signup";
type PreviewHighlight = "grammar" | "upgrade";

const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

function LoginPageContent() {
  const router = useRouter();
  const searchParams = useSearchParams();
  const prefersReducedMotion = useReducedMotion();
  const { isAuthenticated, isLoading: authLoading, login, register } = useAuth();

  const initialMode: AuthMode =
    searchParams.get("mode") === "register" ? "signup" : "signin";

  const [mode, setMode] = useState<AuthMode>(initialMode);
  const [activeHighlight, setActiveHighlight] =
    useState<PreviewHighlight>("grammar");

  const [fullName, setFullName] = useState("");
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [showPassword, setShowPassword] = useState(false);

  const [submitting, setSubmitting] = useState(false);
  const [formError, setFormError] = useState<string | null>(null);
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});

  useEffect(() => {
    if (!authLoading && isAuthenticated) {
      router.replace("/settings");
    }
  }, [authLoading, isAuthenticated, router]);

  useEffect(() => {
    if (searchParams.get("mode") === "register") {
      setMode("signup");
    } else if (searchParams.get("mode") === "signin") {
      setMode("signin");
    }
  }, [searchParams]);

  const handleModeSwitch = (nextMode: AuthMode) => {
    setMode(nextMode);
    setFormError(null);
    setFieldErrors({});
  };

  const validateClient = (): boolean => {
    const errors: Record<string, string> = {};

    if (mode === "signup" && !fullName.trim()) {
      errors.fullName = "Please enter your full name.";
    }

    if (!email.trim()) {
      errors.email = "Email address is required.";
    } else if (!EMAIL_PATTERN.test(email.trim())) {
      errors.email = "Please enter a valid email address.";
    }

    if (!password) {
      errors.password = "Password is required.";
    } else if (mode === "signup" && password.length < 8) {
      errors.password = "Password must be at least 8 characters.";
    }

    setFieldErrors(errors);
    return Object.keys(errors).length === 0;
  };

  const handleSubmit = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    setFormError(null);

    if (!validateClient()) {
      return;
    }

    setSubmitting(true);
    try {
      if (mode === "signup") {
        await register({
          fullName: fullName.trim(),
          email: email.trim(),
          password,
        });
      } else {
        await login({
          email: email.trim(),
          password,
        });
      }
      router.push("/settings");
    } catch (error) {
      if (error instanceof ApiError) {
        if (error.fieldErrors) {
          setFieldErrors(error.fieldErrors);
        }
        setFormError(error.message);
      } else {
        setFormError("Unable to complete authentication. Please try again.");
      }
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <AuroraBackground intensity="subtle">
      <main className="mx-auto grid min-h-screen w-full max-w-7xl grid-cols-1 items-center gap-8 px-6 py-8 lg:grid-cols-12 lg:gap-12 lg:py-12">
        {/* Left Column: Editorial Branding & Live Glassmorphism Band 7.5 Preview */}
        <section className="flex flex-col justify-between space-y-8 lg:col-span-6 lg:pr-6">
          {/* Brand Logo */}
          <Link href="/" className="inline-flex w-fit items-center gap-3 group">
            <div className="flex h-9 w-9 items-center justify-center rounded-lg bg-primary-container text-on-primary shadow-band-glow transition-transform duration-150 group-hover:scale-[1.03]">
              <Sparkles className="h-4 w-4" />
            </div>
            <span className="font-display text-headline-sm font-bold tracking-tight text-on-surface">
              BandCraft AI
            </span>
          </Link>

          {/* Editorial Headline & Quote */}
          <div className="space-y-4">
            <h1 className="font-display text-headline-lg-mobile text-on-surface lg:text-headline-lg">
              Precision feedback for academic writing mastery.
            </h1>
            <blockquote className="border-l-2 border-primary-container pl-4 font-essay text-essay-reading italic text-on-surface-variant">
              &ldquo;Clarity of thought is forged in revision. BandCraft AI
              transforms every draft into a structured dialogue with IELTS
              examiner standards.&rdquo;
            </blockquote>
          </div>

          {/* Glassmorphism Band 7.5 Graded Essay Snippet Preview */}
          <SpotlightCard
            spotlightColor="rgba(79, 70, 229, 0.14)"
            className="border-white/80 bg-white/75 backdrop-blur-xl shadow-card-elevated"
          >
            <div className="space-y-4">
              <div className="flex flex-wrap items-center justify-between gap-2 border-b border-outline-variant/50 pb-3">
                <div className="flex items-center gap-2">
                  <span className="text-label-sm uppercase text-on-surface-variant">
                    Task 2 Preview
                  </span>
                  <span className="text-outline-variant">&middot;</span>
                  <span className="text-label-md text-on-surface-variant">
                    Urbanization &amp; Infrastructure
                  </span>
                </div>
                <div className="inline-flex items-center gap-1.5 rounded-full bg-primary-fixed px-2.5 py-1 text-on-primary-fixed">
                  <span className="h-1.5 w-1.5 rounded-full bg-primary-container" />
                  <span className="text-label-sm tabular-nums">Band 7.5</span>
                </div>
              </div>

              <p className="font-essay text-essay-reading leading-relaxed text-on-surface">
                While rapid urbanization{" "}
                <button
                  type="button"
                  onClick={() => setActiveHighlight("grammar")}
                  onMouseEnter={() => setActiveHighlight("grammar")}
                  className={cn(
                    "inline rounded-sm border-b-2 border-semantic-grammar bg-semantic-grammar-bg px-1 text-left transition-all",
                    activeHighlight === "grammar" &&
                      "ring-2 ring-semantic-grammar/25"
                  )}
                >
                  have created
                </button>{" "}
                unprecedented economic opportunities, it has simultaneously{" "}
                <button
                  type="button"
                  onClick={() => setActiveHighlight("upgrade")}
                  onMouseEnter={() => setActiveHighlight("upgrade")}
                  className={cn(
                    "inline rounded-sm border-b-2 border-semantic-upgrade bg-semantic-upgrade-bg px-1 text-left transition-all",
                    activeHighlight === "upgrade" &&
                      "ring-2 ring-semantic-upgrade/25"
                  )}
                >
                  exacerbated systemic strain
                </button>{" "}
                on municipal transit networks.
              </p>

              {/* Micro-Feedback Pills */}
              <div className="flex flex-wrap items-center gap-2 pt-1">
                <button
                  type="button"
                  onClick={() => setActiveHighlight("grammar")}
                  className={cn(
                    "inline-flex items-center gap-1.5 rounded-full bg-semantic-grammar-bg px-2.5 py-1 text-label-sm text-red-700 transition-all",
                    activeHighlight === "grammar"
                      ? "ring-1 ring-semantic-grammar/40"
                      : "opacity-80 hover:opacity-100"
                  )}
                >
                  <AlertCircle className="h-3.5 w-3.5" />
                  <span>Grammar: &quot;has created&quot;</span>
                </button>
                <button
                  type="button"
                  onClick={() => setActiveHighlight("upgrade")}
                  className={cn(
                    "inline-flex items-center gap-1.5 rounded-full bg-semantic-upgrade-bg px-2.5 py-1 text-label-sm text-emerald-700 transition-all",
                    activeHighlight === "upgrade"
                      ? "ring-1 ring-semantic-upgrade/40"
                      : "opacity-80 hover:opacity-100"
                  )}
                >
                  <TrendingUp className="h-3.5 w-3.5" />
                  <span>Band 8.0+ Lexical Resource</span>
                </button>
              </div>

              {/* Interactive Examiner Detail Strip */}
              <AnimatePresence mode="wait">
                <motion.div
                  key={activeHighlight}
                  initial={
                    prefersReducedMotion ? { opacity: 1 } : { opacity: 0, y: 4 }
                  }
                  animate={{ opacity: 1, y: 0 }}
                  exit={
                    prefersReducedMotion
                      ? { opacity: 0 }
                      : { opacity: 0, y: -4 }
                  }
                  transition={{ duration: 0.16, ease: [0.16, 1, 0.3, 1] }}
                  className="rounded-xl border border-hairline bg-canvas/85 px-3.5 py-2.5 text-body-sm text-on-surface-variant"
                >
                  {activeHighlight === "grammar" ? (
                    <span>
                      <strong className="font-semibold text-red-700">
                        Grammatical Range &amp; Accuracy:
                      </strong>{" "}
                      Use singular verb{" "}
                      <code className="rounded bg-white px-1 py-0.5 text-xs font-semibold text-on-surface">
                        has created
                      </code>{" "}
                      to agree with the uncountable subject{" "}
                      <em>rapid urbanization</em>.
                    </span>
                  ) : (
                    <span>
                      <strong className="font-semibold text-emerald-700">
                        Band 8.0+ Collocation:
                      </strong>{" "}
                      <em>exacerbated systemic strain</em> demonstrates precise,
                      idiomatic academic vocabulary without over-ornamentation.
                    </span>
                  )}
                </motion.div>
              </AnimatePresence>
            </div>
          </SpotlightCard>
        </section>

        {/* Right Column: Elevated Authentication Card */}
        <section className="flex justify-center lg:col-span-6 lg:justify-end">
          <div className="w-full max-w-md space-y-6 rounded-2xl border border-hairline bg-white/92 p-6 shadow-card-elevated backdrop-blur-xl sm:p-8">
            {/* Animated Framer Motion Tab Toggle */}
            <div
              role="tablist"
              aria-label="Authentication mode"
              className="relative grid grid-cols-2 rounded-xl border border-outline-variant/60 bg-surface-container-low p-1"
            >
              {(
                [
                  { id: "signin", label: "Sign In" },
                  { id: "signup", label: "Create Account" },
                ] as const
              ).map((tab) => {
                const isSelected = mode === tab.id;
                return (
                  <button
                    key={tab.id}
                    type="button"
                    role="tab"
                    aria-selected={isSelected}
                    onClick={() => handleModeSwitch(tab.id)}
                    className={cn(
                      "relative z-10 rounded-lg px-3 py-2 text-label-lg transition-colors duration-150",
                      isSelected
                        ? "font-semibold text-on-surface"
                        : "text-on-surface-variant hover:text-on-surface"
                    )}
                  >
                    {isSelected && (
                      <motion.span
                        layoutId="auth-active-tab-pill"
                        transition={
                          prefersReducedMotion
                            ? { duration: 0.08 }
                            : { type: "spring", stiffness: 420, damping: 32 }
                        }
                        className="absolute inset-0 -z-10 rounded-lg bg-surface-container-lowest shadow-sm"
                      />
                    )}
                    {tab.label}
                  </button>
                );
              })}
            </div>

            {/* Form Header */}
            <AnimatePresence mode="wait">
              <motion.div
                key={mode}
                initial={
                  prefersReducedMotion ? { opacity: 1 } : { opacity: 0, y: 6 }
                }
                animate={{ opacity: 1, y: 0 }}
                exit={
                  prefersReducedMotion ? { opacity: 0 } : { opacity: 0, y: -6 }
                }
                transition={{ duration: 0.18, ease: [0.16, 1, 0.3, 1] }}
                className="space-y-1"
              >
                <h2 className="font-display text-headline-md text-on-surface">
                  {mode === "signin" ? "Welcome back" : "Create your account"}
                </h2>
                <p className="text-body-md text-on-surface-variant">
                  {mode === "signin"
                    ? "Enter your credentials to access your writing workspace."
                    : "Start with 2 free AI IELTS essay evaluations every day."}
                </p>
              </motion.div>
            </AnimatePresence>

            {/* Backend / General Error Banner */}
            <AnimatePresence>
              {formError && (
                <motion.div
                  role="alert"
                  initial={
                    prefersReducedMotion
                      ? { opacity: 1 }
                      : { opacity: 0, y: -4 }
                  }
                  animate={{ opacity: 1, y: 0 }}
                  exit={{ opacity: 0 }}
                  className="flex items-start gap-2.5 rounded-xl border border-semantic-grammar/30 bg-semantic-grammar-bg px-3.5 py-3 text-body-sm text-red-800"
                >
                  <AlertCircle className="mt-0.5 h-4 w-4 shrink-0 text-semantic-grammar" />
                  <span>{formError}</span>
                </motion.div>
              )}
            </AnimatePresence>

            {/* Auth Form */}
            <form onSubmit={handleSubmit} noValidate className="space-y-4">
              <AnimatePresence initial={false}>
                {mode === "signup" && (
                  <motion.div
                    key="fullname-wrapper"
                    initial={
                      prefersReducedMotion
                        ? { opacity: 1 }
                        : { opacity: 0, y: -6 }
                    }
                    animate={{ opacity: 1, y: 0 }}
                    exit={
                      prefersReducedMotion
                        ? { opacity: 0 }
                        : { opacity: 0, y: -6 }
                    }
                    transition={{ duration: 0.18 }}
                    className="space-y-1.5"
                  >
                    <label
                      htmlFor="fullName"
                      className="block text-label-md text-on-surface"
                    >
                      Full Name
                    </label>
                    <input
                      id="fullName"
                      name="fullName"
                      type="text"
                      autoComplete="name"
                      placeholder="Minh Nguyen"
                      value={fullName}
                      onChange={(e) => {
                        setFullName(e.target.value);
                        if (fieldErrors.fullName) {
                          setFieldErrors((prev) => ({ ...prev, fullName: "" }));
                        }
                      }}
                      className={cn(
                        "w-full rounded-lg border bg-surface-container-lowest px-3.5 py-2.5 text-body-md text-on-surface placeholder:text-outline transition-all duration-150 focus:outline-none focus:ring-2",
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
                  </motion.div>
                )}
              </AnimatePresence>

              {/* Email Address */}
              <div className="space-y-1.5">
                <label
                  htmlFor="email"
                  className="block text-label-md text-on-surface"
                >
                  Email Address
                </label>
                <input
                  id="email"
                  name="email"
                  type="email"
                  autoComplete="email"
                  placeholder="you@university.edu"
                  value={email}
                  onChange={(e) => {
                    setEmail(e.target.value);
                    if (fieldErrors.email) {
                      setFieldErrors((prev) => ({ ...prev, email: "" }));
                    }
                  }}
                  className={cn(
                    "w-full rounded-lg border bg-surface-container-lowest px-3.5 py-2.5 text-body-md text-on-surface placeholder:text-outline transition-all duration-150 focus:outline-none focus:ring-2",
                    fieldErrors.email
                      ? "border-semantic-grammar focus:border-semantic-grammar focus:ring-semantic-grammar/20"
                      : "border-outline-variant focus:border-primary-container focus:ring-primary-container/20"
                  )}
                />
                {fieldErrors.email && (
                  <p className="text-body-sm text-red-700">
                    {fieldErrors.email}
                  </p>
                )}
              </div>

              {/* Password */}
              <div className="space-y-1.5">
                <div className="flex items-center justify-between">
                  <label
                    htmlFor="password"
                    className="block text-label-md text-on-surface"
                  >
                    Password
                  </label>
                  {mode === "signup" && (
                    <span className="text-label-md text-on-surface-variant">
                      Min. 8 characters
                    </span>
                  )}
                </div>
                <div className="relative">
                  <input
                    id="password"
                    name="password"
                    type={showPassword ? "text" : "password"}
                    autoComplete={
                      mode === "signup" ? "new-password" : "current-password"
                    }
                    placeholder="Enter your password"
                    value={password}
                    onChange={(e) => {
                      setPassword(e.target.value);
                      if (fieldErrors.password) {
                        setFieldErrors((prev) => ({ ...prev, password: "" }));
                      }
                    }}
                    className={cn(
                      "w-full rounded-lg border bg-surface-container-lowest px-3.5 py-2.5 pr-10 text-body-md text-on-surface placeholder:text-outline transition-all duration-150 focus:outline-none focus:ring-2",
                      fieldErrors.password
                        ? "border-semantic-grammar focus:border-semantic-grammar focus:ring-semantic-grammar/20"
                        : "border-outline-variant focus:border-primary-container focus:ring-primary-container/20"
                    )}
                  />
                  <button
                    type="button"
                    aria-label={
                      showPassword ? "Hide password" : "Show password"
                    }
                    onClick={() => setShowPassword((prev) => !prev)}
                    className="absolute inset-y-0 right-0 flex items-center pr-3 text-on-surface-variant hover:text-on-surface"
                  >
                    {showPassword ? (
                      <EyeOff className="h-4 w-4" />
                    ) : (
                      <Eye className="h-4 w-4" />
                    )}
                  </button>
                </div>
                {fieldErrors.password && (
                  <p className="text-body-sm text-red-700">
                    {fieldErrors.password}
                  </p>
                )}
              </div>

              {/* Moving Conic-Gradient Border Primary CTA */}
              <button
                type="submit"
                disabled={submitting}
                className="group relative mt-2 flex w-full overflow-hidden rounded-xl p-[1.5px] shadow-band-glow transition-transform active:scale-[0.99] focus:outline-none focus:ring-2 focus:ring-brand-indigo/40 disabled:cursor-not-allowed disabled:opacity-70"
              >
                <span
                  aria-hidden="true"
                  className="absolute inset-[-180%] animate-border-spin bg-[conic-gradient(from_90deg_at_50%_50%,#4F46E5_0%,#818CF8_35%,#10B981_65%,#4F46E5_100%)]"
                />
                <span className="relative flex w-full items-center justify-center gap-2 rounded-[10.5px] bg-primary-container px-4 py-2.5 text-label-lg text-on-primary transition-colors group-hover:bg-primary">
                  {submitting ? (
                    <>
                      <Loader2 className="h-4 w-4 animate-spin" />
                      <span>
                        {mode === "signin"
                          ? "Signing In..."
                          : "Creating Account..."}
                      </span>
                    </>
                  ) : (
                    <>
                      <span>
                        {mode === "signin"
                          ? "Sign In to Workspace"
                          : "Create Account"}
                      </span>
                      <ArrowRight className="h-4 w-4" />
                    </>
                  )}
                </span>
              </button>
            </form>

            {/* Footer Switch Link */}
            <p className="pt-1 text-center text-body-sm text-on-surface-variant">
              {mode === "signin" ? (
                <>
                  New to BandCraft AI?{" "}
                  <button
                    type="button"
                    onClick={() => handleModeSwitch("signup")}
                    className="font-medium text-primary-container hover:text-primary hover:underline"
                  >
                    Create a free account
                  </button>
                </>
              ) : (
                <>
                  Already have an account?{" "}
                  <button
                    type="button"
                    onClick={() => handleModeSwitch("signin")}
                    className="font-medium text-primary-container hover:text-primary hover:underline"
                  >
                    Sign in
                  </button>
                </>
              )}
            </p>
          </div>
        </section>
      </main>
    </AuroraBackground>
  );
}

export default function LoginPage() {
  return (
    <Suspense
      fallback={
        <div className="flex min-h-screen items-center justify-center bg-background">
          <Loader2 className="h-6 w-6 animate-spin text-primary-container" />
        </div>
      }
    >
      <LoginPageContent />
    </Suspense>
  );
}
