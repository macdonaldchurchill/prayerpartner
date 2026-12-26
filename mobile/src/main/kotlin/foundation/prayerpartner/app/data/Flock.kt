package foundation.prayerpartner.app.data

data class FlockStats(val bestStreak: Int, val prayers: Int, val fullDays: Int, val mornings: Int, val nights: Int)

/** Sheep are earned by praying and never taken back. Order is roughly easiest first. */
class Sheep(val id: String, val name: String, val hint: String, val need: Int, val measure: (FlockStats) -> Int)

val FLOCK = listOf(
    Sheep("lamb", "Little Lamb", "Yours from day one", 0) { it.prayers },
    Sheep("bell", "Bell", "Fill 1 whole day", 1) { it.fullDays },
    Sheep("cloud", "Cloud", "3 days in a row", 3) { it.bestStreak },
    Sheep("star", "Star", "7 prayers", 7) { it.prayers },
    Sheep("sunrise", "Sunrise", "7 mornings", 7) { it.mornings },
    Sheep("night", "Night Watch", "7 nights", 7) { it.nights },
    Sheep("rain", "Rain", "7 days in a row", 7) { it.bestStreak },
    Sheep("flower", "Meadow", "Fill 10 whole days", 10) { it.fullDays },
    Sheep("shepherd", "Shepherd", "30 prayers", 30) { it.prayers },
    Sheep("leaf", "Olive Leaf", "14 days in a row", 14) { it.bestStreak },
    Sheep("scarf", "Winter", "60 prayers", 60) { it.prayers },
    Sheep("crown", "Crown", "30 days in a row", 30) { it.bestStreak },
)

fun flockStats(completions: List<Completion>, slots: List<String>): FlockStats {
    val full = completions.groupBy({ it.date }, { it.slot }).filterValues { it.containsAll(slots) }.keys.sorted()
    var best = 0
    var run = 0
    full.forEachIndexed { i, date ->
        run = if (i > 0 && shiftDate(full[i - 1], 1) == date) run + 1 else 1
        best = maxOf(best, run)
    }
    return FlockStats(best, completions.size, full.size, completions.count { it.slot == "morning" }, completions.count { it.slot == "night" })
}

/** Every sheep reached now, plus any earned before (a changed goal never takes one back). */
fun ownedIds(stats: FlockStats, earned: List<String> = emptyList()): List<String> =
    FLOCK.filter { it.measure(stats) >= it.need || it.id in earned }.map { it.id }

fun nextSheep(stats: FlockStats, earned: List<String>): Sheep? {
    val owned = ownedIds(stats, earned)
    return FLOCK.filter { it.id !in owned }.maxByOrNull { it.measure(stats).toDouble() / it.need }
}

fun sheepById(id: String): Sheep = FLOCK.firstOrNull { it.id == id } ?: FLOCK.first()
