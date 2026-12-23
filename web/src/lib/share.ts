import { drawCloud, drawFlower, drawSheep, GROUND, WATER } from "@/lib/sheep-art";

/** Makes a square picture of today's sheep. It never includes the prayer request. */
export async function shareSheep(o: { sheep: string; percent: number; title: string }) {
  await document.fonts.ready;
  const c = document.createElement("canvas");
  c.width = c.height = 1080;
  const x = c.getContext("2d")!;
  x.fillStyle = "#faf2e9";
  x.fillRect(0, 0, 1080, 1080);
  x.textAlign = "center";
  x.fillStyle = "#171717";
  x.font = "500 64px Poppins";
  x.fillText(o.title, 540, 130);
  x.save();
  x.translate(150, 90);
  x.scale(1.95, 1.95);
  if (o.percent >= 100) {
    drawCloud(x, { x: 190, y: 98, scale: 0.72, wet: 1 });
    x.strokeStyle = WATER.main;
    x.lineWidth = 3;
    x.lineCap = "round";
    for (let i = 0; i < 34; i++) {
      const px = -40 + ((i * 67) % 480);
      const py = 140 + ((i * 97) % 280);
      x.beginPath();
      x.moveTo(px, py);
      x.lineTo(px, py + 14);
      x.stroke();
    }
    [20, 62, 338, 380].forEach((fx, i) => drawFlower(x, fx, GROUND + 6, 1, ["#ef8fa9", "#fdbb2f", "#fffdf8", "#ef8fa9"][i], 0));
  }
  drawSheep(x, { level: o.percent / 100, t: 1, sheep: o.sheep, eyes: "happy", mouth: "open" });
  x.restore();
  x.fillStyle = "#6b665e";
  x.font = "400 34px Poppins";
  x.fillText("Prayer Partner", 540, 1035);
  const blob = await new Promise<Blob | null>((done) => c.toBlob(done, "image/png"));
  if (!blob) return;
  const url = location.href.split("#")[0];
  const file = new File([blob], "my-sheep.png", { type: "image/png" });
  try {
    if (navigator.canShare?.({ files: [file] })) {
      await navigator.share({ files: [file], text: `Pray with me on Prayer Partner. ${url}` });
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
