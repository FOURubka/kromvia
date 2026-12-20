import { ImageResponse } from "next/og";
import { player } from "@/lib/api";

const SIZE = { width: 800, height: 240 };

export async function GET(_: Request, { params }: { params: Promise<{ name: string }> }) {
  const p = await player((await params).name);
  if (!p) return new Response("no such player", { status: 404 });
  const who = p.verified && p.mc_uuid ? p.mc_uuid : p.name;
  const hours = Math.round(p.stats?.hours ?? 0);
  const g = p.stats?.game;
  const facts = [`♥ ${p.likes}`, `${hours} h played`, ...(g && g.kills + g.deaths > 0 ? [`${g.kills} kills`] : [])];
  return new ImageResponse(
    (
      <div style={{ width: "100%", height: "100%", display: "flex", alignItems: "center", gap: 32, padding: "0 40px", background: "#0C0A10", color: "#f3f1fa", fontFamily: "sans-serif" }}>
        <img src={`https://mc-heads.net/avatar/${who}/160`} width={160} height={160} alt="" style={{ borderRadius: 28 }} />
        <div style={{ display: "flex", flexDirection: "column", gap: 14, flex: 1 }}>
          <div style={{ display: "flex", alignItems: "center", gap: 14 }}>
            {p.clan && <div style={{ display: "flex", fontSize: 30, color: "#CFB5FF", fontWeight: 700 }}>[{p.clan.tag}]</div>}
            <div style={{ display: "flex", fontSize: p.name.length > 12 ? 44 : 54, fontWeight: 800 }}>{p.name}</div>
            {p.verified && <div style={{ display: "flex", padding: "4px 12px", borderRadius: 999, background: "#2E2541", color: "#CFB5FF", fontSize: 18 }}>Verified</div>}
          </div>
          <div style={{ display: "flex", gap: 20, fontSize: 24, color: "#c3bdd6" }}>
            {facts.map((f) => (
              <div key={f} style={{ display: "flex" }}>
                {f}
              </div>
            ))}
          </div>
          <div style={{ display: "flex", alignItems: "center", gap: 10, fontSize: 20, color: "#8d86a0" }}>
            <img src="https://kromvia.com/logo-mark.svg" width={24} height={24} alt="" />
            kromvia.com/u/{p.name}
          </div>
        </div>
      </div>
    ),
    { ...SIZE, headers: { "cache-control": "public, max-age=3600" } },
  );
}
