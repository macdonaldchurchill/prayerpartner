import { loadArt, SHEEP_ART } from "@/lib/art";
import { drawCloud, drawSheep, GROUND, WATER } from "@/lib/sheep-art";
import { native, SITE } from "@/lib/native";
import { layer } from "@/lib/stage";

/** Makes a square picture of today's sheep. It never includes the prayer request. */
export async function shareSheep(o: { sheep: string; percent: number; title: string }) {
  await Promise.all([document.fonts.ready, loadArt([...SHEEP_ART, "bigcloud", "raincloud", "rain-sky", "rain-land", "meadow-sky", "meadow-land"])]);
  const c = document.createElement("canvas");
  c.width = c.height = 1080;
  const x = c.getContext("2d")!;
  const full = o.percent >= 100;
  const p = { s: 1, x: 0, y: -560 };
  layer(x, full ? "rain-sky" : "meadow-sky", p);
  layer(x, full ? "rain-land" : "meadow-land", p);
  x.save();
  x.translate(540, 985);
  x.scale(1.75, 1.75);
  x.translate(-200, -GROUND);
  if (full) {
    drawCloud(x, { x: 190, y: 30, width: 330, wet: 0.8 });
    x.strokeStyle = WATER.drop;
    x.lineWidth = 2.6;
    x.lineCap = "round";
    for (let i = 0; i < 60; i++) {
      const px = -100 + ((i * 67) % 600);
      const py = -60 + ((i * 97) % 480);
      x.beginPath();
      x.moveTo(px, py);
      x.lineTo(px, py + 15);
      x.stroke();
    }
  }
  drawSheep(x, { level: o.percent / 100, t: 1, sheep: o.sheep, eyes: "happy" });
  x.restore();
  const g = x.createLinearGradient(0, 0, 0, 230);
  g.addColorStop(0, "rgba(1,44,111,0.85)");
  g.addColorStop(1, "rgba(1,44,111,0)");
  x.fillStyle = g;
  x.fillRect(0, 0, 1080, 230);
  x.textAlign = "center";
  x.fillStyle = "#fff";
  x.font = "500 58px Poppins";
  x.fillText(o.title, 540, 98);
  x.font = "400 32px Poppins";
  x.fillText("Prayer Partner", 540, 150);
  if (native) return native.sharePicture(c.toDataURL("image/png").split(",")[1], `Pray with me on Prayer Partner. ${SITE}`);
  const blob = await new Promise<Blob | null>((done) => c.toBlob(done, "image/png"));
  if (!blob) return;
  const file = new File([blob], "my-sheep.png", { type: "image/png" });
  try {
    if (navigator.canShare?.({ files: [file] })) {
      await navigator.share({ files: [file], text: `Pray with me on Prayer Partner. ${SITE}` });
      return;
    }
  } catch (err) {
    if ((err as Error).name === "AbortError") return;
  }
  const a = document.createElement("a");
  a.href = URL.createObjectURL(blob);
  a.download = "my-sheep.png";
  a.click();
  setTimeout(() => URL.revokeObjectURL(a.href), 1000);
}
