package tv.reelora.app

import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

private val ShadowBlur = 20.dp
private val ShadowDrop = 12.dp
private const val ShadowAlpha = .42f
// A blurred shape has no fine detail, so a quarter-size texture looks identical and stays a few KB.
private const val ShadowDownscale = 4f

private data class ShadowKey(val width: Int, val height: Int, val corner: Int, val blur: Int)

// Home, shelves and details use a handful of card sizes. Drawing is main-thread only.
private val shadows = object : LinkedHashMap<ShadowKey, ImageBitmap>(8, .75f, true) {
    override fun removeEldestEntry(eldest: MutableMap.MutableEntry<ShadowKey, ImageBitmap>?) = size > 8
}

private fun blurredShadow(key: ShadowKey): ImageBitmap {
    val margin = key.blur / ShadowDownscale
    val width = key.width / ShadowDownscale
    val height = key.height / ShadowDownscale
    val bitmap = Bitmap.createBitmap((width + margin * 2).roundToInt(), (height + margin * 2).roundToInt(), Bitmap.Config.ARGB_8888)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.BLACK
        // The visible falloff reaches about the full radius on each side.
        maskFilter = BlurMaskFilter(margin * .9f, BlurMaskFilter.Blur.NORMAL)
    }
    val corner = key.corner / ShadowDownscale
    Canvas(bitmap).drawRoundRect(RectF(margin, margin, margin + width, margin + height), corner, corner, paint)
    return bitmap.asImageBitmap()
}

/** One wide, faint shadow that falls below [surface]: blurred once per card size, then a single textured draw. */
internal fun DrawScope.drawSoftShadow(surface: Size, corner: Dp, progress: Float) {
    val blur = ShadowBlur.roundToPx()
    val key = ShadowKey(surface.width.roundToInt(), surface.height.roundToInt(), corner.roundToPx(), blur)
    if (key.width <= 0 || key.height <= 0) return
    drawImage(
        shadows.getOrPut(key) { blurredShadow(key) },
        dstOffset = IntOffset(-blur, (ShadowDrop.toPx() * progress).roundToInt() - blur),
        dstSize = IntSize(key.width + blur * 2, key.height + blur * 2),
        alpha = ShadowAlpha * progress,
    )
}
