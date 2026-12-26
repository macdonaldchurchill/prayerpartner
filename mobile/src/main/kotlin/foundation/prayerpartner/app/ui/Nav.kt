package foundation.prayerpartner.app.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Where a person is. Home is always at the bottom, so the back button always leads somewhere sensible. */
data class Place(val page: Page, val slot: String? = null, val fresh: Boolean = false) {
    override fun toString() = "${page.name}|${slot.orEmpty()}|$fresh"

    companion object {
        fun parse(text: String) = text.split("|").let { Place(Page.valueOf(it[0]), it[1].ifEmpty { null }, it[2] == "true") }
    }
}

enum class Page { Home, Prayer, Journey, History, Settings, Welcome, Request, Session, Reward, Flock }

class Nav(start: List<Place>) {
    var trail by mutableStateOf(start)
        private set
    val here get() = trail.last()

    fun go(page: Page, slot: String? = null) { trail = trail + Place(page, slot) }

    /** Home, or one of the pages in the menu. */
    fun open(page: Page) { trail = if (page == Page.Home) HOME else HOME + Place(page) }

    /** Goes somewhere with only Home behind it, so nobody goes back into a prayer that has ended. */
    fun move(page: Page, slot: String? = null, fresh: Boolean = false) { trail = HOME + Place(page, slot, fresh) }
    fun welcome() { trail = listOf(Place(Page.Welcome)) }

    /** Returns false when there is nowhere to go back to. */
    fun back(): Boolean {
        if (trail.size < 2) return false
        trail = trail.dropLast(1)
        return true
    }

    companion object { val HOME = listOf(Place(Page.Home)) }
}
