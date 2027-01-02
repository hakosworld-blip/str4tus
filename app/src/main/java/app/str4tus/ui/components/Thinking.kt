package app.str4tus.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.str4tus.ui.theme.Oc
import kotlin.math.PI
import kotlin.math.sin

/** What the agent is doing: the indicator's look and label depend on it. */
enum class Work(val label: String) {
    Think("Thinking"), Read("Reading files"), Write("Writing"), Edit("Editing code"),
    Run("Running a command"), Search("Searching"), Web("Browsing the web"), Plan("Planning"), Wait("Waiting for the provider"), Other("Working"),
}

/**
 * The "agent is working" indicator: a small icon, different for each kind of work, and a label with a shimmer.
 * The icons move smoothly (no blinking) and only slightly: they shouldn't distract from the text.
 */
@Composable
fun ThinkingIndicator(work: Work, modifier: Modifier = Modifier) {
    if (lookThinking(work, modifier)) return
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        WorkGlyph(work, 22.dp)
        Spacer(Modifier.width(10.dp))
        AnimatedContent(
            work.label, label = "thinking-label",
            transitionSpec = { (fadeIn(tween(220)) + slideInVertically(tween(220)) { it / 2 }) togetherWith (fadeOut(tween(160)) + slideOutVertically(tween(160)) { -it / 2 }) },
        ) { text -> ShimmerText(text) }
    }
}

@Composable
fun WorkGlyph(work: Work, size: Dp) {
    // "Thinking" is different every time: a sphere, a helix, a torus or a constellation
    val think = remember { kotlin.random.Random.nextInt(4) }
    when (work) {
        Work.Think, Work.Other -> when (think) { 0 -> OrbGlyph(size); 1 -> HelixGlyph(size); 2 -> TorusGlyph(size); else -> ConstellationGlyph(size) }
        Work.Write -> PenGlyph(size)
        Work.Read -> BookGlyph(size)
        Work.Edit -> FlipCardGlyph(size)
        Work.Run -> CubeGlyph(size)
        Work.Search -> LensGlyph(size)
        Work.Web -> GlobeGlyph(size)
        Work.Plan -> ChecklistGlyph(size)
        Work.Wait -> HourglassGlyph(size)
    }
}

/**
 * An animation phase as state. Read [State.value] while drawing (not in composition), so every frame
 * redraws the small glyph and recomposes nothing.
 */
@Composable
private fun phase(ms: Int, label: String): androidx.compose.runtime.State<Float> {
    if (!app.str4tus.ui.theme.rememberMotionEnabled()) return remember { androidx.compose.runtime.mutableFloatStateOf(0.25f) }
    val t = rememberInfiniteTransition(label = label)
    return t.animateFloat(0f, 1f, infiniteRepeatable(tween(ms, easing = LinearEasing)), label = label)
}

private val TAU = (2 * PI).toFloat()

/** DNA helix: two strands of dots spin around a vertical axis. */
@Composable
private fun HelixGlyph(size: Dp) {
    val c = Oc.c; val phS = phase(2600, "helix")
    Canvas(Modifier.size(size)) {
        val ph = phS.value
        val w = this.size.minDimension
        val cx = this.size.width / 2; val cy = this.size.height / 2
        val scale = w * 0.42f; val dot = w * 0.055f
        val cosT = kotlin.math.cos(0.25f); val sinT = sin(0.25f)
        for (i in 0 until 9) {
            val y = -1f + 2f * i / 8f
            val a = ph * TAU + i * 0.7f
            for (s in 0..1) {
                val aa = if (s == 0) a else a + PI.toFloat()
                val x = kotlin.math.cos(aa) * 0.6f
                val z = sin(aa) * 0.6f
                val y1 = y * cosT - z * sinT
                val z2 = y * sinT + z * cosT
                val d = ((z2 + 1f) / 2f).coerceIn(0f, 1f)
                drawCircle(c.accent.copy(alpha = 0.25f + 0.75f * d), dot * (0.65f + 0.6f * d), Offset(cx + x * scale, cy + y1 * scale))
            }
        }
    }
}

