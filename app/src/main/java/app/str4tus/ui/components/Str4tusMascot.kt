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

// small grids and shapes as flat arrays, so drawing the mascot makes no objects per frame
private val EYES = intArrayOf(10, 19)
private val BROW_CALM = intArrayOf(8, 5, 9, 4, 10, 4, 11, 4, 20, 4, 21, 4, 22, 4, 23, 5)
private val BROW_ANGRY = intArrayOf(8, 6, 9, 5, 10, 5, 11, 5, 20, 5, 21, 5, 22, 5, 23, 6)
private val ARCH = intArrayOf(0, 2, 1, 1, 2, 1, 3, 2)
private val DIZZY = intArrayOf(0, 0, 2, 0, 1, 1, 0, 2, 2, 2, 0, 3, 2, 3)
private val SPARKLES = intArrayOf(6, 23, 31, 22)
private val RAIN_X = intArrayOf(10, 17, 24, 29)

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
        val brow = if (mood == CloudMood.Angry) BROW_ANGRY else BROW_CALM
        var bi = 0
        while (bi < brow.size) { fx(brow[bi], brow[bi + 1], S_NAVY); bi += 2 }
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
        var ai = 0
        while (ai < ARCH.size) { fx(ex + ARCH[ai], ey + ARCH[ai + 1], S_NAVY); ai += 2 }
    }

    fun eyeShut(ex: Int, ey: Int) = frect(ex, ey + 2, ex + 3, ey + 2, S_NAVY)

    fun eyeDizzy(ex: Int, ey: Int) {
        var di = 0
        while (di < DIZZY.size) { fx(ex + DIZZY[di], ey + DIZZY[di + 1], S_NAVY); di += 2 }
    }

    val eyeY = 7
    when (mood) {
        CloudMood.Happy, CloudMood.Love -> for (e in EYES) eyeArch(e, eyeY)
        CloudMood.Wink -> { eyeArch(10, eyeY); eyeOpen(19 + dx, eyeY + dy) }
        CloudMood.Sleep -> for (e in EYES) eyeShut(e, eyeY)
        CloudMood.Surprised -> for (e in EYES) eyeOpen(e + dx, eyeY + dy, wide = true)
        CloudMood.Dizzy -> for (e in EYES) eyeDizzy(e, eyeY)
        CloudMood.Drowsy -> for (ex in EYES) {
            val ey = eyeY + dy
            frect(ex + dx, ey + 2, ex + dx + 2, ey + 3, S_NAVY)
            fx(ex + dx + 1, ey + 2, S_WHITE)
        }
        CloudMood.Angry -> for (e in EYES) eyeOpen(e + dx, eyeY + dy)
        CloudMood.Idle -> if (blink) for (e in EYES) eyeShut(e + dx, eyeY + dy)
        else -> for (e in EYES) eyeOpen(e + dx, eyeY + dy)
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
        for (si in 0 until 2) {
            val cx = SPARKLES[si * 2]; val cy = SPARKLES[si * 2 + 1]
            px(cx, cy, col); px(cx - 1, cy, col); px(cx + 1, cy, col); px(cx, cy - 1, col); px(cx, cy + 1, col)
        }
    }

    // four falling pixel raindrops, straight down one cell at a time, in a loop
    if (rainPhase >= 0) {
        for (i in RAIN_X.indices) {
            val gy = STR4TUS_BODY_H + ((rainPhase + i) % RAIN_ROWS)
            px(RAIN_X[i], gy, S_DROP)
            if (gy + 1 < STR4TUS_CANVAS_H) px(RAIN_X[i], gy + 1, S_DROP)
        }
    }
}

private const val RAIN_ROWS = 4

/** Ghost cloud for anonymous chat: only the new mascot outline and eyes, in the theme's ink. */
internal fun DrawScope.drawStr4tusGhost(cell: Float, line: Color, eye: Color, lookDx: Int, blink: Boolean) {
    val ox = ((size.width - STR4TUS_BODY_W * cell) / 2f).roundToInt().toFloat()
    val oy = ((size.height - STR4TUS_BODY_H * cell) / 2f).roundToInt().toFloat()
    fun px(gx: Int, gy: Int, col: Color) = drawRect(col, Offset(ox + gx * cell, oy + gy * cell), Size(cell, cell))
    val faint = line.copy(alpha = 0.10f)
    for (gy in STR4TUS_BODY.indices) {
        val row = STR4TUS_BODY[gy]
        for (gx in row.indices) {
            val ch = row[gx]
            if (ch == 'K') px(gx, gy, line)
            else if (ch == 'W' || ch == 'L' || ch == 'I') px(gx, gy, faint)
        }
    }
    fun fx(ix: Int, iy: Int, col: Color) = px(ix + STR4TUS_OX, iy + STR4TUS_OY, col)
    for (base in EYES) {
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
