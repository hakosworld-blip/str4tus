package app.str4tus.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.str4tus.ui.theme.WhileStarted
import app.str4tus.ui.theme.rememberMotionEnabled
import kotlinx.coroutines.delay
import kotlin.math.floor
import kotlin.math.roundToInt

/*
 * str4tus pixel mascot, drawn from the same grid as the logo and launcher icons
 * (see tools/branding/build_brand_assets.py). Every cell is a whole number of
 * screen pixels, and all motion steps in whole cells: no smoothing, no blur.
 */

internal val S_BG = Color(0xFF14141C)
internal val S_WHITE = Color(0xFFFFFFFF)
internal val S_ICE_LIGHT = Color(0xFFD9ECFB)
internal val S_ICE = Color(0xFFA9D2F0)
internal val S_SLATE = Color(0xFF5C7194)
internal val S_PINK = Color(0xFFFF9DB8)
internal val S_PINK_DEEP = Color(0xFFFF7FA6)
internal val S_DROP = Color(0xFF8EC6F2)
internal val S_NAVY = Color(0xFF14141C)

private const val FACE_EYE_L = 11
private const val FACE_EYE_R = 20
private const val FACE_EYE_Y = 7

/**
 * Draws the pixel mascot. [x], [y] is the top-left corner of the 32x21 body
 * (plus 4 rain rows when [rainPhase] >= 0), [cell] is the size of one art pixel.
 * [blink] closes the eyes, [lookDx]/[lookDy] move them by whole cells.
 */