/** Torus: a tilted ring of dots spins, a thickness wave runs along it. */
@Composable
private fun TorusGlyph(size: Dp) {
    val c = Oc.c; val phS = phase(3000, "torus")
    Canvas(Modifier.size(size)) {
        val ph = phS.value
        val w = this.size.minDimension
        val cx = this.size.width / 2; val cy = this.size.height / 2
        val scale = w * 0.44f; val dot = w * 0.06f
        val ay = ph * TAU
        val ax = 0.9f + 0.3f * sin(ph * TAU)
        val cosA = kotlin.math.cos(ay); val sinA = sin(ay)
        val cosX = kotlin.math.cos(ax); val sinX = sin(ax)
        for (i in 0 until 16) {
            val a = i * TAU / 16f
            val r = 0.85f + 0.12f * sin(a * 3 - ph * TAU * 2)
            val x = kotlin.math.cos(a) * r; val z = sin(a) * r
            val x1 = x * cosA + z * sinA
            val z1 = -x * sinA + z * cosA
            val y1 = -z1 * sinX
            val z2 = z1 * cosX
            val d = ((z2 + 1f) / 2f).coerceIn(0f, 1f)
            drawCircle(c.accent.copy(alpha = 0.25f + 0.75f * d), dot * (0.65f + 0.6f * d), Offset(cx + x1 * scale, cy + y1 * scale))
        }
    }
}

/** Constellation: dots drift, the nearest ones are joined by thin lines. */
@Composable
private fun ConstellationGlyph(size: Dp) {
    val c = Oc.c; val phS = phase(4200, "stars")
    val seeds = remember { FloatArray(21) { i -> when (i % 3) { 0 -> kotlin.random.Random.nextFloat() * TAU; 1 -> 0.35f + kotlin.random.Random.nextFloat() * 0.55f; else -> 0.6f + kotlin.random.Random.nextFloat() * 0.8f } } }
    val px = remember { FloatArray(7) }; val py = remember { FloatArray(7) }
    Canvas(Modifier.size(size)) {
        val ph = phS.value
        val w = this.size.minDimension; val cx = this.size.width / 2; val cy = this.size.height / 2
        for (i in 0 until 7) {
            val a = seeds[i * 3] + ph * TAU * seeds[i * 3 + 2]; val r = seeds[i * 3 + 1]
            px[i] = cx + kotlin.math.cos(a) * r * w * 0.42f
            py[i] = cy + sin(a * 1.3f) * r * w * 0.42f
        }
        for (i in 0 until 7) for (j in i + 1 until 7) {
            val dx = px[i] - px[j]; val dy = py[i] - py[j]
            val d = kotlin.math.sqrt(dx * dx + dy * dy) / w
            if (d < 0.45f) drawLine(c.accent.copy(alpha = (1f - d / 0.45f) * 0.7f), Offset(px[i], py[i]), Offset(px[j], py[j]), w * 0.035f, StrokeCap.Round)
        }
        for (i in 0 until 7) drawCircle(c.accent, w * 0.055f, Offset(px[i], py[i]))
    }
}

