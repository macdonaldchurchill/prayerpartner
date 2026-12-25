/** The painted pictures. Every scene in the app is built from these layers. */
const NAMES = [
  "sheep-open", "sheep-happy", "sheep-sleep", "sheep-water", "sheep-rest", "sheep-rest-water", "meadow-sky", "meadow-land", "night-sky", "night-land",
  "rain-sky", "rain-land", "splash-sky", "splash-land", "shepherd", "held-wool", "bigcloud",
  "raincloud", "morning",
  "afternoon", "afternoon-fig", "night", "night-fig", "scripture", "scripture-fig", "praise", "praise-fig", "listen", "listen-fig",
  "journey", "journey-fig", "journey-sheep",
] as const;
export type ArtName = (typeof NAMES)[number];

const loaded = new Map<ArtName, HTMLImageElement>();
const pending = new Map<ArtName, Promise<HTMLImageElement>>();

export const artUrl = (name: ArtName) => `./art/${name}.webp`;
export const artUrls = () => NAMES.map((n) => new URL(artUrl(n), location.href).href);

export function loadArt(names: ArtName[]) {
  return Promise.all(
    names.map((name) => {
      let p = pending.get(name);
      if (!p) {
        p = new Promise((done, fail) => {
          const img = new Image();
          img.onload = () => {
            loaded.set(name, img);
            done(img);
          };
          img.onerror = () => {
            pending.delete(name);
            fail(new Error(name));
          };
          img.src = artUrl(name);
        });
        pending.set(name, p);
      }
      return p;
    }),
  );
}

export const art = (name: ArtName) => loaded.get(name);
export const SHEEP_ART: ArtName[] = ["sheep-open", "sheep-happy", "sheep-sleep", "sheep-water"];
