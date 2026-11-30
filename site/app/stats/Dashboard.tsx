"use client";

import { useCallback, useEffect, useState } from "react";
import s from "./stats.module.css";

const API = "https://api.kromvia.com/a/stats";
const KEY = "kromvia.statsKey";
const RANGES = [7, 30, 90, 180];

type Top = { k: string; n: number; u: number };
type Daily = { d: string; n: number };
type Report = {
  days: number;
  from: string;
  totals: { views: number; visitors: number };
  daily: { d: string; views: number; visitors: number }[];
  pages: Top[];
  refs: Top[];
  countries: Top[];
  devices: Top[];
  counters: { d: string; key: string; n: number }[];
  accounts: number;
  signups: Daily[];
  crashes: Daily[];
  online: number;
};

const fmt = new Intl.NumberFormat("en-US");
const sum = (xs: { n: number }[]) => xs.reduce((a, x) => a + x.n, 0);

function dayList(from: string, days: number) {
  const out: string[] = [];
  const start = Date.parse(from + "T00:00:00Z");
  for (let i = 0; i <= days; i++) out.push(new Date(start + i * 86400000).toISOString().slice(0, 10));
  return out;
}

function Bars({ days, values, label }: { days: string[]; values: Map<string, number>; label: string }) {
  const max = Math.max(1, ...values.values());
  return (
    <figure className={s.chart}>
      <figcaption className={s.cap}>{label}</figcaption>
      <div className={s.bars} style={{ gridTemplateColumns: `repeat(${days.length}, 1fr)` }}>
        {days.map((d) => {
          const v = values.get(d) ?? 0;
          return (
            <div key={d} className={s.bar} title={`${d}: ${fmt.format(v)}`}>
              <i style={{ height: `${(v / max) * 100}%` }} />
            </div>
          );
        })}
      </div>
      <div className={s.axis}>
        <span>{days[0]?.slice(5)}</span>
        <span>max {fmt.format(max)}</span>
        <span>{days.at(-1)?.slice(5)}</span>
      </div>
    </figure>
  );
}

function List({ title, rows, uniq = true }: { title: string; rows: Top[]; uniq?: boolean }) {
  const max = Math.max(1, ...rows.map((r) => r.n));
  return (
    <section className={s.panel}>
      <h2 className={s.h}>{title}</h2>
      {rows.length === 0 ? (
        <p className="dim">Nothing yet</p>
      ) : (
        <ol className={s.list}>
          {rows.map((r) => (
            <li key={r.k} style={{ "--w": `${(r.n / max) * 100}%` } as React.CSSProperties}>
              <span className={s.k}>{r.k}</span>
              <span className={s.n}>
                {fmt.format(r.n)}
                {uniq && <small> · {fmt.format(r.u)}</small>}
              </span>
            </li>
          ))}
        </ol>
      )}
    </section>
  );
}

export function Dashboard() {
  const [key, setKey] = useState<string | null>(null);
  const [draft, setDraft] = useState("");
  const [days, setDays] = useState(30);
  const [data, setData] = useState<Report | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => setKey(localStorage.getItem(KEY)), []);

  const load = useCallback(async () => {
    if (!key) return;
    setError(null);
    try {
      const r = await fetch(`${API}?days=${days}`, { headers: { authorization: `Bearer ${key}` } });
      if (r.status === 401) {
        localStorage.removeItem(KEY);
        setKey(null);
        setError("Wrong key");
        return;
      }
      if (!r.ok) throw new Error(String(r.status));
      setData(await r.json());
    } catch (e) {
      setError(`Could not load (${(e as Error).message})`);
    }
  }, [key, days]);

  useEffect(() => {
    load();
  }, [load]);

  if (!key)
    return (
      <div className={`wrap ${s.page}`}>
        <form
          className={s.login}
          onSubmit={(e) => {
            e.preventDefault();
            localStorage.setItem(KEY, draft.trim());
            setKey(draft.trim());
          }}
        >
          <h1>Stats</h1>
          <input className="field" type="password" placeholder="Key" value={draft} onChange={(e) => setDraft(e.target.value)} autoFocus />
          <button className="btn" disabled={!draft.trim()}>Open</button>
          {error && <p className={s.err}>{error}</p>}
        </form>
      </div>
    );

  const range = data ? dayList(data.from, data.days) : [];
  const views = new Map(data?.daily.map((d) => [d.d, d.views]));
  const visitors = new Map(data?.daily.map((d) => [d.d, d.visitors]));
  const signups = new Map(data?.signups.map((d) => [d.d, d.n]));
  const crashes = new Map(data?.crashes.map((d) => [d.d, d.n]));
  const group = (prefix: string): Top[] => {
    const m = new Map<string, number>();
    for (const c of data?.counters ?? []) if (c.key.startsWith(prefix)) m.set(c.key.slice(prefix.length), (m.get(c.key.slice(prefix.length)) ?? 0) + c.n);
    return [...m].map(([k, n]) => ({ k, n, u: 0 })).sort((a, b) => b.n - a.n);
  };
  const dl = group("dl:");
  const dlDaily = new Map<string, number>();
  for (const c of data?.counters ?? []) if (c.key.startsWith("dl:")) dlDaily.set(c.d, (dlDaily.get(c.d) ?? 0) + c.n);

  return (
    <div className={`wrap ${s.page}`}>
      <header className={s.top}>
        <h1>Stats</h1>
        <div className={s.range} role="group">
          {RANGES.map((r) => (
            <button key={r} type="button" className={`chip${r === days ? " on" : ""}`} onClick={() => setDays(r)}>
              {r} days
            </button>
          ))}
          <button type="button" className="chip" onClick={load}>Refresh</button>
          <button
            type="button"
            className="chip"
            onClick={() => {
              localStorage.removeItem(KEY);
              setKey(null);
              setData(null);
            }}
          >
            Sign out
          </button>
        </div>
      </header>
      {error && <p className={s.err}>{error}</p>}
      {data && (
        <>
          <dl className={s.kpis}>
            <div><dt>Views</dt><dd>{fmt.format(data.totals.views)}</dd></div>
            <div><dt>Visitors</dt><dd>{fmt.format(data.totals.visitors)}</dd></div>
            <div><dt>Downloads</dt><dd>{fmt.format(sum(dl))}</dd></div>
            <div><dt>New accounts</dt><dd>{fmt.format(sum(data.signups))}</dd></div>
            <div><dt>Total accounts</dt><dd>{fmt.format(data.accounts)}</dd></div>
            <div><dt>Online (5 min)</dt><dd>{fmt.format(data.online)}</dd></div>
            <div><dt>Crashes</dt><dd>{fmt.format(sum(data.crashes))}</dd></div>
          </dl>
          <p className={s.note}>Visits only count people who pressed Allow in the banner. Downloads, accounts and crashes count everyone.</p>
          <div className={s.charts}>
            <Bars days={range} values={views} label="Views per day" />
            <Bars days={range} values={visitors} label="Visitors per day" />
            <Bars days={range} values={dlDaily} label="Downloads per day" />
            <Bars days={range} values={signups} label="Sign-ups per day" />
            <Bars days={range} values={crashes} label="Crashes per day" />
          </div>
          <div className={s.grid}>
            <List title="Pages (views · people)" rows={data.pages} />
            <List title="Referrers" rows={data.refs} />
            <List title="Countries" rows={data.countries} />
            <List title="Devices" rows={data.devices} />
            <List title="Downloads by platform" rows={dl} uniq={false} />
            <List title="Update checks by version" rows={group("update:")} uniq={false} />
          </div>
        </>
      )}
    </div>
  );
}