/** Book: a page turns from left to right (squeezed in width), lines on the pages. */
@Composable
private fun BookGlyph(size: Dp) {
    val c = Oc.c; val phS = phase(1500, "book")
    Canvas(Modifier.size(size)) {
        val ph = phS.value
        val w = this.size.width; val h = this.size.height; val sw = w * 0.07f
        val cx = w / 2; val top = h * 0.22f; val bot = h * 0.8f
        // spine and two pages
        drawLine(c.textDim, Offset(cx, top), Offset(cx, bot), sw * 0.8f, StrokeCap.Round)
        for (i in 0 until 3) {
            val y = top + (bot - top) * (0.25f + 0.25f * i)
            drawLine(c.textDim.copy(alpha = 0.6f), Offset(w * 0.1f, y), Offset(cx - w * 0.08f, y), sw * 0.7f, StrokeCap.Round)
            drawLine(c.textDim.copy(alpha = 0.6f), Offset(cx + w * 0.08f, y), Offset(w * 0.9f, y), sw * 0.7f, StrokeCap.Round)
        }
        // the turning page: width = cos of the angle
        val k = kotlin.math.cos(ease(ph) * PI.toFloat())
        val edge = cx + (w * 0.42f) * k
        drawLine(c.accent, Offset(cx, top), Offset(edge, top + (bot - top) * 0.04f * (1 - kotlin.math.abs(k))), sw, StrokeCap.Round)
        drawLine(c.accent, Offset(cx, bot), Offset(edge, bot - (bot - top) * 0.04f * (1 - kotlin.math.abs(k))), sw, StrokeCap.Round)
        drawLine(c.accent, Offset(edge, top), Offset(edge, bot), sw, StrokeCap.Round)
    }
}

/** One Stroke per call site, rebuilt only when its width or shape changes: no object per frame. */
private fun cachedStroke(slot: Array<Stroke?>, width: Float, cap: StrokeCap = StrokeCap.Butt, join: StrokeJoin = StrokeJoin.Miter): Stroke {
    val cur = slot[0]
    if (cur != null && cur.width == width && cur.cap == cap && cur.join == join) return cur
    return Stroke(width, cap = cap, join = join).also { slot[0] = it }
}

private val LENS_FRONT = floatArrayOf(0.8f, 0.55f, 0.7f)
private val LENS_BACK = floatArrayOf(0.6f, 0.85f, 0.45f)

/** Edit: a card with code flips in 3D, the back has different lines. */
@Composable
private fun FlipCardGlyph(size: Dp) {
    val c = Oc.c; val phS = phase(1800, "flip")
    val stroke = remember { arrayOfNulls<Stroke>(1) }
    Canvas(Modifier.size(size)) {
        val ph = phS.value
        val w = this.size.width; val h = this.size.height; val sw = w * 0.075f
        val a = ease(ph) * PI.toFloat()
        val k = kotlin.math.cos(a)
        val half = w * 0.36f * kotlin.math.abs(k)
        val cx = w / 2
        val front = k > 0
        val left = cx - half; val right = cx + half
        drawRoundRect(if (front) c.textDim else c.accent, Offset(left, h * 0.16f), Size(right - left, h * 0.68f), CornerRadius(w * 0.08f), style = cachedStroke(stroke, sw))
        val lens = if (front) LENS_FRONT else LENS_BACK
        val ink = (if (front) c.textDim else c.accent).copy(alpha = 0.8f)
        for (i in lens.indices) {
            val l = lens[i]
            val y = h * (0.33f + 0.17f * i)
            val x0 = left + (right - left) * 0.18f
            drawLine(ink, Offset(x0, y), Offset(x0 + (right - left) * 0.64f * l, y), sw * 0.8f, StrokeCap.Round)
        }
    }
}

// corner signs of a cube and the projected points, reused every frame
private val CUBE_X = floatArrayOf(-1f, 1f, -1f, 1f, -1f, 1f, -1f, 1f)
private val CUBE_Y = floatArrayOf(-1f, -1f, 1f, 1f, -1f, -1f, 1f, 1f)
private val CUBE_Z = floatArrayOf(-1f, -1f, -1f, -1f, 1f, 1f, 1f, 1f)

