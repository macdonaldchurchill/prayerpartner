import assert from "node:assert/strict";
import { readFile } from "node:fs/promises";
import { test } from "node:test";
import { bible, buildPrompt, makeHandler, parseRef, readRequest } from "./partner.js";

const ORIGIN = "https://macdonaldchurchill.github.io";
const long = (n) => Array.from({ length: 7 }, (_, i) => `Lord, part ${i}. ${`I am still here and I need You ${n}. `.repeat(6)}`.trim());
const taught = (n) => Array.from({ length: 4 }, (_, i) => `Part ${i} for ${n}. ${`God is near to you in this today ${n}${i}. `.repeat(5)}`.trim());
const slot = (n, extra = {}) => ({
  title: `Father, My Exam ${n}`, // a different verse and reading for each time of day
  prayer: [`Lord, I am afraid of this exam ${n}.`, "Your word says in John 14:27, {verse} I need that.", `Help me remember what I read ${n}.`, ...long(n), "I leave it with You. Amen."],
  verse: ["Psalm 56:3", "John 14:27", "Psalm 4:8"][n - 1], passage: ["Isaiah 41:10", "Isaiah 40:31", "Isaiah 43:1-2"][n - 1], reflection: "He knows your name.", teaching: taught(n), speak: [`Tell Him about it ${n}.`, "Ask Him for help.", "Bring your friends to Him."], worship: "Psalm 145:1-3", thanks: "Psalm 116:1-2", praise: "Thank You for being near.", ...extra,
});
const good = () => ({ morning: slot(1), afternoon: slot(2), night: slot(3), care: false });
const body = (o = {}) => ({ v: 1, install: "abc-12345", date: "2026-12-24", request: "My JAMB exam on Saturday", category: "Guidance", day: 3, recent: ["Psalm 23:1"], ...o });
const post = (b, origin = ORIGIN) => new Request("https://x/", { method: "POST", headers: { origin }, body: typeof b === "string" ? b : JSON.stringify(b) });

function world(...answers) {
  const sent = [];
  const fetcher = async (url, init) => {
    if (url.includes("/bible/")) return new Response(await readFile(new URL(`../../web/public/bible/${url.split("/").pop()}`, import.meta.url)));
    sent.push({ url, init, body: JSON.parse(init.body) });
    const a = answers[Math.min(sent.length, answers.length) - 1];
    return typeof a === "number" ? new Response("{}", { status: a }) : Response.json({ candidates: [{ content: { parts: [{ text: typeof a === "string" ? a : JSON.stringify(a) }] } }] });
  };
  return { sent, handler: makeHandler({ GEMINI_API_KEY: "secret-key", HOW_TO_PRAY: "STYLE GUIDE" }, fetcher) };
}

test("writes a day from the person's own words, with real Bible text", async () => {
  const { sent, handler } = world(good());
  const res = await handler(post(body()));
  const day = await res.json();
  assert.equal(res.status, 200);
  assert.match(day.morning.lines[1], /“When I am afraid, I will put my trust in you\.”/);
  assert.equal(day.night.passage.ref, "Isaiah 43:1–2");
  assert.match(day.night.passage.text, /I have called you by your name/);
  assert.equal(day.night.passage.teaching.length, 4);
  assert.equal(day.night.speak.length, 3);
  const said = JSON.stringify(sent[0].body);
  for (const part of ["My JAMB exam on Saturday", "day 3", "Psalm 23:1", "STYLE GUIDE"]) assert.ok(said.includes(part), part);
  assert.ok(!said.includes("abc-12345") && !JSON.stringify(day).includes("secret-key"));
  assert.equal(sent[0].init.headers["x-goog-api-key"], "secret-key");
});

test("a bad answer is sent back once to be fixed", async () => {
  const wrong = good();
  wrong.night.verse = "Psalm 200:1";
  const { sent, handler } = world(wrong, good());
  assert.equal((await handler(post(body()))).status, 200);
  assert.match(JSON.stringify(sent[1].body), /Psalm 200:1 does not exist/);
  // the two good prayers were kept, so only the night was asked for again
  assert.deepEqual(sent[1].body.generationConfig.responseJsonSchema.required, ["night", "care", "gently"]);
  for (const broken of [{ prayer: slot(1).prayer.slice(0, 5).concat("Amen.") }, { prayer: ["Hi. Amen."] }, { praise: "God told me you will pass." }, { reflection: "See http://x.y" }, { teaching: ["God is good."] }, { speak: [] }]) {
    const w = world({ ...good(), morning: slot(1, broken) });
    assert.equal((await w.handler(post(body()))).status, 502);
    assert.equal(w.sent.length, 3);
  }
});

