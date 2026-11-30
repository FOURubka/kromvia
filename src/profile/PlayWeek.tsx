import { useEffect, useState } from "react";
import { invoke } from "@tauri-apps/api/core";
import { language, useI18n } from "../i18n";
import { formatDuration } from "../lib/launcher";

type Row = { id: string; name: string; stats: { days?: Record<string, number>; servers?: Record<string, number> } };

const dayKey = (d: Date) => d.toISOString().slice(0, 10);

export function PlayWeek() {
  const { t } = useI18n();
  const [rows, setRows] = useState<Row[] | null>(null);
  useEffect(() => {
    invoke<Row[]>("play_stats").then(setRows, () => setRows([]));
  }, []);
  if (!rows) return null;

  const days = Array.from({ length: 7 }, (_, i) => new Date(Date.now() - (6 - i) * 86_400_000));
  const perDay = days.map((d) => rows.reduce((sum, r) => sum + (r.stats.days?.[dayKey(d)] ?? 0), 0));
  const week = perDay.reduce((a, b) => a + b, 0);
  const max = Math.max(1, ...perDay);
  const weekKeys = new Set(days.map(dayKey));
  const builds = rows
    .map((r) => ({ name: r.name, s: Object.entries(r.stats.days ?? {}).reduce((a, [d, s]) => a + (weekKeys.has(d) ? s : 0), 0) }))
    .filter((b) => b.s > 0)
    .sort((a, b) => b.s - a.s)
    .slice(0, 5);
  const servers = Object.entries(
    rows.reduce<Record<string, number>>((m, r) => {
      for (const [h, s] of Object.entries(r.stats.servers ?? {})) m[h] = (m[h] ?? 0) + s;
      return m;
    }, {}),
  )
    .sort((a, b) => b[1] - a[1])
    .slice(0, 5);
  const weekday = new Intl.DateTimeFormat(language, { weekday: "short" });

  return (
    <section className="card play-week">
      <div className="library-head">
        <h2>{t("stats.week")}</h2>
        <span className="muted">{formatDuration(week)}</span>
      </div>
      <div className="play-week-bars" role="img" aria-label={t("stats.week")}>
        {days.map((d, i) => (
          <div key={dayKey(d)} className="play-week-day" title={`${weekday.format(d)}: ${formatDuration(perDay[i])}`}>
            <i style={{ height: `${(perDay[i] / max) * 100}%` }} data-today={i === 6 || undefined} />
            <span>{weekday.format(d)}</span>
          </div>
        ))}
      </div>
      <div className="play-week-lists">
        <div>
          <h3>{t("stats.builds")}</h3>
          {builds.length === 0 ? <p className="muted small">{t("profile.noPlay")}</p> : builds.map((b) => (
            <div key={b.name} className="play-week-row"><span>{b.name}</span><span className="muted">{formatDuration(b.s)}</span></div>
          ))}
        </div>
        <div>
          <h3>{t("stats.servers")}</h3>
          {servers.length === 0 ? <p className="muted small">{t("stats.noServers")}</p> : servers.map(([h, s]) => (
            <div key={h} className="play-week-row"><span>{h}</span><span className="muted">{formatDuration(s)}</span></div>
          ))}
        </div>
      </div>
    </section>
  );
}
