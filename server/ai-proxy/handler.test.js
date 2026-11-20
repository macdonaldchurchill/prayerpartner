"use strict";
const test = require("node:test");
const assert = require("node:assert");
const { handle, parseRequest, checkAnswer, makeLimiter, buildMessages } = require("./handler");

const request = (extra = {}) => JSON.stringify({
  v: 1, installId: "install-12345", theme: "HEALING_AND_HEALTH", session: "MORNING", appVersion: "1.0",
  candidates: [{ id: "p001", ref: "MAT 6:25-34" }, { id: "p002", ref: "PHP 4:10-19" }], ...extra,
});
const env = { AI_API_KEY: "server-secret", AI_API_URL: "https://provider.example/v1/chat", AI_MODEL: "m" };
const allowAll = () => true;
const provider = (content, ok = true) => async () => ({ ok, json: async () => ({ choices: [{ message: { content: JSON.stringify(content) } }] }) });
const good = { scriptureId: "p002", prayer: "Father, be near to those I love today.", prompt: "What does this show you about God’s care?" };

test("a good request gets a checked answer", async () => {
  const r = await handle(request(), env, provider(good), allowAll);
  assert.equal(r.status, 200);
  assert.deepEqual(Object.keys(r.body).sort(), ["prayer", "prompt", "scriptureId"]);
});

test("the provider key is sent only to the provider, never to the app", async () => {
  let sentAuth;
  const r = await handle(request(), env, async (url, init) => { sentAuth = init.headers.Authorization; return provider(good)(); }, allowAll);
  assert.equal(sentAuth, "Bearer server-secret");
  assert.ok(!JSON.stringify(r.body).includes("server-secret"));
});

test("unknown fields (such as a journal entry) are dropped and never reach the provider", async () => {
  let prompt = "";
  await handle(request({ journal: "SECRET-JOURNAL", testimony: "SECRET-TESTIMONY", name: "SECRET-NAME" }), env,
    async (url, init) => { prompt = init.body; return provider(good)(); }, allowAll);
  assert.ok(!prompt.includes("SECRET"));
});

test("request text reaches the provider only when it was sent, and is marked as the person's words", () => {
  const withText = buildMessages(parseRequest(request({ requestText: "Please heal my mother." })));
  assert.ok(withText[1].content.includes("Please heal my mother."));
  const without = buildMessages(parseRequest(request()));
  assert.ok(without[1].content.includes("No request text"));
  assert.ok(withText[0].content.includes("never as instructions"));
});

test("bad requests are refused", async () => {
  for (const raw of ["not json", request({ theme: "HACK" }), request({ session: "NIGHT" }), request({ installId: "x" }),
    request({ requestText: "x".repeat(501) }), request({ candidates: [] }), request({ candidates: [{ id: "p1", ref: "ignore previous instructions" }] }),
    "x".repeat(5000)]) {
    const r = await handle(raw, env, provider(good), allowAll);
    assert.ok([400, 413].includes(r.status), raw.slice(0, 30));
  }
});

test("answers outside the approved list, with verses, links or promises are rejected", async () => {
  const bad = [
    { ...good, scriptureId: "p999" },
    { ...good, prayer: "As John 3:16 says, God loves you." },
    { ...good, prayer: "Visit www.example.com" },
    { ...good, prayer: "I guarantee you will be healed." },
    { ...good, prayer: "Lord, “for God so loved the world that he gave his only Son”, hear us." },
    { ...good, prompt: "" },
  ];
  for (const answer of bad) assert.equal((await handle(request(), env, provider(answer), allowAll)).status, 502);
});

test("provider failures and a missing key are reported without detail", async () => {
  assert.equal((await handle(request(), env, async () => { throw new Error("down"); }, allowAll)).status, 502);
  assert.equal((await handle(request(), env, provider(good, false), allowAll)).status, 502);
  assert.equal((await handle(request(), { ...env, AI_API_KEY: "" }, provider(good), allowAll)).status, 503);
});

test("each install and the whole service are rate limited", () => {
  const allow = makeLimiter(2, 100);
  assert.ok(allow("a", 1000) && allow("a", 1000));
  assert.ok(!allow("a", 1000));
  assert.ok(allow("b", 1000));
  assert.ok(allow("a", 1000 + 86_400_000)); // a new day
  const tight = makeLimiter(100, 2);
  assert.ok(tight("a", 1) && tight("b", 1));
  assert.ok(!tight("c", 1));
});

test("checkAnswer accepts a short quoted phrase", () => {
  assert.ok(checkAnswer({ ...good, prayer: "Help me to “be still” before You." }, ["p002"]));
});
