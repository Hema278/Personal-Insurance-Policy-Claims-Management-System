import { defineConfig, loadEnv } from "vite";
import react from "@vitejs/plugin-react";

export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), "");
  const documentTarget = env.VITE_DOCUMENT_API_TARGET || "http://localhost:8086";
  const authTarget = env.VITE_AUTH_API_TARGET || "http://localhost:8082";

  const proxyConfig = {
    "/auth-api": {
      target: authTarget,
      changeOrigin: true,
      rewrite: (path) => path.replace(/^\/auth-api/, "")
    },
    "/policy-api": {
      target: env.VITE_POLICY_API_TARGET || "http://localhost:8084",
      changeOrigin: true,
      rewrite: (path) => path.replace(/^\/policy-api/, "")
    },
    "/claims-api": {
      target: env.VITE_CLAIMS_API_TARGET || "http://localhost:8083",
      changeOrigin: true,
      rewrite: (path) => path.replace(/^\/claims-api/, "")
    },
    "/payout-api": {
      target: env.VITE_PAYOUT_API_TARGET || "http://localhost:8085",
      changeOrigin: true,
      rewrite: (path) => path.replace(/^\/payout-api/, "")
    },
    "/document-api": {
      target: documentTarget,
      changeOrigin: true,
      rewrite: (path) => path.replace(/^\/document-api/, "")
    }
  };

  return {
    plugins: [react()],
    server: {
      port: 5173,
      proxy: proxyConfig
    }
  };
});
