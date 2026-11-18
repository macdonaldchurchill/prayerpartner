package app.prayerhelper.android.core.designsystem

import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontListFontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.ResourceFont
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/** Permanent design rule R21: Poppins is the only typeface. */
class PoppinsTypographyTest {

    @Test
    fun `every one of the 15 text styles uses Poppins`() {
        val styles = PrayerHelperTypography.allStyles
        assertEquals(15, styles.size)
        styles.forEach { style -> assertSame(PoppinsFontFamily, style.fontFamily) }
    }

    @Test
    fun `no text style falls back to a system typeface`() {
        val systemFamilies = listOf(
            FontFamily.Default, FontFamily.SansSerif, FontFamily.Serif,
            FontFamily.Monospace, FontFamily.Cursive,
        )
        PrayerHelperTypography.allStyles.forEach { style ->
            assertTrue(style.fontFamily !in systemFamilies)
        }
    }

    @Test
    fun `Poppins bundles exactly Light, Regular, Medium, SemiBold and Bold`() {
        val fonts = (PoppinsFontFamily as FontListFontFamily).fonts.map { it as ResourceFont }
        assertEquals(
            listOf(FontWeight.Light, FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold),
            fonts.map { it.weight },
        )
        assertEquals(PoppinsWeights, fonts.map { it.weight })
        fonts.forEach { assertEquals(FontStyle.Normal, it.style) }
        assertEquals(
            listOf(R.font.poppins_light, R.font.poppins_regular, R.font.poppins_medium, R.font.poppins_semibold, R.font.poppins_bold),
            fonts.map { it.resId },
        )
    }

    @Test
    fun `every style uses one of the bundled Poppins weights`() {
        PrayerHelperTypography.allStyles.forEach { style ->
            assertTrue("${style.fontWeight} is not bundled", style.fontWeight in PoppinsWeights)
        }
    }

    @Test
    fun `the only font files in the design system are the five Poppins weights`() {
        val fontDir = File("src/main/res/font")
        val fontFiles = fontDir.listFiles().orEmpty().map { it.name }.filter { it.endsWith(".ttf") || it.endsWith(".otf") }.sorted()
        assertEquals(
            listOf("poppins_bold.ttf", "poppins_light.ttf", "poppins_medium.ttf", "poppins_regular.ttf", "poppins_semibold.ttf"),
            fontFiles,
        )
    }
}