/** Command: a wireframe cube spins, with dots at the corners. */
@Composable
private fun CubeGlyph(size: Dp) {
    val c = Oc.c; val phS = phase(2800, "cube")
    val vx = remember { FloatArray(8) }; val vy = remember { FloatArray(8) }; val vz = remember { FloatArray(8) }
    Canvas(Modifier.size(size)) {
        val ph = phS.value
        val w = this.size.minDimension; val cx = this.size.width / 2; val cy = this.size.height / 2; val s = w * 0.27f
        val ay = ph * TAU; val ax = 0.6f
        val cosA = kotlin.math.cos(ay); val sinA = sin(ay)
        val cosX = kotlin.math.cos(ax); val sinX = sin(ax)
        for (ci in 0..7) {
            val x1 = CUBE_X[ci] * cosA + CUBE_Z[ci] * sinA
            val z1 = -CUBE_X[ci] * sinA + CUBE_Z[ci] * cosA
            val y1 = CUBE_Y[ci] * cosX - z1 * sinX
            val z2 = CUBE_Y[ci] * sinX + z1 * cosX
            vx[ci] = cx + x1 * s; vy[ci] = cy + y1 * s; vz[ci] = z2
        }
        for (i in 0..7) for (j in i + 1..7) {
            val bits = i xor j
            if (bits == 1 || bits == 2 || bits == 4) {
                val d = ((vz[i] + vz[j]) / 2 + 1.7f) / 3.4f
                drawLine(c.accent.copy(alpha = 0.2f + 0.6f * d), Offset(vx[i], vy[i]), Offset(vx[j], vy[j]), w * 0.04f, StrokeCap.Round)
            }
        }
        for (i in 0..7) {
            val d = ((vz[i] + 1f) / 2f).coerceIn(0f, 1f)
            drawCircle(c.accent.copy(alpha = 0.25f + 0.75f * d), w * 0.05f * (0.65f + 0.6f * d), Offset(vx[i], vy[i]))
        }
    }
}

/** Search: a lens slides over a dot grid, the dots under it grow. */
@Composable
private fun LensGlyph(size: Dp) {
    val c = Oc.c; val phS = phase(2200, "lens")
    val stroke = remember { arrayOfNulls<Stroke>(1) }
    Canvas(Modifier.size(size)) {
        val ph = phS.value
        val w = this.size.minDimension
        val lx = w * (0.5f + 0.26f * kotlin.math.cos(ph * TAU)); val ly = w * (0.5f + 0.2f * sin(ph * TAU * 2))
        val lr = w * 0.22f
        for (gx in 0 until 4) for (gy in 0 until 4) {
            val p = Offset(w * (0.17f + 0.22f * gx), w * (0.17f + 0.22f * gy))
            val near = (1f - ((p - Offset(lx, ly)).getDistance() / lr)).coerceIn(0f, 1f)
            drawCircle(if (near > 0f) c.accent else c.textDim.copy(alpha = 0.45f), w * (0.03f + 0.05f * near), p)
        }
        drawCircle(c.text.copy(alpha = 0.8f), lr, Offset(lx, ly), style = cachedStroke(stroke, w * 0.05f))
    }
}

/** Web: a globe of meridians spins, a dot runs along the equator. */
@Composable
private fun GlobeGlyph(size: Dp) {
    val c = Oc.c; val phS = phase(3600, "globe")
    val stroke = remember { arrayOfNulls<Stroke>(1) }
    Canvas(Modifier.size(size)) {
        val ph = phS.value
        val w = this.size.minDimension; val cx = this.size.width / 2; val cy = this.size.height / 2; val r = w * 0.4f
        drawCircle(c.textDim.copy(alpha = 0.6f), r, Offset(cx, cy), style = cachedStroke(stroke, w * 0.035f))
        for (m in 0 until 3) {
            val k = kotlin.math.cos(ph * TAU + m * PI.toFloat() / 3)
            val rx = kotlin.math.abs(k) * r
            if (rx > 0.5f) drawOval(c.accent.copy(alpha = 0.35f + 0.5f * kotlin.math.abs(k)), Offset(cx - rx, cy - r), Size(rx * 2, r * 2), style = cachedStroke(stroke, w * 0.035f))
        }
        drawLine(c.textDim.copy(alpha = 0.6f), Offset(cx - r, cy), Offset(cx + r, cy), w * 0.035f)
        val a = ph * TAU * 2
        val z = sin(a)
        drawCircle(c.accent.copy(alpha = 0.4f + 0.6f * ((z + 1) / 2)), w * (0.05f + 0.03f * ((z + 1) / 2)), Offset(cx + kotlin.math.cos(a) * r, cy))
    }
}