internal fun DrawScope.drawStr4tusArt(
    x: Float,
    y: Float,
    cell: Float,
    mood: CloudMood = CloudMood.Idle,
    blink: Boolean = false,
    lookDx: Int = 0,
    lookDy: Int = 0,
    rainPhase: Int = -1,
    sparkles: Boolean = true,
    outlineColor: Color = S_NAVY,
    bodyColor: Color = S_WHITE,
    shadeLight: Color = S_ICE_LIGHT,
    shadeDark: Color = S_ICE,
) {
    val ox = x.roundToInt().toFloat()
    val oy = y.roundToInt().toFloat()
    fun px(gx: Int, gy: Int, col: Color) = drawRect(col, Offset(ox + gx * cell, oy + gy * cell), Size(cell, cell))
    fun rect(x0: Int, y0: Int, x1: Int, y1: Int, col: Color) {
        for (gy in y0..y1) for (gx in x0..x1) px(gx, gy, col)
    }

    // body grid: outline, white body, pale ice shading, legs
    for (gy in STR4TUS_BODY.indices) {
        val row = STR4TUS_BODY[gy]
        for (gx in row.indices) {
            val col = when (row[gx]) {
                'K' -> outlineColor
                'W' -> bodyColor
                'L' -> shadeLight
                'I' -> shadeDark
                else -> continue
            }
            px(gx, gy, col)
        }
    }

    // cheeks: two pink pixel ovals
    rect(7, 12, 9, 12, S_PINK); rect(8, 11, 9, 11, S_PINK)
    rect(22, 12, 24, 12, S_PINK); rect(23, 11, 24, 11, S_PINK)

    // small curved eyebrows (dark navy)
    if (mood != CloudMood.Sleep && mood != CloudMood.Dizzy && mood != CloudMood.Happy) {
        if (mood == CloudMood.Angry) {
            listOf(9 to 5, 10 to 6, 11 to 6, 20 to 6, 21 to 6, 22 to 5).forEach { px(it.first, it.second, S_NAVY) }
        } else {
            listOf(9 to 6, 10 to 5, 11 to 5, 20 to 5, 21 to 5, 22 to 6).forEach { px(it.first, it.second, S_NAVY) }
        }
    }

    val dx = lookDx.coerceIn(-1, 1)
    val dy = lookDy.coerceIn(-1, 1)

    fun eyeOpen(ex: Int, ey: Int, wide: Boolean = false) {
        if (wide) {
            rect(ex - 1, ey - 1, ex + 2, ey + 4, S_NAVY)
            rect(ex - 1, ey - 1, ex, ey, S_WHITE)
            px(ex, ey, S_WHITE)
            return
        }
        rect(ex + 1, ey, ex + 2, ey, S_NAVY)
        rect(ex, ey + 1, ex + 2, ey + 3, S_NAVY)
        rect(ex + 1, ey + 4, ex + 2, ey + 4, S_NAVY)
        // white highlight in the upper left of each eye
        px(ex, ey + 1, S_WHITE)
        px(ex, ey + 2, S_WHITE)
    }

    fun eyeArch(ex: Int, ey: Int) {
        listOf(ex - 1 to ey + 2, ex to ey + 1, ex + 1 to ey + 1, ex + 2 to ey + 1, ex + 3 to ey + 2)
            .forEach { px(it.first, it.second, S_NAVY) }
    }

    fun eyeShut(ex: Int, ey: Int) = rect(ex - 1, ey + 3, ex + 2, ey + 3, S_NAVY)

    fun eyeDizzy(ex: Int, ey: Int) {
        listOf(0 to 1, 1 to 0, 1 to 2, 2 to 1, 0 to 3, 2 to 3, 1 to 4).forEach { px(ex + it.first, ey + it.second, S_NAVY) }
    }

    val eyes = intArrayOf(FACE_EYE_L, FACE_EYE_R)
    when (mood) {
        CloudMood.Happy, CloudMood.Love -> eyes.forEach { eyeArch(it, FACE_EYE_Y) }
        CloudMood.Wink -> { eyeArch(FACE_EYE_L, FACE_EYE_Y); eyeOpen(FACE_EYE_R + dx, FACE_EYE_Y + dy) }
        CloudMood.Sleep -> eyes.forEach { eyeShut(it, FACE_EYE_Y) }
        CloudMood.Surprised -> eyes.forEach { eyeOpen(it + dx, FACE_EYE_Y + dy, wide = true) }
        CloudMood.Dizzy -> eyes.forEach { eyeDizzy(it, FACE_EYE_Y) }
        CloudMood.Drowsy -> eyes.forEach { ex ->
            val ey = FACE_EYE_Y + dy
            rect(ex + dx + 1, ey, ex + dx + 2, ey, S_NAVY)
            rect(ex + dx, ey + 1, ex + dx + 2, ey + 2, S_NAVY)
            rect(ex + dx, ey + 3, ex + dx + 2, ey + 4, S_NAVY)
            px(ex + dx, ey + 1, S_WHITE)
        }
        CloudMood.Angry -> eyes.forEach { eyeOpen(it + dx, FACE_EYE_Y + dy) }
        CloudMood.Idle -> if (blink) eyes.forEach { eyeShut(it + dx, FACE_EYE_Y + dy) }
        else -> eyes.forEach { eyeOpen(it + dx, FACE_EYE_Y + dy) }
    }

    // open happy smile with a pink tongue
    when (mood) {
        CloudMood.Sleep -> rect(16, 12, 17, 12, S_NAVY)
        CloudMood.Angry -> { rect(15, 13, 18, 13, S_NAVY); rect(16, 12, 17, 12, S_NAVY) }
        CloudMood.Dizzy -> listOf(15 to 12, 17 to 12, 18 to 12, 16 to 13).forEach { px(it.first, it.second, S_NAVY) }
        CloudMood.Surprised -> rect(16, 12, 17, 13, S_NAVY)
        else -> {
            rect(15, 11, 18, 11, S_NAVY)
            px(15, 12, S_NAVY); px(16, 12, S_PINK_DEEP); px(17, 12, S_PINK_DEEP); px(18, 12, S_NAVY)
            rect(16, 13, 17, 13, S_NAVY)
        }
    }

    // small sparkles beside the legs
    if (sparkles) {
        val bright = if (rainPhase < 0) true else (rainPhase / 4) % 2 == 0
        val col = if (bright) S_ICE_LIGHT else S_SLATE
        for ((cx, cy) in listOf(6 to 22, 25 to 21)) {
            px(cx, cy, col); px(cx - 1, cy, col); px(cx + 1, cy, col); px(cx, cy - 1, col); px(cx, cy + 1, col)
        }
    }

    // falling pixel raindrops, straight down one cell at a time, in a loop
    if (rainPhase >= 0) {
        val xs = intArrayOf(9, 16, 23)
        for (i in xs.indices) {
            val gy = 21 + ((rainPhase + i * 2) % 4)
            px(xs[i], gy, S_DROP)
            if (gy + 1 < STR4TUS_CANVAS_H) px(xs[i], gy + 1, S_DROP)
        }
    }
}