test("nothing used before comes back", async () => {
  const ask = (b, ...answers) => { const w = world(...answers); return w.handler(post(b)).then(async (res) => ({ res, w, day: await res.json() })); };
  const psalms = await ask(body({ recent: ["Psalm 145:1–3", "Psalm 116:1–2"] }), good());
  assert.ok(psalms.day.morning.worship.text && psalms.day.morning.worship.ref !== "Psalm 145:1–3" && psalms.day.morning.thanks.ref !== "Psalm 116:1–2");
  const songs = ["morning", "afternoon", "night"].flatMap((s) => [psalms.day[s].worship.ref, psalms.day[s].thanks.ref]);
  assert.equal(new Set(songs.map((x) => x.split(":")[0])).size, 6);
  const word = good();
  word.morning.passage = "Psalm 145:8-10";
  const read = (await ask(body(), word)).day;
  for (const s of ["morning", "afternoon", "night"]) assert.ok(!/Psalm 145:/.test(read[s].worship.ref + read[s].thanks.ref));
  const samePassage = good();
  samePassage.night.passage = samePassage.morning.passage;
  assert.equal((await ask(body(), samePassage)).res.status, 502);
  for (const old of ["Father, My Exam 1", "Isaiah 43:1–2"]) assert.equal((await ask(body({ recent: [old] }), good())).res.status, 502);
  assert.equal((await ask(body({ openings: ["Lord, I am afraid of this exam 2."] }), good())).res.status, 502);
  const twin = good();
  twin.night.prayer = twin.morning.prayer;
  const again = await ask(body(), twin, good());
  assert.equal(again.res.status, 200);
  assert.match(JSON.stringify(again.w.sent[1].body), /repeats a sentence/);
});

test("refuses strangers, junk and too many asks, and says when it is not ready", async () => {
  const { sent, handler } = world(good());
  assert.equal((await handler(post(body(), "https://evil.example"))).status, 403);
  for (const junk of ["nope", body({ request: "" }), body({ request: "x".repeat(401) }), body({ date: "today" }), "x".repeat(25000)]) assert.equal((await handler(post(junk))).status, 400);
  assert.equal(sent.length, 0);
  for (let i = 0; i < 12; i++) assert.equal((await handler(post(body()))).status, 200);
  assert.equal((await handler(post(body()))).status, 429);
  assert.equal((await makeHandler({})(post(body()))).status, 503);
  assert.equal((await world(429).handler(post(body()))).status, 502);
});

test("someone in danger never gets their hopeless words back", async () => {
  const kept = { ...good(), care: true, gently: "I am very tired, and I miss my wife." };
  const dark = { ...kept, morning: slot(1, { praise: "I see no reason left, but thank You." }) };
  const { sent, handler } = world(kept, dark, kept);
  const day = await (await handler(post(body({ request: "I want to die, my wife is gone" })))).json();
  assert.equal(day.care, true);
  assert.ok(!JSON.stringify(day).includes("no reason"));
  const later = sent.slice(1).map((s) => s.body.contents[0].parts[0].text).join();
  assert.ok(later.includes("I miss my wife") && !later.includes("want to die"));
  assert.deepEqual(sent[2].body.generationConfig.responseJsonSchema.required, ["morning", "care", "gently"]);
  // even if every try fails, the app is told to show the help message
  const failed = await world(kept, { ...dark, afternoon: {} }).handler(post(body()));
  assert.equal(failed.status, 502);
  assert.equal((await failed.json()).care, true);
});

test("the owner's daily limit stops the spending", async () => {
  const { sent } = world(good());
  const stopped = makeHandler({ GEMINI_API_KEY: "k" }, async () => assert.fail("Gemini must not be called"), async () => false);
  assert.equal((await stopped(post(body()))).status, 429);
  assert.equal(sent.length, 0);
});

test("references", async () => {
  assert.equal(parseRef("1 John 1:9").label, "1 John 1:9");
  assert.equal(parseRef("Psalms 23:1-3").label, "Psalm 23:1–3");
  for (const no of ["John 3", "Hezekiah 1:1", "John 3:9-4", "Psalm 119:1-30", undefined]) assert.equal(parseRef(no), null);
  assert.equal(readRequest(body({ day: -4, recent: "x" })).day, 1);
  assert.ok(!buildPrompt(readRequest(body()), "").system.includes("HOW TO PRAY"));
});
