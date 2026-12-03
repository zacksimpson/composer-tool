import { defineConfig } from "vite";
import { viteSingleFile } from "vite-plugin-singlefile";

// the tool can only ship HTML assets, so the script is inlined
export default defineConfig({
  plugins: [viteSingleFile()],
  build: {
    outDir: "../tool/src/main/assets",
    emptyOutDir: true,
    rollupOptions: { input: "editor.html" },
  },
});
