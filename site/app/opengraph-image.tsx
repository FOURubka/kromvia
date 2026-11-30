import { ImageResponse } from "next/og";
import { OG_SIZE } from "@/lib/og";

export const size = OG_SIZE;
export const contentType = "image/png";
export const alt = "Kromvia launcher home screen";

export default function Image() {
  return new ImageResponse(
    (
      <div style={{ width: "100%", height: "100%", display: "flex", background: "#0c0a10", color: "#ede6f3", fontFamily: "sans-serif" }}>
        <div style={{ display: "flex", flexDirection: "column", justifyContent: "space-between", width: 470, padding: "64px 0 64px 64px" }}>
          <div style={{ display: "flex", alignItems: "center", gap: 16, fontSize: 36, fontWeight: 700 }}>
            <img src="https://kromvia.com/logo-mark.svg" width={56} height={56} alt="" />
            Kromvia
          </div>
          <div style={{ display: "flex", flexDirection: "column", gap: 20 }}>
            <div style={{ display: "flex", fontSize: 54, fontWeight: 700, lineHeight: 1.05, letterSpacing: -1.5 }}>Minecraft launcher with a built-in client</div>
            <div style={{ display: "flex", fontSize: 26, color: "#c4bccf" }}>Any version and loader. Free for Windows, macOS and Linux.</div>
          </div>
        </div>
        <div style={{ display: "flex", alignItems: "center", flex: 1, paddingLeft: 40 }}>
          <img src="https://kromvia.com/og-launcher.png" width={1000} height={625} alt="" style={{ borderRadius: 28, marginRight: -320 }} />
        </div>
      </div>
    ),
    OG_SIZE,
  );
}
