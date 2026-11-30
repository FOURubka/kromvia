const DAY_MS = 24 * 60 * 60 * 1000;
export const HIT_DAYS = 180;
const BOT = /bot|crawl|spider|slurp|headless|lighthouse|preview|facebookexternalhit|curl|wget|python|node-fetch/i;
const VID = /^[A-Za-z0-9_-]{8,32}$/;

const day = (ts: number) => new Date(ts).toISOString().slice(0, 10);

export function bump(db: D1Database, key: string, now = Date.now()) {
  return db.prepare("INSERT INTO counters (day, key, n) VALUES (?, ?, 1) ON CONFLICT (day, key) DO UPDATE SET n = n + 1").bind(day(now), key.slice(0, 64)).run();
}

export async function hit(db: D1Database, req: Request, body: Record<string, unknown>, now = Date.now()) {
  const ua = req.headers.get("user-agent") ?? "";
  if (!ua || BOT.test(ua)) return;
  const path = typeof body.p === "string" && body.p.startsWith("/") ? body.p.split(/[?#]/)[0].slice(0, 200) : null;
  const vid = typeof body.v === "string" && VID.test(body.v) ? body.v : null;
  if (!path || !vid) return;
  let ref: string | null = null;
  if (typeof body.r === "string") {
    try {
      const host = new URL(body.r).hostname.replace(/^www\./, "");
      if (host && host !== "kromvia.com") ref = host.slice(0, 100);
    } catch {}
  }
  const country = (req as { cf?: { country?: string } }).cf?.country ?? req.headers.get("cf-ipcountry");
  const device = /Mobi|Android|iPhone|iPad/.test(ua) ? "mobile" : "desktop";
  const lang = typeof body.l === "string" ? body.l.slice(0, 8) : null;
  const stmts = [db.prepare("INSERT INTO site_hits (ts, path, ref, vid, country, device, lang) VALUES (?, ?, ?, ?, ?, ?, ?)").bind(now, path, ref, vid, country, device, lang)];
  if (Math.random() < 0.02) stmts.push(db.prepare("DELETE FROM site_hits WHERE ts < ?").bind(now - HIT_DAYS * DAY_MS));
  await db.batch(stmts);
}

export async function report(db: D1Database, days: number, now = Date.now()) {
  const since = now - days * DAY_MS;
  const sinceDay = day(since);
  const all = async <T>(sql: string, ...args: unknown[]) => (await db.prepare(sql).bind(...args).all<T>()).results;
  const top = (col: string) => all<{ k: string; n: number; u: number }>(
    `SELECT ${col} AS k, COUNT(*) AS n, COUNT(DISTINCT vid) AS u FROM site_hits WHERE ts >= ? AND ${col} IS NOT NULL GROUP BY k ORDER BY n DESC LIMIT 15`, since,
  );
  const [totals, daily, pages, refs, countries, devices, counters, accounts, signups, crashes, online] = await Promise.all([
    db.prepare("SELECT COUNT(*) AS views, COUNT(DISTINCT vid) AS visitors FROM site_hits WHERE ts >= ?").bind(since).first<{ views: number; visitors: number }>(),
    all<{ d: string; views: number; visitors: number }>(
      "SELECT strftime('%Y-%m-%d', ts / 1000, 'unixepoch') AS d, COUNT(*) AS views, COUNT(DISTINCT vid) AS visitors FROM site_hits WHERE ts >= ? GROUP BY d ORDER BY d", since,
    ),
    top("path"),
    top("ref"),
    top("country"),
    top("device"),
    all<{ d: string; key: string; n: number }>("SELECT day AS d, key, n FROM counters WHERE day >= ? ORDER BY day", sinceDay),
    db.prepare("SELECT COUNT(*) AS n FROM accounts").first<number>("n"),
    all<{ d: string; n: number }>("SELECT strftime('%Y-%m-%d', created / 1000, 'unixepoch') AS d, COUNT(*) AS n FROM accounts WHERE created >= ? GROUP BY d ORDER BY d", since),
    all<{ d: string; n: number }>("SELECT strftime('%Y-%m-%d', created / 1000, 'unixepoch') AS d, COUNT(*) AS n FROM crashes WHERE created >= ? GROUP BY d ORDER BY d", since),
    db.prepare("SELECT COUNT(*) AS n FROM accounts WHERE seen >= ?").bind(now - 5 * 60_000).first<number>("n"),
  ]);
  return { days, from: sinceDay, totals, daily, pages, refs, countries, devices, counters, accounts, signups, crashes, online };
}
