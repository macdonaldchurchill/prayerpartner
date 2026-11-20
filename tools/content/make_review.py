"""Generates docs/content/CONTENT_REVIEW.md: every library item with its Scripture
text taken from the bundled Bible database (WEB), for review by the owner or a pastor.

Usage: python3 -I tools/content/make_review.py <library.json> <bible.db> <output.md>
"""
import json
import sqlite3
import sys
import re

THEMES = {
    "PROVISION_AND_WORK": "Provision and work", "HEALING_AND_HEALTH": "Healing and health",
    "FAMILY_AND_RELATIONSHIPS": "Family and relationships", "GUIDANCE_AND_DECISIONS": "Guidance and decisions",
    "PEACE_AND_ANXIETY": "Peace and anxiety", "SALVATION_OF_A_LOVED_ONE": "Salvation of a loved one",
    "BREAKTHROUGH_AND_WAITING": "Breakthrough and waiting", "OTHER": "Other",
}


def main(lib_path, db_path, out_path):
    lib = json.load(open(lib_path, encoding="utf-8"))
    db = sqlite3.connect(db_path)
    names = dict(db.execute("SELECT code, name FROM book"))

    def text(ref):
        b, c, v1, v2 = re.fullmatch(r"(\w{3}) (\d+)(?::(\d+)(?:-(\d+))?)?", ref).groups()
        name = "Psalm" if names[b] == "Psalms" else names[b]
        lo = int(v1) if v1 else 1
        hi = int(v2) if v2 else (int(v1) if v1 else 999)
        rows = db.execute("SELECT verse, text FROM verse WHERE translation='WEB' AND book=? AND chapter=? "
                          "AND verse BETWEEN ? AND ? ORDER BY verse", (b, int(c), lo, hi)).fetchall()
        label = f"{name} {c}" + (f":{v1}" if v1 else "") + (f"–{v2}" if v2 else "")
        return label, " ".join(f"<sup>{v}</sup>{t}" for v, t in rows)

    out = ["# Launch content library: review",
           "",
           "Generated from `core/content/src/main/assets/content/library.json`. Scripture text below is copied "
           "from the bundled World English Bible database, not typed by hand. Prayers and prompts are original "
           "and contain no Scripture quotations.",
           "",
           "Please check: that each passage suits its theme, that each introduction is accurate, and that each "
           "prayer is biblically sound. Mark changes on this page or send them in a message.",
           ""]
    counts = {k: len(v) for k, v in lib.items() if isinstance(v, list)}
    out += ["| Section | Items |", "|---|---|"] + [f"| {k} | {v} |" for k, v in counts.items()] + [f"| **Total** | **{sum(counts.values())}** |", ""]

    out.append("## 1. Scripture passages")
    for key, title in list(THEMES.items()) + [(None, "General (all themes)")]:
        out.append(f"\n### {title}\n")
        for p in lib["passages"]:
            if (key is None and not p["themes"]) or key in p["themes"]:
                label, body = text(p["ref"])
                length = "short" if p["length"] == "SHORT" else "medium"
                out += [f"**{p['id']} · {label}** ({length})  ", f"_{p['intro']}_  ", f"> {body}", ""]

    out.append("## 2a. Traditional hymns (praise stage)\n\nShown in the praise stage on alternate sessions, alongside the Psalms. Opening stanzas and refrain only.\n")
    for hy in lib["hymns"]:
        sess = ", ".join(x.title() for x in hy["sessions"]) or "All sessions"
        out += [f"**{hy['id']} \u00b7 {hy['title']}** \u2014 {hy['author']}, {hy['year']} \u00b7 {sess}  ", ""]
        for st in hy["stanzas"]:
            out += ["> " + st.replace("\n", "  \n> "), ""]

    for key, title in (("praise", "2. Praise Psalms"), ("thanksgiving", "3. Thanksgiving Psalms")):
        out.append(f"## {title}\n\nThe full reading is used in the morning; the short reading (shown with its text) in the afternoon and evening.\n")
        for p in lib[key]:
            full, _ = text(p["ref"])
            short, body = text(p["shortRef"])
            out += [f"**{p['id']} · {full}** — short reading {short}  ", f"> {body}", ""]

    sections = [("openingPrayers", "4. Opening prayers"), ("meditationPrompts", "5. Meditation questions"),
                ("stillnessIntros", "6. Stillness introductions"), ("personalPrompts", "7. Personal prayer prompts"),
                ("closingPrayers", "8. Closing prayers")]
    for key, title in sections:
        out.append(f"## {title}\n")
        for t in lib[key]:
            theme = ", ".join(THEMES[x] for x in t["themes"]) or "All themes"
            sess = ", ".join(s.title() for s in t["sessions"]) or "All sessions"
            out += [f"**{t['id']}** · {theme} · {sess}  ", t["text"], ""]
    open(out_path, "w", encoding="utf-8").write("\n".join(out) + "\n")


if __name__ == "__main__":
    main(*sys.argv[1:4])
