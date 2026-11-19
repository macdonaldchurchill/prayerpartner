package app.prayerhelper.android.core.content

/**
 * A Scripture reference within one chapter, written as `"BOOK C:V-V"`,
 * `"BOOK C:V"` or `"BOOK C"` (a whole chapter). BOOK is the USFM code, e.g. PSA.
 */
data class BibleReference(val book: String, val chapter: Int, val firstVerse: Int?, val lastVerse: Int?) {
    val isWholeChapter: Boolean get() = firstVerse == null

    override fun toString(): String = when {
        firstVerse == null -> "$book $chapter"
        lastVerse == null || lastVerse == firstVerse -> "$book $chapter:$firstVerse"
        else -> "$book $chapter:$firstVerse-$lastVerse"
    }

    /** The reference as readers expect it, e.g. "Psalm 46:10" or "Philippians 4:4–9". */
    fun display(bookName: String): String {
        val name = if (bookName == "Psalms") "Psalm" else bookName
        return when {
            firstVerse == null -> "$name $chapter"
            lastVerse == null || lastVerse == firstVerse -> "$name $chapter:$firstVerse"
            else -> "$name $chapter:$firstVerse–$lastVerse"
        }
    }

    companion object {
        private val PATTERN = Regex("""([1-3]?[A-Z]{2,3}) (\d+)(?::(\d+)(?:-(\d+))?)?""")

        fun parse(text: String): BibleReference {
            val match = requireNotNull(PATTERN.matchEntire(text)) { "Not a reference: $text" }
            val (book, chapter, first, last) = match.destructured
            val firstVerse = first.toIntOrNull()
            val lastVerse = last.toIntOrNull()
            require(chapter.toInt() > 0 && (firstVerse == null || firstVerse > 0)) { "Not a reference: $text" }
            require(lastVerse == null || (firstVerse != null && lastVerse > firstVerse)) { "Not a reference: $text" }
            return BibleReference(book, chapter.toInt(), firstVerse, lastVerse)
        }
    }
}
