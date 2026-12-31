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

    // face coordinates are given in interior grid units; convert to the body grid
    fun fx(ix: Int, iy: Int, col: Color) = px(ix + STR4TUS_OX, iy + STR4TUS_OY, col)
    fun frect(x0: Int, y0: Int, x1: Int, y1: Int, col: Color) {
        for (iy in y0..y1) for (ix in x0..x1) fx(ix, iy, col)
    }

    // soft pink oval blush cheeks (4x2, corners cut)
    for (x0 in intArrayOf(6, 22)) {
        frect(x0 + 1, 12, x0 + 2, 12, S_PINK)
        frect(x0, 13, x0 + 3, 13, S_PINK)
    }

    // thin curved eyebrows (dark navy)
    if (mood != CloudMood.Sleep && mood != CloudMood.Dizzy && mood != CloudMood.Happy) {
        if (mood == CloudMood.Angry) {
            listOf(8 to 6, 9 to 5, 10 to 5, 11 to 5, 20 to 5, 21 to 5, 22 to 5, 23 to 6)
                .forEach { fx(it.first, it.second, S_NAVY) }
        } else {
            listOf(8 to 5, 9 to 4, 10 to 4, 11 to 4, 20 to 4, 21 to 4, 22 to 4, 23 to 5)
                .forEach { fx(it.first, it.second, S_NAVY) }
        }
    }

    val dx = lookDx.coerceIn(-1, 1)
    val dy = lookDy.coerceIn(-1, 1)

    // small 3x4 dark oval eye with one white highlight pixel
    fun eyeOpen(ex: Int, ey: Int, wide: Boolean = false) {
        if (wide) {
            frect(ex, ey, ex + 3, ey + 4, S_NAVY)
            fx(ex + 1, ey + 1, S_WHITE)
            return
        }
        frect(ex + 1, ey, ex + 2, ey, S_NAVY)
        frect(ex, ey + 1, ex + 2, ey + 2, S_NAVY)
        frect(ex + 1, ey + 3, ex + 2, ey + 3, S_NAVY)
        fx(ex + 1, ey + 1, S_WHITE)
    }

    fun eyeArch(ex: Int, ey: Int) {
        listOf(ex to ey + 2, ex + 1 to ey + 1, ex + 2 to ey + 1, ex + 3 to ey + 2)
            .forEach { fx(it.first, it.second, S_NAVY) }
    }

    fun eyeShut(ex: Int, ey: Int) = frect(ex, ey + 2, ex + 3, ey + 2, S_NAVY)

    fun eyeDizzy(ex: Int, ey: Int) {
        listOf(0 to 0, 2 to 0, 1 to 1, 0 to 2, 2 to 2, 0 to 3, 2 to 3)
            .forEach { fx(ex + it.first, ey + it.second, S_NAVY) }
    }

    val eyes = intArrayOf(10, 19)
    val eyeY = 7
    when (mood) {
        CloudMood.Happy, CloudMood.Love -> eyes.forEach { eyeArch(it, eyeY) }
        CloudMood.Wink -> { eyeArch(10, eyeY); eyeOpen(19 + dx, eyeY + dy) }
        CloudMood.Sleep -> eyes.forEach { eyeShut(it, eyeY) }
        CloudMood.Surprised -> eyes.forEach { eyeOpen(it + dx, eyeY + dy, wide = true) }
        CloudMood.Dizzy -> eyes.forEach { eyeDizzy(it, eyeY) }
        CloudMood.Drowsy -> eyes.forEach { ex ->
            val ey = eyeY + dy
            frect(ex + dx, ey + 2, ex + dx + 2, ey + 3, S_NAVY)
            fx(ex + dx + 1, ey + 2, S_WHITE)
        }
        CloudMood.Angry -> eyes.forEach { eyeOpen(it + dx, eyeY + dy) }
        CloudMood.Idle -> if (blink) eyes.forEach { eyeShut(it + dx, eyeY + dy) }
        else -> eyes.forEach { eyeOpen(it + dx, eyeY + dy) }
    }

    // wide open happy smile: dark mouth, white upper lip line, pink tongue
    fun smile() {
        frect(13, 11, 18, 11, S_NAVY)
        fx(12, 12, S_NAVY)
        frect(13, 12, 18, 12, S_WHITE)
        fx(19, 12, S_NAVY)
        fx(12, 13, S_NAVY); fx(13, 13, S_NAVY)
        frect(14, 13, 17, 13, S_PINK_DEEP)
        fx(18, 13, S_NAVY); fx(19, 13, S_NAVY)
        frect(13, 14, 18, 14, S_NAVY)
    }
    when (mood) {
        CloudMood.Sleep -> frect(15, 13, 16, 13, S_NAVY)
        CloudMood.Angry -> { frect(13, 14, 18, 14, S_NAVY); frect(14, 13, 17, 13, S_NAVY) }
        CloudMood.Dizzy -> {
            for (x in intArrayOf(13, 15, 16, 18)) fx(x, 13, S_NAVY)
            fx(14, 14, S_NAVY); fx(17, 14, S_NAVY)
        }
        CloudMood.Surprised -> {
            frect(14, 12, 17, 12, S_NAVY)
            fx(13, 13, S_NAVY); fx(18, 13, S_NAVY)
            frect(14, 14, 17, 14, S_NAVY)
        }
        else -> smile()
    }

    // two 5-pixel sparkle plus signs under the cloud
    if (sparkles) {
        val bright = if (rainPhase < 0) true else (rainPhase / 4) % 2 == 0
        val col = if (bright) S_ICE_LIGHT else S_SLATE
        for ((cx, cy) in listOf(6 to 23, 31 to 22)) {
            px(cx, cy, col); px(cx - 1, cy, col); px(cx + 1, cy, col); px(cx, cy - 1, col); px(cx, cy + 1, col)
        }
    }

    // four falling pixel raindrops, straight down one cell at a time, in a loop
    if (rainPhase >= 0) {
        val xs = intArrayOf(10, 17, 24, 29)
        for (i in xs.indices) {
            val gy = STR4TUS_BODY_H + ((rainPhase + i) % RAIN_ROWS)
            px(xs[i], gy, S_DROP)
            if (gy + 1 < STR4TUS_CANVAS_H) px(xs[i], gy + 1, S_DROP)
        }
    }
}

