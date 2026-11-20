// Starts the proxy as a plain HTTPS-behind-a-gateway Node server. Secrets come from the environment only.
"use strict";
const http = require("node:http");
const { handle, makeLimiter } = require("./handler");

const env = { AI_API_KEY: process.env.AI_API_KEY, AI_API_URL: process.env.AI_API_URL, AI_MODEL: process.env.AI_MODEL || "" };
const allow = makeLimiter(Number(process.env.PER_INSTALL_PER_DAY || 30), Number(process.env.GLOBAL_PER_MINUTE || 120));

http.createServer((req, res) => {
  if (req.method !== "POST" || req.url !== "/ai") { res.writeHead(404).end(); return; }
  let size = 0; const chunks = [];
  req.on("data", (c) => { size += c.length; if (size > 8192) req.destroy(); else chunks.push(c); });
  req.on("end", async () => {
    const { status, body } = await handle(Buffer.concat(chunks).toString("utf8"), env, fetch, allow);
    res.writeHead(status, { "Content-Type": "application/json" }).end(JSON.stringify(body));
  });
}).listen(Number(process.env.PORT || 8080));
