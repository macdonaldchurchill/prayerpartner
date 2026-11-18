package app.prayerhelper.android.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class SessionTypeTest {

    @Test
    fun `there are exactly three daily sessions in morning, afternoon, evening order`() {
        assertEquals(
            listOf(SessionType.MORNING, SessionType.AFTERNOON, SessionType.EVENING),
            SessionType.entries.toList(),
        )
    }

    @Test
    fun `contributions are 60, 25 and 15 percent`() {
        assertEquals(60, SessionType.MORNING.contributionPercent)
        assertEquals(25, SessionType.AFTERNOON.contributionPercent)
        assertEquals(15, SessionType.EVENING.contributionPercent)
    }

    @Test
    fun `all three sessions together make 100 percent`() {
        assertEquals(100, SessionType.entries.sumOf { it.contributionPercent })
    }
}
