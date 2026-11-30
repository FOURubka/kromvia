import type { Metadata } from "next";
import { Dashboard } from "./Dashboard";

export const metadata: Metadata = { title: "Stats", robots: { index: false, follow: false } };

export default function StatsPage() {
  return <Dashboard />;
}
