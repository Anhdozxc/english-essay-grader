---
name: Editorial Precision
colors:
  surface: '#faf8ff'
  surface-dim: '#d2d9f4'
  surface-bright: '#faf8ff'
  surface-container-lowest: '#ffffff'
  surface-container-low: '#f2f3ff'
  surface-container: '#eaedff'
  surface-container-high: '#e2e7ff'
  surface-container-highest: '#dae2fd'
  on-surface: '#131b2e'
  on-surface-variant: '#464555'
  inverse-surface: '#283044'
  inverse-on-surface: '#eef0ff'
  outline: '#777587'
  outline-variant: '#c7c4d8'
  surface-tint: '#4d44e3'
  primary: '#3525cd'
  on-primary: '#ffffff'
  primary-container: '#4f46e5'
  on-primary-container: '#dad7ff'
  inverse-primary: '#c3c0ff'
  secondary: '#006c49'
  on-secondary: '#ffffff'
  secondary-container: '#6cf8bb'
  on-secondary-container: '#00714d'
  tertiary: '#684000'
  on-tertiary: '#ffffff'
  tertiary-container: '#885500'
  on-tertiary-container: '#ffd4a4'
  error: '#ba1a1a'
  on-error: '#ffffff'
  error-container: '#ffdad6'
  on-error-container: '#93000a'
  primary-fixed: '#e2dfff'
  primary-fixed-dim: '#c3c0ff'
  on-primary-fixed: '#0f0069'
  on-primary-fixed-variant: '#3323cc'
  secondary-fixed: '#6ffbbe'
  secondary-fixed-dim: '#4edea3'
  on-secondary-fixed: '#002113'
  on-secondary-fixed-variant: '#005236'
  tertiary-fixed: '#ffddb8'
  tertiary-fixed-dim: '#ffb95f'
  on-tertiary-fixed: '#2a1700'
  on-tertiary-fixed-variant: '#653e00'
  background: '#faf8ff'
  on-background: '#131b2e'
  surface-variant: '#dae2fd'
typography:
  headline-lg:
    fontFamily: Plus Jakarta Sans
    fontSize: 36px
    fontWeight: '700'
    lineHeight: 44px
    letterSpacing: -0.02em
  headline-lg-mobile:
    fontFamily: Plus Jakarta Sans
    fontSize: 28px
    fontWeight: '700'
    lineHeight: 36px
    letterSpacing: -0.02em
  headline-md:
    fontFamily: Plus Jakarta Sans
    fontSize: 24px
    fontWeight: '600'
    lineHeight: 32px
    letterSpacing: -0.015em
  headline-sm:
    fontFamily: Plus Jakarta Sans
    fontSize: 18px
    fontWeight: '600'
    lineHeight: 26px
    letterSpacing: -0.01em
  body-lg:
    fontFamily: Inter
    fontSize: 16px
    fontWeight: '400'
    lineHeight: 24px
  body-md:
    fontFamily: Inter
    fontSize: 14px
    fontWeight: '400'
    lineHeight: 20px
  body-sm:
    fontFamily: Inter
    fontSize: 13px
    fontWeight: '400'
    lineHeight: 18px
  essay-reading:
    fontFamily: Newsreader
    fontSize: 18px
    fontWeight: '400'
    lineHeight: 30px
  label-lg:
    fontFamily: Inter
    fontSize: 14px
    fontWeight: '500'
    lineHeight: 20px
  label-md:
    fontFamily: Inter
    fontSize: 12px
    fontWeight: '500'
    lineHeight: 16px
    letterSpacing: 0.01em
  label-sm:
    fontFamily: Inter
    fontSize: 11px
    fontWeight: '600'
    lineHeight: 14px
    letterSpacing: 0.04em
rounded:
  sm: 0.25rem
  DEFAULT: 0.5rem
  md: 0.75rem
  lg: 1rem
  xl: 1.5rem
  full: 9999px
spacing:
  gutter: 1.25rem
  margin: 1.5rem
  space-xs: 0.25rem
  space-sm: 0.5rem
  space-md: 1rem
  space-lg: 1.5rem
  space-xl: 2.5rem
---

## Brand & Style

This design system embodies **Clean Editorial Minimalism**—a focused, high-craft aesthetic inspired by modern productivity workspaces like Linear, Notion, and Vercel. Designed for BandCraft AI, an AI-powered English Essay and IELTS Writing Grader, it balances the analytical rigor of an academic evaluation tool with the calm, distraction-free clarity of a contemporary editorial studio.

