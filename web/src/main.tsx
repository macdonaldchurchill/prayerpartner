import { StrictMode } from "react";
import { createRoot } from "react-dom/client";
import { createHashHistory, createRouter, RouterProvider } from "@tanstack/react-router";
import { artUrls } from "./lib/art";
import { startLayout } from "./lib/layout";
import { native } from "./lib/native";
import { routeTree } from "./routeTree.gen";
import "./styles.css";

// Hash addresses (#/session) never need a server, so refresh works on GitHub Pages.
const router = createRouter({ routeTree, history: createHashHistory() });

declare module "@tanstack/react-router" {
  interface Register {
    router: typeof router;
  }
}

startLayout();

createRoot(document.getElementById("root")!).render(
  <StrictMode>
    <RouterProvider router={router} />
  </StrictMode>,
);

if (import.meta.env.PROD && !native && "serviceWorker" in navigator) {
  void navigator.serviceWorker
    .register("./sw.js")
    .then(() => navigator.serviceWorker.ready)
    .then((reg) => {
      const loaded = performance.getEntriesByType("resource").map((r) => r.name).filter((u) => u.startsWith(location.origin));
      reg.active?.postMessage({ type: "keep", urls: [...new Set([...loaded, ...artUrls()])] });
    })
    .catch(() => undefined);
}
