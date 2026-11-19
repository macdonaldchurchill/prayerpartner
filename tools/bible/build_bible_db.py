#!/usr/bin/env python3
"""
Builds the app's read-only Bible database from the publishers' own files.

Inputs (downloaded, never committed; checksums verified):
  eng-web_vpl.zip  https://ebible.org/Scriptures/eng-web_vpl.zip   World English Bible (public domain)
  bsb.txt          https://bereanbible.com/bsb.txt                 Berean Standard Bible (public domain)

Output: core/content/src/main/assets/bible/bible.db

The verse text is copied exactly as published (only surrounding whitespace is
trimmed). "World English Bible" is a trademark of eBible.org: its text must not
be changed if published under that name.

Usage: python3 -I tools/bible/build_bible_db.py <eng-web_vpl.zip> <bsb.txt> <output.db>
"""
import hashlib
import io
import sqlite3
import sys
import zipfile

EXPECTED_SHA256 = {
    "eng-web_vpl.zip": "95e3998c29cdb4106c0bddf483af13c0bc8fe12a9fed474b5941dc167a912f61",
    "bsb.txt": "2ac3af1de52d4e68261cba91d85c320b7eadc6560e830d99e591767b8ff5ca96",
}

# The 66 books: (USFM code, eBible VPL code, BSB name, display name)
BOOKS = [
    ("GEN", "GEN", "Genesis", "Genesis"), ("EXO", "EXO", "Exodus", "Exodus"),
    ("LEV", "LEV", "Leviticus", "Leviticus"), ("NUM", "NUM", "Numbers", "Numbers"),
    ("DEU", "DEU", "Deuteronomy", "Deuteronomy"), ("JOS", "JOS", "Joshua", "Joshua"),
    ("JDG", "JDG", "Judges", "Judges"), ("RUT", "RUT", "Ruth", "Ruth"),
    ("1SA", "1SA", "1 Samuel", "1 Samuel"), ("2SA", "2SA", "2 Samuel", "2 Samuel"),
    ("1KI", "1KI", "1 Kings", "1 Kings"), ("2KI", "2KI", "2 Kings", "2 Kings"),
    ("1CH", "1CH", "1 Chronicles", "1 Chronicles"), ("2CH", "2CH", "2 Chronicles", "2 Chronicles"),
    ("EZR", "EZR", "Ezra", "Ezra"), ("NEH", "NEH", "Nehemiah", "Nehemiah"),
    ("EST", "EST", "Esther", "Esther"), ("JOB", "JOB", "Job", "Job"),
    ("PSA", "PSA", "Psalm", "Psalms"), ("PRO", "PRO", "Proverbs", "Proverbs"),
    ("ECC", "ECC", "Ecclesiastes", "Ecclesiastes"), ("SNG", "SOL", "Song of Solomon", "Song of Songs"),
    ("ISA", "ISA", "Isaiah", "Isaiah"), ("JER", "JER", "Jeremiah", "Jeremiah"),
    ("LAM", "LAM", "Lamentations", "Lamentations"), ("EZK", "EZE", "Ezekiel", "Ezekiel"),
    ("DAN", "DAN", "Daniel", "Daniel"), ("HOS", "HOS", "Hosea", "Hosea"),
    ("JOL", "JOE", "Joel", "Joel"), ("AMO", "AMO", "Amos", "Amos"),
    ("OBA", "OBA", "Obadiah", "Obadiah"), ("JON", "JON", "Jonah", "Jonah"),
    ("MIC", "MIC", "Micah", "Micah"), ("NAM", "NAH", "Nahum", "Nahum"),
    ("HAB", "HAB", "Habakkuk", "Habakkuk"), ("ZEP", "ZEP", "Zephaniah", "Zephaniah"),
    ("HAG", "HAG", "Haggai", "Haggai"), ("ZEC", "ZEC", "Zechariah", "Zechariah"),
    ("MAL", "MAL", "Malachi", "Malachi"), ("MAT", "MAT", "Matthew", "Matthew"),
    ("MRK", "MAR", "Mark", "Mark"), ("LUK", "LUK", "Luke", "Luke"),
    ("JHN", "JOH", "John", "John"), ("ACT", "ACT", "Acts", "Acts"),
    ("ROM", "ROM", "Romans", "Romans"), ("1CO", "1CO", "1 Corinthians", "1 Corinthians"),
    ("2CO", "2CO", "2 Corinthians", "2 Corinthians"), ("GAL", "GAL", "Galatians", "Galatians"),
    ("EPH", "EPH", "Ephesians", "Ephesians"), ("PHP", "PHI", "Philippians", "Philippians"),
    ("COL", "COL", "Colossians", "Colossians"), ("1TH", "1TH", "1 Thessalonians", "1 Thessalonians"),
    ("2TH", "2TH", "2 Thessalonians", "2 Thessalonians"), ("1TI", "1TI", "1 Timothy", "1 Timothy"),
    ("2TI", "2TI", "2 Timothy", "2 Timothy"), ("TIT", "TIT", "Titus", "Titus"),
    ("PHM", "PHM", "Philemon", "Philemon"), ("HEB", "HEB", "Hebrews", "Hebrews"),
    ("JAS", "JAM", "James", "James"), ("1PE", "1PE", "1 Peter", "1 Peter"),
    ("2PE", "2PE", "2 Peter", "2 Peter"), ("1JN", "1JO", "1 John", "1 John"),
    ("2JN", "2JO", "2 John", "2 John"), ("3JN", "3JO", "3 John", "3 John"),
    ("JUD", "JUD", "Jude", "Jude"), ("REV", "REV", "Revelation", "Revelation"),
]


