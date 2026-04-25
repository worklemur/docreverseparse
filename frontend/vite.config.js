import react from "@vitejs/plugin-react";
import { defineConfig } from "vite";
export default defineConfig({
    plugins: [react()],
    server: {
        port: 5173,
        proxy: {
            "/api": "http://localhost:8080",
            "/swagger-ui": "http://localhost:8080",
            "/v3": "http://localhost:8080",
            "/h2-console": "http://localhost:8080"
        }
    }
});
