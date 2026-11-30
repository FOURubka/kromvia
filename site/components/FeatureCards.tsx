import type { Card } from "@/lib/content";
import type { Lang } from "@/lib/i18n-shared";
import { Glyph } from "./Glyph";
import { CycleChips } from "./CycleChips";
import s from "./FeatureCards.module.css";

type Name = Parameters<typeof Glyph>[0]["name"];

const LOOK: Record<string, { icon: Name; shape: string; tone: string }> = {
  "card-versions": { icon: "layout", shape: "arch", tone: "violet" },
  "card-tuned": { icon: "bolt", shape: "cookie", tone: "teal" },
  "card-mods": { icon: "package", shape: "sunny", tone: "rust" },
  "card-safe": { icon: "shield", shape: "pentagon", tone: "plum" },
  "card-import": { icon: "download", shape: "sunny", tone: "amber" },
  "card-worlds": { icon: "gamepad", shape: "arch", tone: "teal" },
  "card-rooms": { icon: "rooms", shape: "arch", tone: "violet" },
  "card-friends": { icon: "users", shape: "cookie", tone: "rust" },
  "card-profile": { icon: "trophy", shape: "sunny", tone: "amber" },
};

const T = {
  en: {
    tags: { "card-versions": "Versions", "card-tuned": "Presets", "card-mods": "Content", "card-safe": "Safety", "card-import": "Import", "card-worlds": "Worlds", "card-rooms": "No server needed", "card-friends": "Online now", "card-profile": "Public page" } as Record<string, string>,
    presets: ["Max FPS", "Balance", "Quality"],
    memory: "Memory",
    worlds: ["Back up", "Copy world", "Pin server", "Fix the crash"],
  },
  uk: {
    tags: { "card-versions": "Версії", "card-tuned": "Пресети", "card-mods": "Контент", "card-safe": "Безпека", "card-import": "Імпорт", "card-worlds": "Світи", "card-rooms": "Без сервера", "card-friends": "Хто онлайн", "card-profile": "Публічна сторінка" } as Record<string, string>,
    presets: ["Макс FPS", "Баланс", "Якість"],
    memory: "Памʼять",
    worlds: ["Бекап", "Копія світу", "Закріпити сервер", "Виправити краш"],
  },
};

const LOADERS = ["Fabric", "Quilt", "Forge", "NeoForge", "Legacy Fabric", "Ornithe"];

function Extra({ id, lang }: { id: string; lang: Lang }) {
  const t = T[lang];
  if (id === "card-versions") return <CycleChips className={s.chips} items={LOADERS} />;
  if (id === "card-tuned")
    return (
      <CycleChips className={s.chips} items={t.presets} every={2200}>
        <span className="chip">
          {t.memory} <b className={s.val}>6 GB</b>
        </span>
      </CycleChips>
    );
  if (id === "card-worlds")
    return (
      <div className={s.chips}>
        {t.worlds.map((w) => (
          <span key={w} className="chip">{w}</span>
        ))}
      </div>
    );
  return null;
}

export function FeatureCards({ cards, lang, social = false }: { cards: Card[]; lang: Lang; social?: boolean }) {
  const t = T[lang];
  return (
    <div className={s.grid}>
      {cards.map((c, i) => {
        const look = LOOK[c.bee] ?? { icon: "sparkles", shape: "cookie", tone: "plum" };
        const size = social ? "small" : i < 2 ? "big" : c.bee === "card-worlds" ? "wide" : "small";
        return (
          <article key={c.bee} className={s.card} data-size={size} data-tone={social || i < 2 ? look.tone : undefined}>
            <div className={s.tag}>
              <span className={s.badge} data-shape={look.shape} data-tone={look.tone}>
                <Glyph name={look.icon} size={24} />
              </span>
              {t.tags[c.bee]}
            </div>
            <div className={s.body}>
              <h3>{c.title}</h3>
              <p>{c.text}</p>
            </div>
            <Extra id={c.bee} lang={lang} />
          </article>
        );
      })}
    </div>
  );
}
