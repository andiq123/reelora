package tv.reelora.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AmbientLightTest {
    private val blue = 0xFF2040FF.toInt()
    private val white = 0xFFFFFFFF.toInt()

    @Test fun tintStaysDarkForAnyArtwork() {
        for (pixel in listOf(blue, white, 0xFFFF0000.toInt())) {
            val tint = ambientTint(listOf(pixel))!!
            assertEquals(.15f, maxOf(tint.red, tint.green, tint.blue), .005f)
        }
    }

    @Test fun vividPixelsOutweighGreyOnes() {
        val tint = ambientTint(List(5) { 0xFF808080.toInt() } + blue)!!
        assertTrue(tint.blue > tint.red * 1.3f)
    }

    @Test fun saturationIsLimited() {
        val tint = ambientTint(listOf(0xFFFF0000.toInt()))!!
        assertEquals(.15f * .38f, tint.green, .005f)
    }

    @Test fun blackArtworkHasNoTint() {
        assertNull(ambientTint(listOf(0xFF000000.toInt())))
        assertNull(ambientTint(emptyList()))
    }

    @Test fun previousHeroStepsBackThroughHistory() {
        fun item(id: Int) = MediaItem(id, "Title $id", "", "2026", 7.0, 100, "movie", null, "/b.jpg")
        val items = listOf(item(1), item(2), item(3))
        val seen = listOf(items[0], items[2]).map(::mediaKey)
        assertEquals(items[0], previousDiscoveryItem(items, seen))
        assertNull(previousDiscoveryItem(items, seen.take(1)))
    }
}
