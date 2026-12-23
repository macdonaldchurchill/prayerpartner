"""Draws the app icons from the same code that draws the sheep. Run `npm run dev -- --port 5199` first."""
import base64, pathlib
from playwright.sync_api import sync_playwright
out = pathlib.Path(__file__).resolve().parent.parent / "public"
JS = """async (n) => {
  const m = await import('/src/lib/sheep-art.ts');
  const c = document.createElement('canvas'); c.width = c.height = n; const x = c.getContext('2d');
  x.fillStyle = '#fdbb2f'; x.fillRect(0, 0, n, n);
  const s = n / 520; x.setTransform(s, 0, 0, s, n / 2 - 196 * s, n / 2 - 292 * s);
  m.drawSheep(x, { level: 0.55, t: 1, eyes: 'happy' });
  return c.toDataURL('image/png').split(',')[1];
}"""
with sync_playwright() as p:
    b = p.chromium.launch(executable_path="/usr/bin/google-chrome"); pg = b.new_page(); pg.goto("http://localhost:5199/")
    for n in (180, 192, 512):
        (out / f"icon-{n}.png").write_bytes(base64.b64decode(pg.evaluate(JS, n)))
    b.close()
