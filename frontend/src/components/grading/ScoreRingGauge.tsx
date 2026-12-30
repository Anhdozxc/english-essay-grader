"use client";

import React, { useEffect, useState } from "react";
import { animate, motion, useMotionValue, useReducedMotion } from "framer-motion";

interface ScoreRingGaugeProps {
  score: number;
  scaleMax: number;
  size?: number;
}

export function ScoreRingGauge({
  score,
  scaleMax,
  size = 112,
}: ScoreRingGaugeProps) {
  const prefersReducedMotion = useReducedMotion();
  const clampedRatio = Math.max(0, Math.min(1, scaleMax > 0 ? score / scaleMax : 0));

  const radius = 42;
  const circumference = 2 * Math.PI * radius;
  const targetOffset = circumference * (1 - clampedRatio);

  const countValue = useMotionValue(prefersReducedMotion ? score : 0);
  const [displayScore, setDisplayScore] = useState<string>(
    prefersReducedMotion ? score.toFixed(1) : "0.0"
  );

  useEffect(() => {
    if (prefersReducedMotion) {
      setDisplayScore(score.toFixed(1));
      return;
    }

    countValue.set(0);
    const controls = animate(countValue, score, {
      type: "spring",
      stiffness: 75,
      damping: 18,
      mass: 0.9,
      onUpdate: (latest) => {
        const clamped = Math.max(0, Math.min(score, latest));
        setDisplayScore(clamped.toFixed(1));
      },
      onComplete: () => {
        setDisplayScore(score.toFixed(1));
      },
    });

    return () => controls.stop();
  }, [score, countValue, prefersReducedMotion]);

  const strokeColor =
    clampedRatio >= 0.78
      ? "#006c49"
      : clampedRatio >= 0.62
        ? "#4f46e5"
        : "#b45309";

  return (
    <div
      className="relative flex shrink-0 items-center justify-center"
      style={{ width: size, height: size }}
      aria-label={`Overall score ${score.toFixed(1)} out of ${scaleMax.toFixed(1)}`}
    >
      <svg className="h-full w-full -rotate-90" viewBox="0 0 100 100">
        <circle
          cx="50"
          cy="50"
          r={radius}
          fill="none"
          stroke="#e2e7ff"
          strokeWidth="8"
        />
        <motion.circle
          cx="50"
          cy="50"
          r={radius}
          fill="none"
          stroke={strokeColor}
          strokeWidth="8"
          strokeLinecap="round"
          strokeDasharray={circumference}
          initial={{
            strokeDashoffset: prefersReducedMotion ? targetOffset : circumference,
          }}
          animate={{ strokeDashoffset: targetOffset }}
          transition={
            prefersReducedMotion
              ? { duration: 0.05 }
              : {
                  type: "spring",
                  stiffness: 65,
                  damping: 16,
                  mass: 0.9,
                }
          }
        />
      </svg>

      <div className="absolute inset-0 flex flex-col items-center justify-center">
        <span className="font-display text-[22px] font-bold leading-none tabular-nums text-on-surface">
          {displayScore}
        </span>
        <span className="mt-1 text-label-sm tabular-nums text-on-surface-variant">
          / {scaleMax.toFixed(1)}
        </span>
      </div>
    </div>
  );
}
