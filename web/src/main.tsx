import { StrictMode } from "react";
import { createRoot } from "react-dom/client";
import { createHashHistory, createRouter, RouterProvider } from "@tanstack/react-router";
import { routeTree } from "./routeTree.gen";
import "./styles.css";

// Hash addresses (#/session) never need a server, so refresh works on GitHub Pages.
const router = createRouter({ routeTree, history: createHashHistory() });

declare module "@tanstack/react-router" {
  interface Register {
    router: typeof router;
  }
}

createRoot(document.getElementById("root")!).render(
  <StrictMode>
    <RouterProvider router={router} />
  </StrictMode>,
);

if (import.meta.env.PROD && "serviceWorker" in navigator) {
  void navigator.serviceWorker
    .register("./sw.js")
    .then(() => navigator.serviceWorker.ready)
    .then((reg) => {
      const loaded = performance.getEntriesByType("resource").map((r) => r.name).filter((u) => u.startsWith(location.origin));
      const art = ["art_cross", "art_home_hero", "art_journey_sheep", "art_praying"].map((n) => new URL(`./art/${n}.webp`, location.href).href);
      reg.active?.postMessage({ type: "keep", urls: [...new Set([...loaded, ...art])] });
    })
    .catch(() => undefined);
}
