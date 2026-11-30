import type { NextConfig } from "next";

const nextConfig: NextConfig = {
  images: { unoptimized: true },
  agentRules: false,
  redirects: async () => [
    { source: "/:path*", has: [{ type: "host", value: "www.kromvia.com" }], destination: "https://kromvia.com/:path*", permanent: true },
    { source: "/features/ghosts", destination: "/features", permanent: true },
    { source: "/roadmap", destination: "/", permanent: true },
  ],
};

export default nextConfig;

import("@opennextjs/cloudflare").then((m) => m.initOpenNextCloudflareForDev());
