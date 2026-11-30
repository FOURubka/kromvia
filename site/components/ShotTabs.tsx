"use client";

import { useLayoutEffect, useRef, useState } from "react";
import type { Lang } from "@/lib/i18n-shared";
import s from "./ShotTabs.module.css";

const SHOTS = [
  { id: "home", src: "/shots/launcher-home.webp", w: 1440, h: 900 },
  { id: "instances", src: "/shots/launcher-instances.webp", w: 1440, h: 900 },
  { id: "rooms", src: "/shots/launcher-rooms.webp", w: 1440, h: 900 },
  { id: "game", src: "/shots/client-menu.webp", w: 1380, h: 740 },
] as const;

type Id = (typeof SHOTS)[number]["id"];

const T: Record<Lang, { label: string; tabs: Record<Id, string>; alt: Record<Id, string> }> = {
  en: {
    label: "Launcher screenshots",
    tabs: { home: "Home", instances: "Instances", rooms: "Rooms", game: "In game" },
    alt: {
      home: "Kromvia launcher home page with the Play button, recent instances and quick-join servers",
      instances: "The Instances page of the Kromvia launcher with a list of installed mods",
      rooms: "The Rooms page, where you host your singleplayer world for friends",
      game: "The Kromvia client menu inside Minecraft, opened with Right Shift",
    },
  },
  uk: {
    label: "Скріншоти лаунчера",
    tabs: { home: "Головна", instances: "Збірки", rooms: "Кімнати", game: "У грі" },
    alt: {
      home: "Головна лаунчера Kromvia з кнопкою «Грати», останніми збірками й серверами",
      instances: "Сторінка збірок у лаунчері Kromvia зі списком встановлених модів",
      rooms: "Сторінка Кімнат, де ти відкриваєш свій світ друзям",
      game: "Меню клієнта Kromvia в Minecraft, відкривається на Right Shift",
    },
  },
};

export function ShotTabs({ lang, children }: { lang: Lang; children?: React.ReactNode }) {
  const t = T[lang];
  const [on, setOn] = useState<Id>("home");
  const tabs = useRef<HTMLDivElement>(null);
  const [pill, setPill] = useState<{ x: number; w: number } | null>(null);
  useLayoutEffect(() => {
    const place = () => {
      const el = tabs.current?.querySelector<HTMLElement>('[aria-selected="true"]');
      if (el) setPill({ x: el.offsetLeft, w: el.offsetWidth });
    };
    place();
    addEventListener("resize", place);
    return () => removeEventListener("resize", place);
  }, [on]);
  return (
    <div className={s.root}>
      <div className={s.head}>
        {children}
        <div className={s.tabs} role="tablist" aria-label={t.label} ref={tabs} data-ready={pill ? "" : undefined}
          style={pill ? ({ "--pill-x": `${pill.x}px`, "--pill-w": `${pill.w}px` } as React.CSSProperties) : undefined}>
          {SHOTS.map((x) => (
            <button key={x.id} type="button" role="tab" aria-selected={on === x.id} className={s.tab} onClick={() => setOn(x.id)}>
              {t.tabs[x.id]}
            </button>
          ))}
        </div>
      </div>
      <div className={s.frame}>
        {SHOTS.map((x) => (
          <img
            key={x.id}
            src={x.src}
            alt={t.alt[x.id]}
            width={x.w}
            height={x.h}
            loading="lazy"
            className={s.shot}
            data-on={on === x.id || undefined}
            aria-hidden={on !== x.id}
          />
        ))}
      </div>
    </div>
  );
}