private const val RAIN_ROWS = 4

/** Ghost cloud for anonymous chat: only the new mascot outline and eyes, in the theme's ink. */
internal fun DrawScope.drawStr4tusGhost(cell: Float, line: Color, eye: Color, lookDx: Int, blink: Boolean) {
    val ox = ((size.width - STR4TUS_BODY_W * cell) / 2f).roundToInt().toFloat()
    val oy = ((size.height - STR4TUS_BODY_H * cell) / 2f).roundToInt().toFloat()
    fun px(gx: Int, gy: Int, col: Color) = drawRect(col, Offset(ox + gx * cell, oy + gy * cell), Size(cell, cell))
    for (gy in STR4TUS_BODY.indices) {
        val row = STR4TUS_BODY[gy]
        for (gx in row.indices) {
            val ch = row[gx]
            if (ch == 'K') px(gx, gy, line)
            else if (ch == 'W' || ch == 'L' || ch == 'I') px(gx, gy, line.copy(alpha = 0.10f))
        }
    }
    fun fx(ix: Int, iy: Int, col: Color) = px(ix + STR4TUS_OX, iy + STR4TUS_OY, col)
    for (base in intArrayOf(10, 19)) {
        val ex = base + lookDx
        if (blink) {
            for (gx in ex..ex + 3) fx(gx, 9, eye)
        } else {
            for (gx in ex + 1..ex + 2) fx(gx, 7, eye)
            for (gy in 8..9) for (gx in ex..ex + 2) fx(gx, gy, eye)
            for (gx in ex + 1..ex + 2) fx(gx, 10, eye)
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
    val rows = if (rain) 1 + STR4TUS_CANVAS_H else 1 + STR4TUS_BODY_H
    Canvas(modifier.size(width = size, height = size * (rows / 38f))) {
        val cell = floor(this.size.width / 38f).coerceAtLeast(1f)
        val ox = floor((this.size.width - 38f * cell) / 2f)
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
