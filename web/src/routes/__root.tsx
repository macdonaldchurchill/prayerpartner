import { createRootRoute, Outlet } from "@tanstack/react-router";
import { Frame } from "@/components/frame";

export const Route = createRootRoute({
  component: () => (
    <Frame>
      <Outlet />
    </Frame>
  ),
});
