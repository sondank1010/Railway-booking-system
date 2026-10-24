import type { NextConfig } from "next";

const nextConfig: NextConfig = {
  // Keep the integration test server separate from a developer's running app.
  distDir: process.env.RAILGO_AUTH_TEST === '1' ? '.next/auth-tests' : '.next',
  /* config options here */
  cacheComponents: true,
  partialPrefetching: true,
  turbopack: {
    rules: {
      "*.css": {
        loaders: ["@tailwindcss/turbopack"],
        as: "*.css",
      },
    },
  },
};

export default nextConfig;