/** Plan: dots drop into a column one by one, a line grows after each. */
@Composable
private fun ChecklistGlyph(size: Dp) {
    val c = Oc.c; val phS = phase(2100, "plan")
    Canvas(Modifier.size(size)) {
        val ph = phS.value
        val w = this.size.width; val h = this.size.height
        for (i in 0 until 3) {
            val k = ease((ph * 4f - i).coerceIn(0f, 1f))
            val fade = if (ph > 0.88f) 1f - (ph - 0.88f) / 0.12f else 1f
            val y = h * (0.24f + 0.26f * i)
            drawCircle(c.accent.copy(alpha = fade), w * 0.07f, Offset(w * 0.18f, y - (1f - k) * h * 0.3f))
            drawLine(c.textDim.copy(alpha = 0.7f * k * fade), Offset(w * 0.36f, y), Offset(w * 0.36f + w * 0.5f * k, y), w * 0.07f, StrokeCap.Round)
        }
    }
}

/** Waiting: an hourglass of dots, the sand pours, the hourglass flips. */
@Composable
private fun HourglassGlyph(size: Dp) {
    val c = Oc.c; val phS = phase(3200, "glass")
    val p = remember { androidx.compose.ui.graphics.Path() }
    val stroke = remember { arrayOfNulls<Stroke>(1) }
    Canvas(Modifier.size(size)) {
        val ph = phS.value
        val w = this.size.width; val h = this.size.height
        val flip = ph > 0.85f
        rotate(if (flip) ease((ph - 0.85f) / 0.15f) * 180f else 0f) {
            p.reset()
            p.moveTo(w * 0.25f, h * 0.12f); p.lineTo(w * 0.75f, h * 0.12f); p.lineTo(w * 0.52f, h * 0.5f)
            p.lineTo(w * 0.75f, h * 0.88f); p.lineTo(w * 0.25f, h * 0.88f); p.lineTo(w * 0.48f, h * 0.5f); p.close()
            drawPath(p, c.textDim.copy(alpha = 0.7f), style = cachedStroke(stroke, w * 0.05f, join = StrokeJoin.Round))
            val k = (ph / 0.85f).coerceAtMost(1f)
            val top = ((1f - k) * 6).toInt(); val bottom = 6 - top
            for (i in 0 until top) drawCircle(c.accent, w * 0.045f, Offset(w * (0.4f + 0.1f * (i % 3)), h * (0.28f - 0.08f * (i / 3))))
            for (i in 0 until bottom) drawCircle(c.accent, w * 0.045f, Offset(w * (0.4f + 0.1f * (i % 3)), h * (0.78f - 0.08f * (i / 3))))
            if (k < 1f) drawCircle(c.accent, w * 0.035f, Offset(w * 0.5f, h * (0.5f + 0.25f * ((ph * 9f) % 1f))))
        }
    }
}

@Composable
fun PixelWave(size: Dp, color: Color) {
    val t = rememberInfiniteTransition(label = "wave")
    val phaseS = t.animateFloat(0f, 1f, infiniteRepeatable(tween(1500, easing = LinearEasing)), label = "phase")
    Canvas(Modifier.size(size)) {
        val phase = phaseS.value
        val n = 3
        val gap = this.size.minDimension * 0.1f
        val cell = (this.size.minDimension - gap * (n - 1)) / n
        for (y in 0 until n) for (x in 0 until n) {
            // the wave goes diagonally; scale and brightness change smoothly
            val k = (sin((phase - (x + y) / 6f) * 2 * PI).toFloat() + 1f) / 2f
            val s = 0.45f + 0.55f * k
            val d = cell * s
            val cx = x * (cell + gap) + cell / 2
            val cy = y * (cell + gap) + cell / 2
            drawRoundRect(color.copy(alpha = 0.35f + 0.65f * k), Offset(cx - d / 2, cy - d / 2), Size(d, d), CornerRadius(cell * 0.18f))
        }
    }
}