/** Ghost cloud for anonymous chat: only the new mascot outline and eyes, in the theme's ink. */
internal fun DrawScope.drawStr4tusGhost(cell: Float, line: Color, eye: Color, lookDx: Int, blink: Boolean) {
    val ox = ((size.width - 32f * cell) / 2f).roundToInt().toFloat()
    val oy = ((size.height - 21f * cell) / 2f).roundToInt().toFloat()
    fun px(gx: Int, gy: Int, col: Color) = drawRect(col, Offset(ox + gx * cell, oy + gy * cell), Size(cell, cell))
    for (gy in STR4TUS_BODY.indices) {
        val row = STR4TUS_BODY[gy]
        for (gx in row.indices) {
            val ch = row[gx]
            if (ch == 'K') px(gx, gy, line)
            else if (ch == 'W' || ch == 'L' || ch == 'I') px(gx, gy, line.copy(alpha = 0.10f))
        }
    }
    // eyes: two tall ovals, closed to a line when blinking
    for (base in intArrayOf(FACE_EYE_L, FACE_EYE_R)) {
        val ex = base + lookDx
        if (blink) {
            for (gx in ex - 1..ex + 2) px(gx, FACE_EYE_Y + 3, eye)
        } else {
            for (gx in ex + 1..ex + 2) px(gx, FACE_EYE_Y, eye)
            for (gy in FACE_EYE_Y + 1..FACE_EYE_Y + 3) for (gx in ex..ex + 2) px(gx, gy, eye)
            for (gx in ex + 1..ex + 2) px(gx, FACE_EYE_Y + 4, eye)
        }
    }
}

/**
 * Reusable animated str4tus mascot: smooth-looking but grid-stepped idle bob,
 * a blink every few seconds and a small raindrop loop under the legs.
 *
 * Every move jumps a whole art pixel, so the sprite never blurs. With the
 * system "remove animations" setting (or battery saver) it shows a still frame.
 */
@Composable
fun Str4tusMascot(
    modifier: Modifier = Modifier,
    size: Dp = 72.dp,
    mood: CloudMood = CloudMood.Idle,
    animate: Boolean = true,
    rain: Boolean = true,
    lookAround: Boolean = true,
) {
    val motion = rememberMotionEnabled()
    var tick by remember { mutableIntStateOf(0) }
    if (motion && animate) WhileStarted(mood, rain) {
        while (true) { delay(110L); tick++ }
    }
    val rows = if (rain) 26 else 22
    Canvas(modifier.size(width = size, height = size * (rows / 32f))) {
        val cell = floor(this.size.width / 32f).coerceAtLeast(1f)
        val ox = floor((this.size.width - 32f * cell) / 2f)
        val f = tick
        val bob = if (motion && animate && mood != CloudMood.Sleep) {
            intArrayOf(0, 0, 0, -1, -1, -1, -1, 0, 0, 0)[(f / 2) % 10]
        } else 0
        val bc = f % 36
        val blink = motion && animate && (bc == 31 || bc == 32)
        val look = if (motion && animate && lookAround) {
            when (f % 90) { in 40..55 -> -1; in 56..70 -> 1; else -> 0 }
        } else 0
        drawStr4tusArt(
            x = ox,
            y = (1 + bob) * cell,
            cell = cell,
            mood = mood,
            blink = blink,
            lookDx = look,
            rainPhase = if (rain) f / 2 else -1,
        )
    }
}

/** Small mapping from the old mini moods to mascot moods. */
internal fun MiniMood.toCloudMood(): CloudMood = when (this) {
    MiniMood.Sleep -> CloudMood.Sleep
    MiniMood.Rain -> CloudMood.Surprised
    else -> CloudMood.Idle
}