### Brand Personality & Target Audience
- **Personality:** Analytical, encouraging, precise, and quietly confident. It avoids gamified clutter in favor of intellectual clarity.
- **Target Audience:** IELTS candidates, academic writers, and English learners who need clear, actionable, and trustworthy feedback on complex writing tasks.
- **Emotional Response:** Calm focus, trust in AI-driven scoring, and a sense of measurable progress.

### Visual Direction
The interface pairs a crisp, warm off-white canvas with pure white elevated surfaces, hairline borders, and generous whitespace. Geometric headings provide a welcoming, modern voice, while utilitarian sans-serif controls keep the workspace sharp. For the essay reading pane, a classic literary serif grounds the writing experience in an authentic editorial context.

## Colors

The palette is anchored in a high-clarity **light mode** that prioritizes long-form reading comfort and instant scannability of AI-generated feedback.

### Core Surfaces & Neutrals
- **Canvas Background (`#F8FAFC`):** A cool-warm off-white that reduces eye strain compared to pure white, serving as the foundational workspace layer.
- **Elevated Surface (`#FFFFFF`):** Pure white reserved for cards, split-pane editors, and modal dialogs to create crisp visual separation.
- **Hairline Borders (`#E2E8F0`):** Subtle 1px structural dividers that define containers and split panes without heavy visual weight.
- **Primary Ink (`#0F172A`):** Deep slate for primary headings, essay text, and high-contrast UI labels.
- **Secondary Ink (`#475569` / `#64748B`):** Muted slate tones for metadata, word counts, and supporting rubric descriptions.

### Brand & Semantic Accents
- **Primary — Electric Indigo (`#4F46E5`):** Used sparingly for primary actions (e.g., "Grade Essay"), active navigation states, and overall Band Score highlights.
- **Semantic Feedback Highlights:**
  - **Grammar Errors — Rose (`#EF4444`):** Used for inline underline highlights, error badges, and grammar correction cards.
  - **Vocabulary Improvements — Amber (`#F59E0B`):** Indicates lexical resource suggestions, phrasing enhancements, and collocation tips.
  - **Band 8.0+ Upgrades — Emerald (`#10B981`):** Highlights high-band sentence rewrites, strengths, and mastered criteria.

When applying semantic colors to inline essay text, pair a 10%–12% opacity background tint with a 2px bottom border or left accent bar so the underlying text remains effortlessly legible.

## Typography

The typographic hierarchy separates **workspace chrome** from **editorial content** to reduce cognitive load during essay review.

- **Headlines (`Plus Jakarta Sans`):** Friendly, geometric, and slightly rounded, used for Band Score summaries, section headers, and dashboard titles. Tight negative letter-spacing (`-0.015em` to `-0.02em`) keeps display text compact and modern.
- **UI Controls & Feedback (`Inter`):** Neutral and utilitarian, used for navigation, rubric breakdowns, buttons, and micro-badges. Tabular numerals (`font-variant-numeric: tabular-nums`) should be enabled for all Band Scores, word counts, and timer displays.
- **Essay Reading Pane (`Newsreader`):** A refined literary serif reserved exclusively for the student's essay text and Band 8.0+ rewritten passages. Its generous `30px` line height (`1.67` ratio) ensures comfortable long-form reading and leaves breathing room for inline semantic underlines.

On mobile viewports, `headline-lg` scales down to `headline-lg-mobile` (`28px`) to preserve above-the-fold hierarchy without wrapping excessively.

## Layout & Spacing

This design system uses a **12-column fluid grid** optimized for a **split-pane workspace** feel, giving equal respect to the essay editor/reader and the AI feedback inspector.

### Grid & Split-Pane Architecture
- **Desktop (`>= 1024px`):** Outer margins of `24px` (`1.5rem`) and `20px` (`1.25rem`) gutters. The primary grading view splits into a **7-column** essay reading pane on the left and a **5-column** sticky feedback & rubric inspector on the right, separated by a subtle 1px `#E2E8F0` divider or `20px` gutter.
- **Tablet (`768px – 1023px`):** Collapses to an 8-column grid. The split-pane transitions to a 60/40 ratio or a tabbed switcher ("Essay" / "AI Feedback") if viewport width drops below `900px`.
- **Mobile (`< 768px`):** Single-column fluid layout with `16px` (`1rem`) outer margins. The essay pane sits above a collapsible bottom sheet or tabbed drawer for AI feedback cards.

### Spacing Rhythm
Generous whitespace is a core feature. Cards use `space-lg` (`1.5rem`) internal padding, while distinct sections within the feedback inspector are separated by `space-xl` (`2.5rem`). Micro-elements like badge pills and icon-label pairs use `space-xs` (`0.25rem`) to `space-sm` (`0.5rem`) gaps.

## Elevation & Depth

Depth is conveyed through a disciplined combination of **low-contrast hairline outlines** and **soft, layered ambient shadows**, avoiding heavy drop shadows or harsh contrast.

