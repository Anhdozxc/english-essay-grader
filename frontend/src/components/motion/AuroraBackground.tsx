"use client";

import React from "react";
import { motion, useReducedMotion } from "framer-motion";
import { cn } from "@/lib/utils";

export interface AuroraBackgroundProps {
  children: React.ReactNode;
  className?: string;
  intensity?: "showcase" | "subtle" | "calm";
}

export function AuroraBackground({
  children,
  className,
  intensity = "showcase",
}: AuroraBackgroundProps) {
  const prefersReducedMotion = useReducedMotion();
  const shouldAnimate = !prefersReducedMotion && intensity !== "calm";

  const opacityClass =
    intensity === "showcase"
      ? "opacity-100"
      : intensity === "subtle"
        ? "opacity-60"
        : "opacity-25";

  return (
    <div
      className={cn(
        "relative min-h-screen w-full overflow-x-clip bg-background text-ink selection:bg-brand-indigo/15 selection:text-brand-indigo",
        className
      )}
    >
      {/* Ambient Editorial Aurora Mesh Layer */}
      <div
        aria-hidden="true"
        className={cn(
          "pointer-events-none fixed inset-0 z-0 overflow-hidden transition-opacity duration-700",
          opacityClass
        )}
      >
        {/* Primary Electric Indigo Glow */}
        <motion.div
          className="absolute -left-[12%] -top-[18%] h-[36rem] w-[36rem] rounded-full bg-brand-indigo/20 blur-3xl will-change-transform"
          animate={
            shouldAnimate
              ? {
                  x: [0, 70, -30, 0],
                  y: [0, 45, -25, 0],
                  scale: [1, 1.12, 0.96, 1],
                }
              : undefined
          }
          transition={{
            duration: 22,
            repeat: Infinity,
            ease: "easeInOut",
          }}
        />

        {/* Mint Emerald Band-8.0+ Glow */}
        <motion.div
          className="absolute -right-[10%] top-[8%] h-[32rem] w-[32rem] rounded-full bg-secondary-container/35 blur-3xl will-change-transform"
          animate={
            shouldAnimate
              ? {
                  x: [0, -65, 35, 0],
                  y: [0, 60, -30, 0],
                  scale: [1, 0.94, 1.1, 1],
                }
              : undefined
          }
          transition={{
            duration: 26,
            repeat: Infinity,
            ease: "easeInOut",
          }}
        />

        {/* Soft Iris Lavender Accent */}
        <motion.div
          className="absolute bottom-[-16%] left-[26%] h-[34rem] w-[42rem] rounded-full bg-primary-fixed-dim/30 blur-3xl will-change-transform"
          animate={
            shouldAnimate
              ? {
                  x: [0, 50, -45, 0],
                  y: [0, -40, 20, 0],
                  scale: [1, 1.08, 0.95, 1],
                }
              : undefined
          }
          transition={{
            duration: 24,
            repeat: Infinity,
            ease: "easeInOut",
          }}
        />

        {/* Crisp Editorial Architectural Grid Mask */}
        <div
          className="absolute inset-0 opacity-[0.35]"
          style={{
            backgroundImage:
              "linear-gradient(to right, rgba(226, 232, 240, 0.55) 1px, transparent 1px), linear-gradient(to bottom, rgba(226, 232, 240, 0.55) 1px, transparent 1px)",
            backgroundSize: "64px 64px",
            maskImage:
              "radial-gradient(ellipse 80% 65% at 50% 25%, #000 35%, transparent 100%)",
            WebkitMaskImage:
              "radial-gradient(ellipse 80% 65% at 50% 25%, #000 35%, transparent 100%)",
          }}
        />
      </div>

      {/* Foreground Content */}
      <div className="relative z-10">{children}</div>
    </div>
  );
}
