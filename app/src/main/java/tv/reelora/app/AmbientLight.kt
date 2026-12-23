package tv.reelora.app

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import coil3.SingletonImageLoader
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val AmbientSamples = 24
private const val AmbientBrightness = .15f
// Averaging mutes colour, so some is given back, within a limit.
private const val AmbientSaturationGain = 1.8f
private const val AmbientMaxSaturation = .62f

/**
 * A dark tint of an image's own light. Vivid pixels count for more, so a small sunset beats a
 * large grey sky; brightness is fixed, so white text keeps its contrast on any artwork.
 */
internal fun ambientTint(pixels: List<Int>): Color? {
    var red = 0f
    var green = 0f
    var blue = 0f
    var weight = 0f
    for (pixel in pixels) {
        val r = ((pixel shr 16) and 255) / 255f
        val g = ((pixel shr 8) and 255) / 255f
        val b = (pixel and 255) / 255f
        val share = .05f + (maxOf(r, g, b) - minOf(r, g, b))
        red += r * share
        green += g * share
        blue += b * share
        weight += share
    }
    val peak = maxOf(red, green, blue)
    if (weight <= 0f || peak / weight < .02f) return null
    val saturation = 1f - minOf(red, green, blue) / peak
    val keep = if (saturation > 0f) minOf(saturation * AmbientSaturationGain, AmbientMaxSaturation) / saturation else 1f
    fun channel(value: Float) = AmbientBrightness * (1f - keep * (1f - value / peak))
    return Color(channel(red), channel(green), channel(blue))
}

/** The tint for [url], read once its artwork is already on disk. Read the state while drawing only. */
@Composable
internal fun rememberAmbientLight(url: String?): State<Color> {
    val context = LocalContext.current
    var tint by remember { mutableStateOf(Background) }
    LaunchedEffect(url) {
        if (url == null) return@LaunchedEffect
        // A tiny software copy: hardware bitmaps cannot be sampled, and it must not displace the full image.
        val request = ImageRequest.Builder(context).data(url).size(AmbientSamples * 2).allowHardware(false)
            .memoryCachePolicy(CachePolicy.DISABLED).build()
        val image = (SingletonImageLoader.get(context).execute(request) as? SuccessResult)?.image ?: return@LaunchedEffect
        tint = withContext(Dispatchers.Default) {
            val bitmap = image.toBitmap()
            ambientTint(buildList {
                for (x in 0 until AmbientSamples) for (y in 0 until AmbientSamples) {
                    add(bitmap.getPixel(x * bitmap.width / AmbientSamples, y * bitmap.height / AmbientSamples))
                }
            })
        } ?: Background
    }
    return animateColorAsState(tint, tween(TvMotion.ArtworkMillis), label = "Ambient light")
}
