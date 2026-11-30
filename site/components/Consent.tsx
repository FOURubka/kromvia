"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";
import { useEffect, useRef, useState } from "react";
import type { Lang } from "@/lib/i18n-shared";
import s from "./Consent.module.css";

const KEY = "kromvia.consent";
const VID = "kromvia.vid";
const OPEN = "kromvia:consent";
const HIT = "https://api.kromvia.com/a/hit";

const T = {
  en: {
    head: "Mind if I count your visit?",
    body: "Kromvia is made by one person. With your OK the site remembers a random ID in this browser, so I can see which pages get read and where people come from. No ads, no third parties, nothing sold.",
    yes: "Allow counting",
    no: "Don't count me",
    more: "What exactly is stored",
    settings: "Cookie settings",
  },
  uk: {
    head: "Можна порахувати твій візит?",
    body: "Kromvia робить одна людина. Якщо погодишся, сайт запамʼятає в цьому браузері випадковий ID, щоб я бачив, які сторінки читають і звідки приходять. Без реклами, без сторонніх сервісів, нічого не продається.",
    yes: "Дозволити",
    no: "Не рахувати",
    more: "Що саме зберігається",
    settings: "Налаштування cookie",
  },
};

type Choice = "yes" | "no" | null;

function read(): Choice {
  const v = localStorage.getItem(KEY);
  return v === "yes" || v === "no" ? v : null;
}

function visitor() {
  let v = localStorage.getItem(VID);
  if (!v) {
    v = crypto.randomUUID().replace(/-/g, "").slice(0, 20);
    localStorage.setItem(VID, v);
  }
  return v;
}

export function Consent({ lang }: { lang: Lang }) {
  const t = T[lang];
  const path = usePathname();
  const [choice, setChoice] = useState<Choice>("no");
  const [open, setOpen] = useState(false);
  const [leaving, setLeaving] = useState(false);
  const first = useRef(true);

  useEffect(() => {
    const c = read();
    setChoice(c);
    setOpen(c === null && !location.pathname.startsWith("/stats"));
    const reopen = () => {
      setLeaving(false);
      setOpen(true);
    };
    addEventListener(OPEN, reopen);
    return () => removeEventListener(OPEN, reopen);
  }, []);

  useEffect(() => {
    if (choice !== "yes" || path.startsWith("/stats")) return;
    const ref = first.current ? document.referrer : "";
    first.current = false;
    const body = JSON.stringify({ p: path, r: ref, v: visitor(), l: navigator.language });
    if (!navigator.sendBeacon?.(HIT, new Blob([body], { type: "text/plain" }))) fetch(HIT, { method: "POST", body, keepalive: true }).catch(() => {});
  }, [choice, path]);

  const decide = (c: "yes" | "no") => {
    localStorage.setItem(KEY, c);
    if (c === "no") localStorage.removeItem(VID);
    setChoice(c);
    setLeaving(true);
    setTimeout(() => setOpen(false), 180);
  };

  if (!open) return null;
  return (
    <aside className={s.card} data-leaving={leaving || undefined} role="dialog" aria-labelledby="consent-head">
      <div className={s.cookie} aria-hidden="true" />
      <h2 id="consent-head" className={s.head}>{t.head}</h2>
      <p className={s.body}>{t.body}</p>
      <Link href="/privacy#analytics" className={s.more}>{t.more}</Link>
      <div className={s.actions}>
        <button type="button" className="btn ghost" onClick={() => decide("no")}>{t.no}</button>
        <button type="button" className="btn" onClick={() => decide("yes")}>{t.yes}</button>
      </div>
    </aside>
  );
}

export function ConsentButton({ lang, className }: { lang: Lang; className?: string }) {
  return (
    <button type="button" className={className} onClick={() => dispatchEvent(new Event(OPEN))}>
      {T[lang].settings}
    </button>
  );
}
