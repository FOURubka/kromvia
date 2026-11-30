import { expect, test } from "bun:test";
import app from "../src/index";
import { testDb } from "./d1";

const UA = "Mozilla/5.0 (X11; Linux x86_64) Firefox/140.0";

function env(extra: Record<string, unknown> = {}) {
  return { DB: testDb(), LIMIT: { limit: async () => ({ success: true }) }, STATS_KEY: "secret-key-123", ...extra } as any;
}

const send = (e: unknown, body: unknown, ua = UA) =>
  app.fetch(new Request("https://api.test/a/hit", { method: "POST", headers: { "user-agent": ua, "cf-ipcountry": "UA" }, body: JSON.stringify(body) }), e);

const stats = (e: unknown, key?: string) =>
  app.fetch(new Request("https://api.test/a/stats?days=7", { headers: key ? { authorization: `Bearer ${key}` } : {} }), e);

test("stores consented hits and reports them", async () => {
  const e = env();
  expect((await send(e, { p: "/download?x=1", v: "abcdefgh12", r: "https://www.google.com/search", l: "uk" })).status).toBe(204);
  await send(e, { p: "/", v: "abcdefgh12", r: "https://kromvia.com/" });
  await send(e, { p: "/", v: "zzzzzzzz99" });
  await send(e, { p: "/", v: "botbotbot1" }, "Googlebot/2.1");
  await send(e, { p: "/", v: "bad id!" });
  const r = await stats(e, "secret-key-123");
  expect(r.status).toBe(200);
  const j: any = await r.json();
  expect(j.totals).toEqual({ views: 3, visitors: 2 });
  expect(j.pages[0]).toEqual({ k: "/", n: 2, u: 2 });
  expect(j.refs).toEqual([{ k: "google.com", n: 1, u: 1 }]);
  expect(j.countries[0].k).toBe("UA");
});

test("stats need the key", async () => {
  const e = env();
  expect((await stats(e)).status).toBe(401);
  expect((await stats(e, "secret-key-124")).status).toBe(401);
  expect((await stats(env({ STATS_KEY: undefined }), "x")).status).toBe(401);
});
