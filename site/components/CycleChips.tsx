"use client";

import { useEffect, useState } from "react";

export function CycleChips({ items, className, every = 1800, children }: { items: string[]; className?: string; every?: number; children?: React.ReactNode }) {
  const [on, setOn] = useState(0);
  useEffect(() => {
    if (matchMedia("(prefers-reduced-motion: reduce)").matches) return;
    const id = setInterval(() => setOn((i) => (i + 1) % items.length), every);
    return () => clearInterval(id);
  }, [items.length, every]);
  return (
    <div className={className}>
      {items.map((x, i) => (
        <span key={x} className={`chip${i === on ? " on" : ""}`}>{x}</span>
      ))}
      {children}
    </div>
  );
}
