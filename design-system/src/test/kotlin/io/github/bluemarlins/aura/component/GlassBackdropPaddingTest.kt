package io.github.bluemarlins.aura.component

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.IntSize
import org.junit.Assert.assertEquals
import org.junit.Test

class GlassBackdropPaddingTest {

    private val backdrop = IntSize(1080, 2400)
    private val surface = Size(900f, 160f)

    @Test
    fun `surface well inside the backdrop gets the full margin on every side`() {
        val padding = calculateBackdropPadding(
            marginPx = 39.2f,
            surfaceOffset = Offset(90f, 1000f),
            surfaceSize = surface,
            backdropSize = backdrop,
        )
        assertEquals(BackdropPadding(40, 40, 40, 40), padding)
    }

    @Test
    fun `margin is clamped to the recorded backdrop edges`() {
        val padding = calculateBackdropPadding(
            marginPx = 60f,
            surfaceOffset = Offset(24.6f, 10f),
            surfaceSize = surface,
            backdropSize = backdrop,
        )
        // left: 24 px available, top: 10 px, right: 1080 - 924.6 = 155.4 -> full 60, bottom: full 60
        assertEquals(BackdropPadding(24, 10, 60, 60), padding)
    }

    @Test
    fun `surface overhanging the backdrop never gets negative padding`() {
        val padding = calculateBackdropPadding(
            marginPx = 40f,
            surfaceOffset = Offset(-12f, 2300f),
            surfaceSize = surface,
            backdropSize = backdrop,
        )
        assertEquals(BackdropPadding(0, 40, 40, 0), padding)
    }

    @Test
    fun `no margin or no recorded backdrop yields zero padding`() {
        assertEquals(
            BackdropPadding.Zero,
            calculateBackdropPadding(0f, Offset(100f, 100f), surface, backdrop),
        )
        assertEquals(
            BackdropPadding.Zero,
            calculateBackdropPadding(40f, Offset(100f, 100f), surface, IntSize.Zero),
        )
    }
}