- **Base Canvas (`#F8FAFC`) vs. Elevated Cards (`#FFFFFF`):** Surface contrast provides the primary layer of separation.
- **Hairline Borders:** Every elevated card, input field, and split-pane container is framed by a `1px solid #E2E8F0` border to maintain crisp edges on light backgrounds.
- **Soft Layered Shadows:** Elevated cards and floating popovers (such as inline grammar correction tooltips) use a two-tier ambient shadow tinted with deep slate (`#0F172A`):
  - *Card Resting:* `0 1px 2px rgba(15, 23, 42, 0.04), 0 4px 12px rgba(15, 23, 42, 0.03)`
  - *Popover / Floating Inspector:* `0 4px 6px -1px rgba(15, 23, 42, 0.05), 0 12px 24px -4px rgba(15, 23, 42, 0.08)`
- **Interactive Hover:** Interactive cards subtly darken their border to `#CBD5E1` and elevate smoothly over `150ms cubic-bezier(0.16, 1, 0.3, 1)`.

## Shapes

With a roundedness level of `2` (**Rounded**), the interface balances geometric precision with approachable softness.

- **Primary Cards & Containers (`rounded-2xl` / `1rem`–`1.5rem`):** Essay panes, rubric summary cards, and feedback containers use generous `1rem` (`16px`) to `1.5rem` (`24px`) corner radii to create a welcoming, modern workspace.
- **Interactive Controls (`0.5rem` / `8px`):** Buttons, text inputs, and dropdown menus use `0.5rem` (`8px`) roundedness for crisp, utilitarian alignment.
- **Micro-Badge Pills (`9999px`):** Semantic status tags (e.g., `Grammar`, `Vocabulary`, `Band 8.0+`), criterion scores, and filter chips use full pill radii to visually distinguish metadata from structural containers.

## Components

All components adhere to the 1px `#E2E8F0` border language, `#FFFFFF` elevated surfaces, and `Inter` UI typography.

- **Buttons:**
  - *Primary:* Solid Electric Indigo (`#4F46E5`) fill, `#FFFFFF` label, `0.5rem` radius, `0.5rem 1rem` padding. Hover darkens to `#4338CA` with a subtle indigo-tinted shadow.
  - *Secondary / Ghost:* Transparent or `#FFFFFF` fill with `1px solid #E2E8F0` border and `#0F172A` text. Hover shifts background to `#F1F5F9`.
- **Micro-Badge Pills & Chips:**
  - Pill-shaped (`9999px`), `11px`–`12px` medium/semibold `Inter` text, `2px 8px` padding.
  - Semantic variants use a 10% tint background with matching dark-mode-safe text: Rose (`#FEF2F2` bg / `#DC2626` text) for Grammar, Amber (`#FFFBEB` bg / `#D97706` text) for Vocabulary, and Emerald (`#ECFDF5` bg / `#059669` text) for Band 8.0+ Upgrades.
- **Cards:**
  - Pure white (`#FFFFFF`), `rounded-2xl` (`1rem`–`1.5rem`), `1px solid #E2E8F0`, `1.5rem` padding, and soft layered ambient shadow.
- **Input Fields & Essay Editor:**
  - `#FFFFFF` background, `1px solid #E2E8F0` border, `0.5rem` radius. Focus state applies a `2px` Electric Indigo (`#4F46E5`) ring at 20% opacity with a `#4F46E5` border.
- **Lists & Rubric Breakdowns:**
  - Clean vertical lists separated by `1px solid #F1F5F9` dividers, with `0.75rem` vertical padding and aligned tabular Band Scores on the right.
- **Checkboxes & Radio Buttons:**
  - `16px`–`18px` controls with `1px solid #CBD5E1` borders. Checked states fill with `#4F46E5` and display a crisp white checkmark or inner dot.
- **Product-Specific Components:**
  - *Inline Essay Highlight:* `Newsreader` text wrapped in a subtle semantic background tint (`10%` opacity) with a `2px` solid bottom border in Rose, Amber, or Emerald. Clicking a highlight scrolls and focuses the corresponding card in the right-hand feedback inspector.
  - *Band Score Ring / Pill:* A compact `Plus Jakarta Sans` tabular-numeral readout (e.g., `7.5`) paired with a subtle Indigo or Emerald progress arc.

## Motion & Visual Craft System

BandCraft AI operates under a **Dual-Mode Motion Architecture** that pairs flagship Awwwards / Apple / Linear visual craft on high-emotion surfaces with serene, zero-distraction ergonomics inside deep writing and reading workflows.

### 1. Showcase & High-Impact Mode (`Landing Page`, `Authentication`, `Band Score Reveal`)