def sha256(data: bytes) -> str:
    return hashlib.sha256(data).hexdigest()


def verify(name: str, data: bytes) -> None:
    actual = sha256(data)
    if actual != EXPECTED_SHA256[name]:
        sys.exit(f"{name}: checksum {actual} does not match the recorded source. Re-check the download and docs/LICENSES.md.")


def read_web(zip_bytes: bytes):
    by_vpl = {b[1]: b[0] for b in BOOKS}
    with zipfile.ZipFile(io.BytesIO(zip_bytes)) as archive:
        text = archive.read("eng-web_vpl.txt").decode("utf-8-sig")
    for line in text.splitlines():
        line = line.strip()
        if not line:
            continue
        parts = line.split(" ", 2)
        if len(parts) < 3 or not parts[2].strip():
            continue  # verses the translators omit (e.g. Acts 8:37) are left out, never invented
        book, ref, verse_text = parts
        if book not in by_vpl:
            continue  # deuterocanonical books are not part of the 66-book canon used here
        chapter, verse = ref.split(":")
        yield by_vpl[book], int(chapter), int(verse), verse_text.strip()


def read_bsb(raw: bytes):
    by_name = {b[2]: b[0] for b in BOOKS}
    for line in raw.decode("utf-8-sig").splitlines():
        if "\t" not in line:
            continue
        ref, verse_text = line.split("\t", 1)
        ref = ref.strip()
        if not verse_text.strip():
            continue
        if ref == "Verse" or ":" not in ref:
            continue
        name, cv = ref.rsplit(" ", 1)
        chapter, verse = cv.split(":")
        yield by_name[name], int(chapter), int(verse), verse_text.strip()


def main(web_zip: str, bsb_txt: str, output: str) -> None:
    web_bytes = open(web_zip, "rb").read()
    bsb_bytes = open(bsb_txt, "rb").read()
    verify("eng-web_vpl.zip", web_bytes)
    verify("bsb.txt", bsb_bytes)

    db = sqlite3.connect(output)
    db.executescript(
        """
        DROP TABLE IF EXISTS book; DROP TABLE IF EXISTS verse; DROP TABLE IF EXISTS meta;
        CREATE TABLE book (code TEXT PRIMARY KEY, ordinal INTEGER NOT NULL, name TEXT NOT NULL);
        CREATE TABLE verse (
            translation TEXT NOT NULL, book TEXT NOT NULL, chapter INTEGER NOT NULL,
            verse INTEGER NOT NULL, text TEXT NOT NULL,
            PRIMARY KEY (translation, book, chapter, verse)
        ) WITHOUT ROWID;
        CREATE TABLE meta (key TEXT PRIMARY KEY, value TEXT NOT NULL);
        """
    )
    db.executemany("INSERT INTO book VALUES (?, ?, ?)", [(b[0], i + 1, b[3]) for i, b in enumerate(BOOKS)])
    counts = {}
    for translation, rows in (("WEB", read_web(web_bytes)), ("BSB", read_bsb(bsb_bytes))):
        rows = list(rows)
        db.executemany("INSERT INTO verse VALUES (?, ?, ?, ?, ?)", [(translation, *r) for r in rows])
        counts[translation] = len(rows)
    db.executemany(
        "INSERT INTO meta VALUES (?, ?)",
        [
            ("schema_version", "1"),
            ("WEB_source", "https://ebible.org/Scriptures/eng-web_vpl.zip sha256 " + EXPECTED_SHA256["eng-web_vpl.zip"]),
            ("BSB_source", "https://bereanbible.com/bsb.txt sha256 " + EXPECTED_SHA256["bsb.txt"]),
        ],
    )
    db.commit()
    db.execute("VACUUM")
    db.close()
    for translation, n in counts.items():
        print(f"{translation}: {n} verses")
    missing = {b[0] for b in BOOKS} - {r[0] for r in sqlite3.connect(output).execute("SELECT DISTINCT book FROM verse WHERE translation='BSB'")}
    if missing:
        sys.exit(f"BSB missing books: {missing}")


if __name__ == "__main__":
    if len(sys.argv) != 4:
        sys.exit(__doc__)
    main(*sys.argv[1:])
