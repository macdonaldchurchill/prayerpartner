import { cn } from "@/lib/cn";

type Scene = "pasture" | "morning" | "afternoon" | "night" | "sheep" | "praying" | "cross";

const SRC: Record<Scene, string> = {
  pasture: "./art/art_home_hero.webp",
  morning: "./art/art_home_hero.webp",
  afternoon: "./art/art_praying.webp",
  night: "./art/art_cross.webp",
  sheep: "./art/art_journey_sheep.webp",
  praying: "./art/art_praying.webp",
  cross: "./art/art_cross.webp",
};

export function ArtSlot({
  id,
  scene = "pasture",
  className,
}: {
  id: string;
  scene?: Scene;
  className?: string;
}) {
  return (
    <div data-art-slot={id} className={cn("relative overflow-hidden bg-sun", className)} role="img" aria-label="Pastoral illustration">
      <img src={SRC[scene]} alt="" className="art-drift h-full w-full object-cover object-top" />
    </div>
  );
}