Designed to evoke precision craftsmanship, trust, and awe during discovery, onboarding, and evaluation milestones:

- **Ambient Aurora Mesh Glow (`<AuroraBackground />`):**
  - Multi-layered radial mesh blurs (`#4F46E5` Electric Indigo, `#6CF8BB` Mint Emerald, and `#C3C0FF` Soft Iris) drifting organically in the background canvas (`18s–26s` infinite ease-in-out loops, `blur-3xl`, subtle `18%–28%` opacity over `#FAF8FF`).
  - GPU-composited (`transform: translate3d(...) scale(...)`, `will-change: transform`) to sustain locked 60fps rendering with zero main-thread layout thrashing.
- **Parallax Oversized Display Typography & Glassmorphism Cards:**
  - Large geometric display watermarks or hero headlines (`Plus Jakarta Sans`, `700–800`, tight `-0.03em` tracking) translate along the Y-axis via scroll-linked parallax (`useScroll` + `useTransform`) beneath translucent frosted glass surfaces (`bg-white/75 backdrop-blur-xl border border-white/60`).
- **Cursor-Tracking Spotlight Cards (`<SpotlightCard />`):**
  - Interactive feature cards, rubric previews, and auth containers track pointer coordinates using Framer Motion `useMotionValue` and `useMotionTemplate` (zero React state re-renders).
  - Projects a soft `320px–420px` radial indigo/emerald luminance across the card surface and illuminates 1px hairline borders dynamically as the cursor glides across.
- **Moving Gradient Border for Primary CTAs:**
  - Flagship CTA buttons (*"Grade My Essay"*, *"Start Free Practice"*, *"Reveal Band Score"*) feature an animated conic-gradient border sheen (`#4F46E5 -> #818CF8 -> #10B981 -> #4F46E5`) rotating smoothly around an elevated inner surface with subtle indigo glow (`0 8px 24px -4px rgba(79, 70, 229, 0.28)`).
- **Kinetic Text & Tabular Score Reveal:**
  - Section headlines reveal line-by-line or word-by-word on scroll viewport entry (`y: 18px -> 0`, `opacity: 0 -> 1`, easing `cubic-bezier(0.16, 1, 0.3, 1)`, `45ms` stagger).
  - Overall Band Score disclosures animate with tabular-numeral count-up (`font-variant-numeric: tabular-nums`) and radial SVG progress ring sweep.
- **Smooth Inertial Scroll (`<SmoothScrollProvider />` via `lenis`):**
  - Delivers silky inertial wheel/touch scrolling (`lerp: 0.1`, `smoothWheel: true`) synchronized with `requestAnimationFrame` on marketing and showcase pages.
  - Independent scrollable panes (modals, dropdowns, split-pane inspectors) opt out cleanly via `data-lenis-prevent`.

### 2. Calm Focus Mode (`Writing Studio`, `Essay Reading & Inline Grading Pane`, `Admin Panel`)

When the user enters an active writing session or reviews dense academic feedback, the motion system shifts intentionally into **Calm Focus**:

- **Zero Ambient Distraction:** Continuous background Aurora loops, scroll-hijacking Lenis inertia, and parallax layers are disabled so cognitive energy stays 100% on writing and analysis.
- **60fps Spring Micro-Interactions:**
  - Panel transitions, rubric accordions, version switchers (`v1 -> v2 -> v3`), and inline annotation popovers use crisp, damped spring physics (`stiffness: 380, damping: 32, mass: 0.8`) or fast exponential out easing (`150ms–220ms cubic-bezier(0.16, 1, 0.3, 1)`).
  - Clicking an inline `Newsreader` highlight smoothly scrolls the right-hand inspector card into view and triggers a gentle `1px -> 2px` semantic ring pulse without shifting layout (`CLS = 0`).
- **GPU-Only Properties:** Animations strictly mutate `transform` and `opacity` (plus CSS custom properties for radial gradients), never animating `width`, `height`, `top`, or `left`.

### 3. Accessibility & Reduced Motion Guardrails (`prefers-reduced-motion`)

- Every motion primitive in `src/components/motion/` checks `useReducedMotion()` (and CSS `@media (prefers-reduced-motion: reduce)`):
  - **Lenis Smooth Scroll** automatically bypasses custom wheel interpolation and falls back to native browser scrolling.
  - **Aurora Background** renders a static, balanced ambient gradient mesh without continuous drift loops.
  - **Kinetic Reveals & Parallax** collapse spatial translations (`y: 0`) into instant, gentle opacity crossfades (`<= 120ms`).
  - **Spotlight Cards** degrade gracefully to crisp static border hover states (`border-slate-300`).
