import type { Metadata, Viewport } from "next";
import { Manrope, Unbounded } from "next/font/google";
import localFont from "next/font/local";
import { Header } from "@/components/Header";
import { Footer } from "@/components/Footer";
import { Consent } from "@/components/Consent";
import { getLang } from "@/lib/i18n";
import "./globals.css";

const flex = localFont({ src: "./fonts/GoogleSansFlex.woff2", variable: "--font-flex", weight: "100 1000", display: "swap" });
const cyr = localFont({ src: "./fonts/GoogleSans-Cyrillic.woff2", variable: "--font-cyr", weight: "400 700", display: "swap" });
const nameSans = Manrope({ variable: "--font-name", subsets: ["latin", "cyrillic"] });
const nameDisplay = Unbounded({ variable: "--font-name-display", subsets: ["latin", "cyrillic"], weight: ["500", "600", "700"] });

const META = {
  en: {
    title: "Kromvia: Minecraft launcher with a built-in client",
    description: "A Minecraft launcher for any version and loader, with a built-in PvP and HUD client, cosmetics, Rooms and friends.",
  },
  uk: {
    title: "Kromvia: лаунчер Minecraft з вбудованим клієнтом",
    description: "Лаунчер Minecraft для будь-якої версії й лоадера з вбудованим PvP- і HUD-клієнтом, косметикою, Кімнатами й друзями.",
  },
};

export async function generateMetadata(): Promise<Metadata> {
  const m = META[await getLang()];
  return {
    metadataBase: new URL("https://kromvia.com"),
    title: { default: m.title, template: "%s · Kromvia" },
    description: m.description,
    alternates: { canonical: "./" },
    icons: { icon: "/logo.svg" },
    openGraph: { siteName: "Kromvia", type: "website" },
    twitter: { card: "summary_large_image" },
  };
}

export const viewport: Viewport = { themeColor: "#06050b", colorScheme: "dark" };

export default async function RootLayout({ children }: LayoutProps<"/">) {
  const lang = await getLang();
  return (
    <html lang={lang} className={`${flex.variable} ${cyr.variable} ${nameSans.variable} ${nameDisplay.variable}`}>
      <head>
        <link rel="discord:component-embed" type="application/json" href="https://kromvia.com/discord-embed.json" />
      </head>
      <body>
        <Header lang={lang} />
        <main>{children}</main>
        <Footer lang={lang} />
        <Consent lang={lang} />
      </body>
    </html>
  );
}