@Composable
private fun ShimmerText(text: String) {
    val c = Oc.c
    val t = rememberInfiniteTransition(label = "shimmer")
    val x by t.animateFloat(-0.4f, 1.4f, infiniteRepeatable(tween(1300, easing = LinearEasing), RepeatMode.Restart), label = "x")
    val w = 260f
    Text(
        app.str4tus.data.I18n.t(text),
        style = TextStyle(
            // like in Claude: the work label is serif (in their own editions, their font)
            fontSize = 15.sp, fontFamily = Oc.reply,
            brush = Brush.linearGradient(
                0f to c.textDim, 0.5f to c.text, 1f to c.textDim,
                start = Offset(x * w - w / 2, 0f), end = Offset(x * w + w / 2, 0f),
            ),
        ),
    )
}


/**
 * "Thinking": a sphere of dots spins in 3D, then shrinks into four dots that spread out
 * and circle on a tilted orbit, then gather into a sphere again. Flat color, no glow.
 */
private const val ORB_N = 34

@Composable
fun OrbGlyph(size: Dp) {
    val c = Oc.c
    val t = rememberInfiniteTransition(label = "orb")
    val timeS = t.animateFloat(0f, 1f, infiniteRepeatable(tween(6400, easing = LinearEasing)), label = "time")
    val accent = c.accent
    val pts = remember {
        // dots on a sphere (Fibonacci spiral), as one flat array: x, y, z per dot
        FloatArray(ORB_N * 3) { j ->
            val i = j / 3
            when (j % 3) {
                0 -> { val y = 1f - 2f * (i + 0.5f) / ORB_N; kotlin.math.cos(i * 2.39996f) * kotlin.math.sqrt(1f - y * y) }
                1 -> 1f - 2f * (i + 0.5f) / ORB_N
                else -> { val y = 1f - 2f * (i + 0.5f) / ORB_N; sin(i * 2.39996f) * kotlin.math.sqrt(1f - y * y) }
            }
        }
    }
    // projected dots and their draw order, reused every frame (no list, no Triple, no sort copy)
    val qx = remember { FloatArray(ORB_N) }; val qy = remember { FloatArray(ORB_N) }
    val qz = remember { FloatArray(ORB_N) }; val order = remember { IntArray(ORB_N) }
    Canvas(Modifier.size(size)) {
        val time = timeS.value
        val w = this.size.minDimension
        val cx = this.size.width / 2; val cy = this.size.height / 2
        val R = w * 0.4f
        // 0..0.4 sphere, 0.4..0.5 squeeze, 0.5..0.9 four dots, 0.9..1 back into the sphere
        val m = when {
            time < 0.4f -> 0f
            time < 0.5f -> ease((time - 0.4f) / 0.1f)
            time < 0.9f -> 1f
            else -> 1f - ease((time - 0.9f) / 0.1f)
        }
        val spin = time * 2 * PI.toFloat() * 3f
        val tilt = 0.45f
        val orbit = time * 2 * PI.toFloat() * 4f
        val cosS = kotlin.math.cos(spin); val sinS = sin(spin)
        val cosT = kotlin.math.cos(tilt); val sinT = sin(tilt)
        val cosO = kotlin.math.cos(orbit); val sinO = sin(orbit)
        for (i in 0 until ORB_N) {
            val px = pts[i * 3]; val py = pts[i * 3 + 1]; val pz = pts[i * 3 + 2]
            // rotate the sphere around Y and tilt it on X
            val x1 = px * cosS + pz * sinS
            val z1 = -px * sinS + pz * cosS
            val y1 = py * cosT - z1 * sinT
            val z2 = py * sinT + z1 * cosT
            // target: one of the four dots on the tilted orbit
            val oa = orbit + (i and 3) * PI.toFloat() / 2
            val ox = kotlin.math.cos(oa) * 0.85f
            val oz = sin(oa) * 0.85f
            val oy = -oz * 0.45f
            qx[i] = x1 + (ox - x1) * m
            qy[i] = y1 + (oy - y1) * m
            qz[i] = z2 + (oz - z2) * m
            order[i] = i
        }
        // far dots first: an insertion sort on 34 numbers in place
        for (i in 1 until ORB_N) {
            val k = order[i]; val zk = qz[k]
            var j = i - 1
            while (j >= 0 && qz[order[j]] > zk) { order[j + 1] = order[j]; j-- }
            order[j + 1] = k
        }
        for (q in 0 until ORB_N) {
            val i = order[q]
            val depth = (qz[i] + 1f) / 2f
            val rad = w * (0.035f + 0.03f * depth) * (1f + 0.9f * m)
            drawCircle(accent.copy(alpha = 0.3f + 0.7f * depth), rad, Offset(cx + qx[i] * R, cy + qy[i] * R))
        }
    }
}

