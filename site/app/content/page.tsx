import type { Metadata } from "next";
import Link from "next/link";
import { Glyph } from "@/components/Glyph";
import list from "../list.module.css";
import s from "./content.module.css";

const KINDS = [
  { id: "mod", label: "Mods" },
  { id: "modpack", label: "Modpacks" },
  { id: "resourcepack", label: "Resource packs" },
  { id: "shader", label: "Shaders" },
  { id: "datapack", label: "Datapacks" },
] as const;
type Kind = (typeof KINDS)[number]["id"];

const SORTS = [
  { id: "relevance", label: "Relevance" },
  { id: "downloads", label: "Downloads" },
  { id: "follows", label: "Followers" },
  { id: "newest", label: "Newest" },
  { id: "updated", label: "Updated" },
] as const;
type Sort = (typeof SORTS)[number]["id"];

const PER_PAGE = 20;

type Hit = { project_id: string; slug: string; title: string; description: string; icon_url: string | null; downloads: number; author: string; project_type: string };

export const metadata: Metadata = {
  title: "Mods, modpacks and shaders",
  description: "Search Modrinth for mods, modpacks, resource packs, shaders and datapacks, and install them straight into Kromvia.",
};

async function search(kind: Kind, q: string, sort: Sort, page: number) {
  const params = new URLSearchParams({
    query: q,
    facets: JSON.stringify([[`project_type:${kind}`]]),
    index: sort,
    offset: String(page * PER_PAGE),
    limit: String(PER_PAGE),
  });
  try {
    const r = await fetch(`https://api.modrinth.com/v2/search?${params}`, { headers: { "User-Agent": "kromvia.com" }, next: { revalidate: 600 } });
    if (!r.ok) return null;
    return (await r.json()) as { hits: Hit[]; total_hits: number };
  } catch {
    return null;
  }
}

function count(n: number) {
  if (n >= 1e6) return `${(n / 1e6).toFixed(1)}M`;
  if (n >= 1e3) return `${Math.round(n / 1e3)}K`;
  return String(n);
}

export default async function ContentPage({ searchParams }: PageProps<"/content">) {
  const sp = await searchParams;
  const str = (v: unknown) => (typeof v === "string" ? v : "");
  const kind = KINDS.find((k) => k.id === sp.type)?.id ?? "mod";
  const q = str(sp.q).trim().slice(0, 60);
  const sort = SORTS.find((x) => x.id === sp.sort)?.id ?? (q ? "relevance" : "downloads");
  const page = Math.max(0, Math.min(50, Number(str(sp.page)) || 0));
  const res = await search(kind, q, sort, page);
  const href = (o: { type?: Kind; page?: number }) => {
    const p = new URLSearchParams();
    const t = o.type ?? kind;
    if (t !== "mod") p.set("type", t);
    if (q && !o.type) p.set("q", q);
    if (sort !== (q ? "relevance" : "downloads") && !o.type) p.set("sort", sort);
    if (o.page) p.set("page", String(o.page));
    const qs = p.toString();
    return qs ? `/content?${qs}` : "/content";
  };
  const pages = res ? Math.ceil(Math.min(res.total_hits, 1000) / PER_PAGE) : 0;

  return (
    <div className="wrap">
      <header className="page-head">
        <h1>Mods, modpacks and shaders</h1>
        <p>
          Everything here comes from Modrinth. Press Install and Kromvia opens on that project, so you can pick the version and the instance. A modpack becomes a new
          instance.
        </p>
      </header>

      <nav className={s.kinds} aria-label="Content type">
        {KINDS.map((k) => (
          <Link key={k.id} href={href({ type: k.id })} className={k.id === kind ? "chip on" : "chip"} aria-current={k.id === kind ? "page" : undefined}>
            {k.label}
          </Link>
        ))}
      </nav>

      <form className={list.form} action="/content" role="search">
        {kind !== "mod" && <input type="hidden" name="type" value={kind} />}
        <input className="field" name="q" defaultValue={q} placeholder={`Search ${KINDS.find((k) => k.id === kind)!.label.toLowerCase()}`} maxLength={60} autoComplete="off" />
        <select className={`field ${s.sort}`} name="sort" defaultValue={sort} aria-label="Sort by">
          {SORTS.map((x) => (
            <option key={x.id} value={x.id}>
              {x.label}
            </option>
          ))}
        </select>
        <button className="btn" type="submit">
          Search
        </button>
      </form>

      {res === null ? (
        <p className="muted">Modrinth isn&apos;t answering right now. Try again in a minute.</p>
      ) : res.hits.length === 0 ? (
        <p className="muted">Nothing on Modrinth matches that.</p>
      ) : (
        <ul className={list.list}>
          {res.hits.map((h) => (
            <li key={h.project_id} className={`block ${s.row}`}>
              {h.icon_url ? <img className={s.icon} src={h.icon_url} alt="" loading="lazy" decoding="async" /> : <span className={s.icon} />}
              <div className={s.main}>
                <a className={s.title} href={`https://modrinth.com/${h.project_type}/${h.slug}`} target="_blank" rel="noopener noreferrer">
                  {h.title}
                </a>
                <div className={list.meta}>
                  by {h.author} · {count(h.downloads)} downloads
                </div>
                <p className={s.desc}>{h.description}</p>
              </div>
              <a className="btn" href={`kromvia://content/${kind}/${h.project_id}`}>
                <Glyph name="download" size={18} /> Install
              </a>
            </li>
          ))}
        </ul>
      )}

      {res && res.hits.length > 0 && (
        <p className={`dim ${s.hint}`}>
          Install does nothing? You need Kromvia 0.1.26 or newer. <Link href="/download">Download Kromvia</Link>
        </p>
      )}

      {pages > 1 && (
        <nav className={list.pager}>
          {page > 0 && (
            <Link className="btn ghost" href={href({ page: page - 1 })}>
              Back
            </Link>
          )}
          {page + 1 < pages && (
            <Link className="btn ghost" href={href({ page: page + 1 })}>
              More
            </Link>
          )}
        </nav>
      )}
    </div>
  );
}