private fun ease(x: Float): Float { val k = x.coerceIn(0f, 1f); return k * k * (3 - 2 * k) }

/** "Writing": a pen draws a wavy line, the line grows behind it, then disappears and starts over. */
@Composable
fun PenGlyph(size: Dp) {
    val c = Oc.c
    val t = rememberInfiniteTransition(label = "pen")
    val phS = t.animateFloat(0f, 1f, infiniteRepeatable(tween(1600, easing = LinearEasing)), label = "ph")
    val accent = c.accent
    val ink = c.text
    // paths and strokes made once, then reused in place every frame
    val trail = remember { androidx.compose.ui.graphics.Path() }
    val nib = remember { androidx.compose.ui.graphics.Path() }
    val stroke = remember { arrayOfNulls<Stroke>(1) }
    Canvas(Modifier.size(size)) {
        val ph = phS.value
        val w = this.size.width; val h = this.size.height
        val sw = w * 0.08f
        val prog = (ph / 0.8f).coerceAtMost(1f)
        val fade = if (ph > 0.8f) 1f - (ph - 0.8f) / 0.2f else 1f
        fun py(x: Float) = h * 0.78f + sin((x / w) * 4.5f * PI.toFloat()) * h * 0.07f
        // ink trail
        trail.reset()
        val x0 = w * 0.04f; val x1 = x0 + (w * 0.52f) * prog
        trail.moveTo(x0, py(x0))
        var x = x0
        while (x < x1) { x += w * 0.02f; trail.lineTo(x.coerceAtMost(x1), py(x.coerceAtMost(x1))) }
        drawPath(trail, ink.copy(alpha = 0.55f * fade), style = cachedStroke(stroke, sw * 0.8f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        // pen: a tilted body and a tip at the end of the trail
        val tipX = x1; val tipY = py(x1) - h * 0.02f
        val ang = -0.8f
        val len = h * 0.62f
        val bx = tipX + kotlin.math.cos(ang) * len * 0.0f + len * 0.42f
        val by = tipY - len * 0.86f
        nib.reset()
        nib.moveTo(tipX, tipY)
        nib.lineTo(tipX + w * 0.12f, tipY - h * 0.2f)
        nib.lineTo(tipX + w * 0.04f, tipY - h * 0.25f)
        nib.close()
        drawPath(nib, accent)
        drawLine(accent, Offset(tipX + w * 0.08f, tipY - h * 0.22f), Offset(bx, by), sw * 1.3f, StrokeCap.Round)
    }
}
