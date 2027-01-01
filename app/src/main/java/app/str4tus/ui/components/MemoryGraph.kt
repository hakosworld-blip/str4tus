package app.str4tus.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.sp
import app.str4tus.ui.theme.rememberMotionEnabled
import java.io.File
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/*
 * Memory as a pixel-art night city: you are the tall tower in the middle, each shelf is a building
 * with its facts as small houses in rows below it, and the city packs the blocks in a spiral so no
 * two buildings stand on each other. A building grows with its content (facts and words), lit
 * windows use the app palette, links are wires between buildings. Pan and pinch as before; tap a
 * building to open that memory. The static city is painted once into a bitmap, so moving around
 * costs one image draw plus a few wires and names.
 */

class MemNode(val id: String, val label: String, val kind: Int, val file: File?) {
    var x = 0f; var y = 0f; var vx = 0f; var vy = 0f
    /** A fact: its shelf's index. A shelf: where its district sits and how big it is. */
    var shelf = -1
    var ax = 0f; var ay = 0f; var room = 0f
    var held = false
    /** When it first showed up as new (ms), 0 for an old one. */
    var born = 0L
    val r get() = when (kind) { 0 -> 15f; 1 -> 9f; else -> 4.5f }
}

class MemGraph(val nodes: List<MemNode>, val links: List<Pair<Int, Int>>) {
    private val near = Array(nodes.size) { mutableListOf<Int>() }.also { a -> links.forEach { (i, j) -> a[i] += j; a[j] += i } }
    fun neighbours(i: Int): List<Int> = near.getOrNull(i).orEmpty()

    /** 1 = moving freely, 0 = frozen. Kept for the file reader; the city lays nodes out itself. */
    var heat = 1f

    fun step(): Float {
        val n = nodes.size
        for (i in 0 until n) {
            val a = nodes[i]
            if (a.kind == 0) continue
            for (j in i + 1 until n) {
                val b = nodes[j]
                if (b.kind == 0) continue
                if (a.kind == 2 && b.kind == 2 && a.shelf != b.shelf) continue
                if (a.kind != b.kind && (if (a.kind == 1) b.shelf != i else a.shelf != j)) continue
                var dx = a.x - b.x; var dy = a.y - b.y
                var d2 = dx * dx + dy * dy
                if (d2 < 0.01f) { dx = (i - j).toFloat(); dy = 1f; d2 = dx * dx + 1f }
                val d = sqrt(d2)
                if (a.kind == 1 && b.kind == 1) {
                    val over = a.room + b.room + 18f - d
                    if (over > 0f) { val f = over * 0.08f; a.vx += dx / d * f; a.vy += dy / d * f; b.vx -= dx / d * f; b.vy -= dy / d * f }
                    continue
                }
                if (d2 > 3600f) continue
                val f = 260f / d2
                a.vx += dx / d * f; a.vy += dy / d * f; b.vx -= dx / d * f; b.vy -= dy / d * f
            }
        }
        var moved = 0f
        for (a in nodes) {
            if (a.kind == 0) { a.x *= 0.9f; a.y *= 0.9f; a.vx = 0f; a.vy = 0f; continue }
            if (a.kind == 1) {
                if (a.held) { a.ax = a.x; a.ay = a.y } else { a.vx += (a.ax - a.x) * 0.05f; a.vy += (a.ay - a.y) * 0.05f }
            } else {
                val s = nodes[a.shelf]
                val dx = s.x - a.x; val dy = s.y - a.y
                val d = sqrt(dx * dx + dy * dy).coerceAtLeast(0.1f)
                val edge = s.room - 6f
                val f = 0.004f * d + (if (d > edge) (d - edge) * 0.12f else 0f)
                a.vx += dx / d * f; a.vy += dy / d * f
                if (d < 24f) { a.vx -= dx / d * (24f - d) * 0.1f; a.vy -= dy / d * (24f - d) * 0.1f }
            }
            if (a.held) { a.vx = 0f; a.vy = 0f; continue }
            a.vx *= 0.8f; a.vy *= 0.8f
            a.x += a.vx * heat; a.y += a.vy * heat
            moved += (abs(a.vx) + abs(a.vy)) * heat
        }
        for (a in nodes) if (a.kind == 2) { val s = nodes[a.shelf]; if (s.held) { a.x += s.vx; a.y += s.vy } }
        return moved
    }

    companion object {
        private val stop = setOf(
            "about", "after", "again", "always", "because", "before", "being", "could", "every", "never", "other", "should",
            "their", "there", "these", "thing", "things", "think", "which", "while", "would", "where", "with", "without",
            "который", "которые", "потому", "только", "сейчас", "всегда", "никогда", "можно", "нужно", "через", "после", "перед",
            "очень", "когда", "чтобы", "тоже", "также", "этого", "этой", "этот", "будет", "было", "были",
        )
        private fun words(s: String) = Regex("[\\p{L}\\p{N}]{5,}").findAll(s.lowercase()).map { it.value }.filter { it !in stop }.toSet()

        /** Reads the memory folder; nodes keep their places from [old], ids not in [seen] come in as new. */
        fun read(dir: File, old: MemGraph?, seen: MutableSet<String>, firstLook: Boolean): MemGraph {
            val nodes = ArrayList<MemNode>()
            val links = ArrayList<Pair<Int, Int>>()
            nodes += MemNode("you", "You", 0, File(dir, "MEMORY.md"))
            val shelves = dir.listFiles { f -> f.isFile && f.extension == "md" && f.name != "MEMORY.md" }?.sortedBy { it.name }.orEmpty()
            val factWords = ArrayList<Pair<Int, Set<String>>>()
            val shelfIndex = HashMap<String, Int>()
            shelves.forEach { f ->
                val si = nodes.size
                shelfIndex[f.nameWithoutExtension.lowercase()] = si
                nodes += MemNode("shelf:${f.name}", f.nameWithoutExtension.replace('-', ' ').replace('_', ' ').replaceFirstChar { it.uppercase() }, 1, f)
                links += 0 to si
                runCatching { f.readLines() }.getOrDefault(emptyList()).map { it.trim() }.filter { it.startsWith("- ") || it.startsWith("* ") }.forEach { line ->
                    val text = line.drop(2).trim()
                    if (text.isEmpty()) return@forEach
                    val fi = nodes.size
                    nodes += MemNode("fact:${f.name}:${text.hashCode()}", text, 2, f).also { it.shelf = si }
                    links += si to fi
                    factWords += fi to words(text)
                }
            }
            // [[links]] to a shelf by name
            factWords.forEach { (fi, _) ->
                Regex("\\[\\[([^\\]]+)]]").findAll(nodes[fi].label).forEach { m -> shelfIndex[m.groupValues[1].lowercase().replace(' ', '-')]?.let { links += fi to it } }
            }
            // facts sharing a rare word: the web between shelves (at most 3 per fact, so it stays readable)
            val count = HashMap<String, Int>()
            factWords.forEach { (_, w) -> w.forEach { count[it] = (count[it] ?: 0) + 1 } }
            val per = HashMap<Int, Int>()
            for (a in factWords.indices) for (b in a + 1 until factWords.size) {
                val (ia, wa) = factWords[a]; val (ib, wb) = factWords[b]
                if (nodes[ia].file == nodes[ib].file) continue
                if ((per[ia] ?: 0) >= 3 || (per[ib] ?: 0) >= 3) continue
                if (wa.any { it in wb && (count[it] ?: 0) in 2..4 }) { links += ia to ib; per[ia] = (per[ia] ?: 0) + 1; per[ib] = (per[ib] ?: 0) + 1 }
            }
            val shelfIdx = nodes.indices.filter { nodes[it].kind == 1 }
            val facts = nodes.indices.filter { nodes[it].kind == 2 }.groupBy { nodes[it].shelf }
            shelfIdx.forEach { si -> nodes[si].room = 34f + 13f * sqrt((facts[si]?.size ?: 0).toFloat()) }
            val placed = ArrayList<MemNode>()
            shelfIdx.sortedByDescending { nodes[it].room }.forEach { si ->
                val s = nodes[si]
                var t = 0f
                while (true) {
                    val r = 70f + s.room + 9f * t
                    val x = cos(t * 0.55f) * r; val y = sin(t * 0.55f) * r
                    if (placed.none { hypot(it.ax - x, it.ay - y) < it.room + s.room + 22f }) { s.ax = x; s.ay = y; break }
                    t += 0.25f
                }
                placed += s
            }
            val was = old?.nodes?.associateBy { it.id }.orEmpty()
            val now = System.currentTimeMillis()
            nodes.forEachIndexed { i, n ->
                val o = was[n.id]
                if (o != null) { n.x = o.x; n.y = o.y; n.born = o.born; if (n.kind == 1) { n.ax = o.ax; n.ay = o.ay } }
                else if (n.kind == 1) { n.x = n.ax; n.y = n.ay }
                else if (n.kind == 2) {
                    val s = nodes[n.shelf]
                    val list = facts[n.shelf].orEmpty()
                    val k = list.indexOf(i)
                    val a = k * 2.39996f
                    val r = 26f + (s.room - 32f) * sqrt((k + 0.5f) / list.size)
                    n.x = s.ax + cos(a) * r; n.y = s.ay + sin(a) * r
                    if (!firstLook && n.id !in seen) n.born = now
                }
                seen += n.id
            }
            return MemGraph(nodes, links)
        }
    }
}

class GraphColors(val line: Color, val text: Color, val dim: Color, val accent: Color, val node: Color, val bg: Color)

/** One node, one building: size in world pixels, position of its top-left corner. */
private class CityLayout(val g: MemGraph) {
    val n = g.nodes.size
    val left = FloatArray(n); val top = FloatArray(n)
    val w = FloatArray(n); val h = FloatArray(n)
    val base = FloatArray(n)   // bottom center, where wires meet the street
    val midX = FloatArray(n)
    val facts = Array(n) { 0 }
    var minX = 0f; var maxX = 0f; var minY = 0f; var maxY = 0f

    private class Block(val hw: Float, val hh: Float) { var x = 0f; var y = 0f }
    private class Rel(val node: Int, val rx: Float, val ry: Float)

    init {
        var i = 0
        while (i < n) { val nd = g.nodes[i]; if (nd.kind == 2 && nd.shelf in 0 until n) facts[nd.shelf]++; i++ }
        for (i in 0 until n) {
            val nd = g.nodes[i]
            when (nd.kind) {
                0 -> { w[i] = 72f; h[i] = 156f }
                1 -> { w[i] = 48f + min(4, facts[i]) * 6f; h[i] = 66f + min(facts[i], 12) * 9f }
                else -> {
                    val len = nd.label.length
                    w[i] = 16f + (len / 14).coerceIn(0, 14)
                    h[i] = 20f + (len / 9).coerceIn(0, 22)
                }
            }
        }
        // the blocks, packed outward in a spiral: the biggest shelf closest to you
        val placed = ArrayList<Block>()
        val center = Block(w[0] / 2f + 22f, h[0] / 2f + 20f).also { placed += it }
        left[0] = -w[0] / 2f; top[0] = -h[0] / 2f
        val shelves = (1 until n).filter { g.nodes[it].kind == 1 }.sortedByDescending { facts[it] }
        for (si in shelves) {
            val list = (1 until n).filter { g.nodes[it].kind == 2 && g.nodes[it].shelf == si }
            val count = list.size
            val cols = if (count == 0) 0 else ceil(sqrt(count * 1.3f)).toInt().coerceIn(1, min(count, 4))
            val rows = if (count == 0) 0 else (count + cols - 1) / cols
            val fw = if (count == 0) 0f else list.maxOf { w[it] }
            val fh = if (count == 0) 0f else list.maxOf { h[it] }
            val gap = 8f; val rowGap = 10f; val shelfGap = 13f
            val gridW = if (count == 0) 0f else cols * fw + (cols - 1) * gap
            val bw = maxOf(w[si], gridW)
            val bh = h[si] + if (rows > 0) shelfGap + rows * fh + (rows - 1) * rowGap else 0f
            val b = Block(bw / 2f + 18f, bh / 2f + 14f)
            var t = 0f
            while (true) {
                val r = 74f + 11f * t
                val x = cos(t * 0.52f) * r; val y = sin(t * 0.52f) * r
                if (placed.none { abs(it.x - x) < it.hw + b.hw + 6f && abs(it.y - y) < it.hh + b.hh + 6f }) { b.x = x; b.y = y; break }
                t += 0.14f
            }
            placed += b
            val shelfTop = -bh / 2f
            left[si] = b.x - w[si] / 2f; top[si] = b.y + shelfTop
            val gridLeft = b.x - gridW / 2f
            list.forEachIndexed { k, fi ->
                val r = k / cols; val c = k % cols
                left[fi] = gridLeft + c * (fw + gap) + (fw - w[fi]) / 2f
                top[fi] = b.y + shelfTop + h[si] + shelfGap + r * (fh + rowGap) + (fh - h[fi])
            }
        }
        for (i in 0 until n) {
            midX[i] = left[i] + w[i] / 2f
            base[i] = top[i] + h[i]
        }
        minX = (0 until n).minOf { left[it] } - 56f
        maxX = (0 until n).maxOf { left[it] + w[it] } + 56f
        minY = (0 until n).minOf { top[it] } - 64f
        maxY = (0 until n).maxOf { top[it] + h[it] } + 56f
    }

    /** The building under a world point, or -1. */
    fun hit(wx: Float, wy: Float): Int {
        var best = -1; var bd = Float.MAX_VALUE
        for (i in 0 until n) {
            if (wx < left[i] - 4f || wx > left[i] + w[i] + 4f || wy < top[i] - 6f || wy > base[i] + 4f) continue
            val d = abs(wx - midX[i]) + abs(wy - (top[i] + h[i] / 2f))
            if (d < bd) { best = i; bd = d }
        }
        return best
    }
}

private fun mixArgb(a: Int, b: Int, k: Float): Int {
    fun ch(s: Int) = (((a shr s) and 255) * (1 - k) + ((b shr s) and 255) * k).roundToInt()
    return (255 shl 24) or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
}

/** The painted city: one bitmap of the sky, the buildings and their windows, in world pixels. */
private class CityArt(val img: ImageBitmap, val scale: Float, val dstW: Int, val dstH: Int)

private val GLOW = intArrayOf(0xFFF2C94C.toInt(), 0xFF9F9DF2.toInt(), 0xFF8EC6F2.toInt(), 0xFF7ED08A.toInt(), 0xFFF4E9D0.toInt())

private fun paintCity(lay: CityLayout, colors: GraphColors): CityArt {
    val bg = colors.bg.toArgb()
    val line = colors.line.toArgb()
    val text = colors.text.toArgb()
    val accent = colors.accent.toArgb()
    val dark = ((bg shr 16 and 255) * 299 + (bg shr 8 and 255) * 587 + (bg and 255) * 114) < 128000
    val worldW = lay.maxX - lay.minX
    val worldH = lay.maxY - lay.minY
    // big memory: a smaller bitmap so it stays light, the drawing scales it back up
    val s = min(1f, sqrt(3_200_000f / (worldW * worldH).coerceAtLeast(1f)))
    val W = ceil(worldW * s).toInt().coerceAtLeast(8)
    val H = ceil(worldH * s).toInt().coerceAtLeast(8)
    val out = IntArray(W * H)
    fun px(x: Int, y: Int, c: Int) { if (x in 0 until W && y in 0 until H) out[y * W + x] = c }
    fun box(x0: Int, y0: Int, x1: Int, y1: Int, c: Int) {
        val a = x0.coerceAtLeast(0); val b = y0.coerceAtLeast(0); val c1 = x1.coerceAtMost(W); val d = y1.coerceAtMost(H)
        for (y in b until d) for (x in a until c1) out[y * W + x] = c
    }
    // sky: a band of night blue above, the theme background at the bottom
    val skyTop = if (dark) mixArgb(bg, 0xFF0A1626.toInt(), 0.8f) else mixArgb(bg, 0xFFAEBED4.toInt(), 0.55f)
    val bands = 24
    for (b in 0 until bands) {
        val f = (b + 1) / bands.toFloat()
        val k = (1f - f) * (1f - f)
        val col = mixArgb(bg, skyTop, k)
        box(0, b * H / bands, W, (b + 1) * H / bands, col)
    }
    // stars and a moon: only in the dark, a few single pixels
    val rnd = java.util.Random(0x574c3fL)
    if (dark) {
        val star = mixArgb(bg, 0xFFDCE8FF.toInt(), 0.55f)
        val starDim = mixArgb(bg, 0xFFDCE8FF.toInt(), 0.28f)
        repeat(140) { val x = rnd.nextInt(W); val y = rnd.nextInt((H * 0.55f).toInt().coerceAtLeast(1)); px(x, y, if (rnd.nextBoolean()) star else starDim) }
        val mx = (W * 0.82f).toInt(); val my = (H * 0.09f).toInt().coerceAtLeast(8)
        val mr = maxOf(4, (6f * s).roundToInt())
        for (y in -mr..mr) for (x in -mr..mr) {
            if (x * x + y * y <= mr * mr) px(mx + x, my + y, mixArgb(bg, 0xFFF2E7C4.toInt(), 0.72f))
            else if (x * x + y * y <= (mr + 2) * (mr + 2)) px(mx + x, my + y, mixArgb(bg, 0xFFF2E7C4.toInt(), 0.22f))
        }
    }
    // a street line under everything, so the city stands on something
    val ground = mixArgb(bg, line, 0.35f)

    val marginX = maxOf(2, (3f * s).roundToInt())
    val marginTop = maxOf(3, (5f * s).roundToInt())
    val marginBottom = maxOf(3, (4f * s).roundToInt())
    val ww = maxOf(2, (3f * s).roundToInt()); val wh = maxOf(3, (4f * s).roundToInt())
    val gapX = maxOf(2, (3f * s).roundToInt()); val gapY = maxOf(2, (3f * s).roundToInt())

    for (i in 0 until lay.n) {
        val kind = lay.g.nodes[i].kind
        val x0 = ((lay.left[i] - lay.minX) * s).roundToInt()
        val y0 = ((lay.top[i] - lay.minY) * s).roundToInt()
        val bw = maxOf(3, (lay.w[i] * s).roundToInt())
        val bh = maxOf(5, (lay.h[i] * s).roundToInt())
        val r = java.util.Random(lay.g.nodes[i].id.hashCode().toLong() * 31 + 7)
        // building tones: three body shades from the theme's line color; bigger buildings are lighter
        val tone = when (kind) { 0 -> 0.82f; 1 -> 0.62f + r.nextInt(2) * 0.08f; else -> 0.42f + r.nextInt(3) * 0.06f }
        val bodyCol = if (dark) mixArgb(bg, line, tone) else mixArgb(bg, line, tone + 0.12f)
        val roofCol = mixArgb(bodyCol, text, if (dark) 0.22f else 0.14f)
        val sideCol = mixArgb(bodyCol, bg, 0.38f)
        box(x0, y0, x0 + bw, y0 + bh, bodyCol)
        // right side in shadow, a lit roof edge on top
        box(x0 + bw - maxOf(1, (2f * s).roundToInt()), y0, x0 + bw, y0 + bh, sideCol)
        box(x0, y0, x0 + bw, y0 + maxOf(1, (2f * s).roundToInt()), roofCol)
        // taller buildings get an antenna with a light
        if (kind != 2 && bh > (60f * s)) {
            val ax = x0 + bw / 2 - maxOf(1, (1.5f * s).roundToInt())
            val ah = maxOf(4, (9f * s).roundToInt())
            box(ax, y0 - ah, ax + maxOf(1, (2f * s).roundToInt()), y0, roofCol)
            box(ax, y0 - ah - maxOf(2, (3f * s).roundToInt()), ax + maxOf(2, (3f * s).roundToInt()), y0 - ah, accent)
        }
        // windows
        val cols = (bw - 2 * marginX + gapX) / (ww + gapX)
        val rows = (bh - marginTop - marginBottom + gapY) / (wh + gapY)
        val litP = when (kind) { 0 -> 0.86f; 1 -> 0.72f; else -> 0.55f }
        if (cols > 0 && rows > 0) {
            val gridW = cols * ww + (cols - 1) * gapX
            val gx0 = x0 + (bw - gridW) / 2
            for (rr in 0 until rows) for (cc in 0 until cols) {
                val wx = gx0 + cc * (ww + gapX)
                val wy = y0 + marginTop + rr * (wh + gapY)
                val col = if (r.nextFloat() < litP) {
                    val g = if (kind == 0 || r.nextFloat() < 0.12f) accent else GLOW[r.nextInt(GLOW.size)]
                    if (r.nextFloat() < 0.28f) mixArgb(bodyCol, g, 0.55f) else g
                } else mixArgb(bodyCol, bg, 0.45f)
                box(wx, wy, wx + ww, wy + wh, col)
            }
        }
        // a door at street level
        if (kind != 2 && bh > 24) {
            val dw = maxOf(2, (4f * s).roundToInt()); val dh = maxOf(3, (6f * s).roundToInt())
            val dx = x0 + (bw - dw) / 2
            box(dx, y0 + bh - dh, dx + dw, y0 + bh, mixArgb(bodyCol, accent, 0.5f))
        }
    }
    // street line at the base of the tallest row of the city
    val groundY = ((lay.maxY - 56f - lay.minY) * s).roundToInt().coerceIn(0, H - 1)
    box(0, groundY, W, groundY + maxOf(1, (2f * s).roundToInt()), ground)

    val bmp = Bitmap.createBitmap(out, W, H, Bitmap.Config.ARGB_8888)
    return CityArt(bmp.asImageBitmap(), s, (worldW * 1f).roundToInt(), (worldH * 1f).roundToInt())
}

/**
 * The city view. Drag to look around, pinch (or the mouse wheel) to zoom, tap a building to light
 * it up with its wires and open that memory. [rev] re-reads the folder.
 */
@Composable
fun MemoryGraphView(
    dir: File,
    seenFile: File,
    rev: Int,
    colors: GraphColors,
    modifier: Modifier = Modifier,
    onSelect: (MemNode?) -> Unit = {},
    onNew: () -> Unit = {},
) {
    val measurer = rememberTextMeasurer()
    var size by remember { mutableStateOf(IntSize.Zero) }
    var graph by remember { mutableStateOf<MemGraph?>(null) }
    // laid-out names, kept between frames
    val labels = remember(graph) { HashMap<Long, TextLayoutResult>() }
    var scale by remember { mutableFloatStateOf(1f) }
    var pan by remember { mutableStateOf(Offset.Zero) }
    var selected by remember { mutableIntStateOf(-1) }
    // rings of new facts need frames; everything else is drawn once or by a draw-phase animation
    var ringWake by remember { mutableIntStateOf(0) }
    var ringTick by remember { mutableIntStateOf(0) }
    val appear = remember { Animatable(0f) }
    val motion = rememberMotionEnabled()
    LaunchedEffect(graph != null) {
        if (graph == null) return@LaunchedEffect
        if (motion) appear.animateTo(1f, tween(560, easing = LinearEasing)) else appear.snapTo(1f)
    }

    LaunchedEffect(rev) {
        val seen = runCatching { seenFile.readLines().toMutableSet() }.getOrDefault(mutableSetOf())
        val first = !seenFile.exists()
        val old = graph?.nodes?.getOrNull(selected)?.id
        val next = MemGraph.read(dir, graph, seen, first)
        selected = if (old == null) -1 else next.nodes.indexOfFirst { it.id == old }
        graph = next
        if (old != null && selected < 0) onSelect(null)
        if (next.nodes.any { it.born > 0 && System.currentTimeMillis() - it.born < 1000 }) onNew()
        runCatching { seenFile.parentFile?.mkdirs(); seenFile.writeText(seen.joinToString("\n")) }
        ringWake++
    }
    // new facts ring for a moment; the loop stops when the last ring is done
    LaunchedEffect(graph, ringWake) {
        val g = graph ?: return@LaunchedEffect
        while (true) {
            val now = System.currentTimeMillis()
            val ringing = g.nodes.any { it.born > 0 && now - it.born < RING_MS }
            if (!ringing) break
            withFrameNanos { }
            ringTick++
        }
    }
    val city = remember(graph) { graph?.let { CityLayout(it) } }
    val art = remember(city, colors.bg, colors.line, colors.accent, colors.text) { city?.let { paintCity(it, colors) } }
    val dens = androidx.compose.ui.platform.LocalDensity.current.density
    // names are laid out and placed in a derived state read only while drawing: a pan, pinch or a new
    // selection recomputes the list in the draw phase and never recomposes the screen. The font size
    // changes in 10% steps and facts show from 1.4x on, so most zoom moves keep the same names.
    val placedState = remember(graph, city, size, dens, colors, labels, measurer) {
        androidx.compose.runtime.derivedStateOf {
            val g = graph; val lay = city
            if (g == null || lay == null) emptyList() else {
                val z = scale
                val f = (z / 0.6f).coerceAtMost(1f).let { (it * 10).roundToInt() / 10f }.coerceAtLeast(0.1f)
                val zoomedIn = z > 1.4f
                val sel = if (selected in g.nodes.indices) selected else -1
                val lit = if (sel >= 0) g.neighbours(sel) else emptyList()
                val cxBase = size.width / 2f; val cyBase = size.height / 2f
                val taken = ArrayList<Rect>()
                val out = ArrayList<CityLabel>(g.nodes.size)
                val order = g.nodes.indices.sortedBy { i -> when { i == sel -> 0; i in lit -> 1; g.nodes[i].kind < 2 -> 2; else -> 3 } }
                for (i in order) {
                    val n = g.nodes[i]
                    if (!(n.kind < 2 || i in lit || zoomedIn || n.born > 0)) continue
                    val sx = cxBase + lay.midX[i] * z
                    val sy = cyBase + lay.base[i] * z + 3f * z.coerceAtMost(1f)
                    val big = i == sel
                    val key = (i.toLong() shl 8) or ((f * 10).toLong() shl 1) or (if (big) 1L else 0L)
                    val t = labels.getOrPut(key) {
                        measurer.measure(
                            n.label, TextStyle(fontSize = (if (n.kind == 2) 11 else if (n.kind == 1) 13 else 14).sp * f),
                            maxLines = if (n.kind == 2 && !big) 1 else 3, overflow = TextOverflow.Ellipsis,
                            constraints = Constraints(maxWidth = ((if (big) 260 else 170) * dens * f).toInt().coerceAtLeast(10)),
                        )
                    }
                    val box = Rect(sx - t.size.width / 2f - 3f, sy - 1f, sx + t.size.width / 2f + 3f, sy + t.size.height + 1f)
                    if (taken.any { it.overlaps(box) }) continue
                    taken += box
                    out += CityLabel(
                        t, sx - t.size.width / 2f, sy,
                        if (n.kind == 2) colors.dim else colors.text,
                        if (sel >= 0 && i !in lit) 0.3f else 1f,
                    )
                }
                out
            }
        }
    }

    fun toWorld(p: Offset) = Offset((p.x - size.width / 2f - pan.x) / scale, (p.y - size.height / 2f - pan.y) / scale)

    Box(
        modifier.fillMaxSize().clipToBounds().onSizeChanged { size = it }
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    var start = Offset.Zero; var moved = false
                    var lastSpan = 0f; var lastCenter = Offset.Zero
                    while (true) {
                        val e = awaitPointerEvent()
                        if (e.type == PointerEventType.Scroll) {
                            val ch = e.changes.first()
                            val f = if (ch.scrollDelta.y > 0) 0.9f else 1.1f
                            val c = ch.position - Offset(size.width / 2f, size.height / 2f)
                            val ns = (scale * f).coerceIn(0.3f, 4f)
                            pan = c - (c - pan) * (ns / scale); scale = ns
                            ch.consume(); continue
                        }
                        val down = e.changes.filter { it.pressed }
                        when {
                            down.size >= 2 -> {
                                val a = down[0].position; val b = down[1].position
                                val span = (a - b).getDistance(); val center = (a + b) / 2f
                                if (lastSpan > 0f) {
                                    val c = center - Offset(size.width / 2f, size.height / 2f)
                                    val ns = (scale * span / lastSpan).coerceIn(0.3f, 4f)
                                    pan = c - (c - pan) * (ns / scale) + (center - lastCenter); scale = ns
                                }
                                lastSpan = span; lastCenter = center; moved = true
                                down.forEach { it.consume() }
                            }
                            down.size == 1 -> {
                                val ch = down[0]
                                lastSpan = 0f
                                if (ch.previousPressed.not()) { start = ch.position; moved = false }
                                else if (ch.positionChanged()) {
                                    val d = ch.position - ch.previousPosition
                                    if ((ch.position - start).getDistance() > 8f) moved = true
                                    pan += d
                                }
                                ch.consume()
                            }
                            else -> {
                                // all fingers up: a short touch without moving is a tap on a building
                                if (e.changes.any { it.previousPressed } && !moved) {
                                    val lay = city
                                    val w = toWorld(start)
                                    val i = lay?.hit(w.x, w.y) ?: -1
                                    selected = if (i == selected) -1 else i
                                    onSelect(graph?.nodes?.getOrNull(selected))
                                }
                                lastSpan = 0f
                            }
                        }
                    }
                }
            },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            ringTick
            val g = graph ?: return@Canvas
            val lay = city ?: return@Canvas
            val p = art ?: return@Canvas
            val a0 = appear.value
            val now = System.currentTimeMillis()
            val sel = if (selected in g.nodes.indices) selected else -1
            val lit = if (sel >= 0) g.neighbours(sel) else emptyList()
            withTransform({ translate(size.width / 2f + pan.x, size.height / 2f + pan.y); scale(scale, scale, Offset.Zero) }) {
                // the city itself: one image, drawn 1:1 in world pixels
                drawImage(
                    p.img, IntOffset.Zero, IntSize(p.img.width, p.img.height),
                    IntOffset(lay.minX.roundToInt(), lay.minY.roundToInt()), IntSize(p.dstW, p.dstH),
                    alpha = a0, filterQuality = FilterQuality.None,
                )
                val w1 = 1f / scale
                // wires between buildings: faint for every link, bright for the lit building
                for ((i, j) in g.links) {
                    val on = sel >= 0 && (i == sel || j == sel)
                    if (on) {
                        drawLine(
                            colors.accent,
                            Offset(lay.midX[i], lay.base[i] - 3f), Offset(lay.midX[j], lay.base[j] - 3f),
                            strokeWidth = 2.4f * w1,
                        )
                    } else {
                        drawLine(
                            colors.line.copy(alpha = 0.7f * a0),
                            Offset(lay.midX[i], lay.base[i] - 3f), Offset(lay.midX[j], lay.base[j] - 3f),
                            strokeWidth = 1.4f * w1,
                        )
                    }
                }
                // the lit building: a soft glow block and a bright outline; its neighbours get a thin line
                if (sel >= 0) {
                    for (i in lit + sel) {
                        if (i !in g.nodes.indices) continue
                        if (i == sel) {
                            drawRect(
                                colors.accent.copy(alpha = 0.22f * a0),
                                Offset(lay.left[i] - 6f, lay.top[i] - 6f), androidx.compose.ui.geometry.Size(lay.w[i] + 12f, lay.h[i] + 12f),
                            )
                            drawRect(
                                colors.accent.copy(alpha = a0),
                                Offset(lay.left[i] - 3f, lay.top[i] - 3f), androidx.compose.ui.geometry.Size(lay.w[i] + 6f, lay.h[i] + 6f),
                                style = Stroke(2.4f * w1),
                            )
                        } else {
                            drawRect(
                                colors.accent.copy(alpha = 0.65f * a0),
                                Offset(lay.left[i] - 2f, lay.top[i] - 2f), androidx.compose.ui.geometry.Size(lay.w[i] + 4f, lay.h[i] + 4f),
                                style = Stroke(1.8f * w1),
                            )
                        }
                    }
                }
                // a new fact: a square ring goes out from its building twice
                for (i in 0 until g.nodes.size) {
                    val n = g.nodes[i]
                    if (n.born <= 0) continue
                    val age = now - n.born
                    if (age !in 0 until RING_MS) continue
                    val k = (age % 1200) / 1200f
                    val grow = 6f + k * 30f
                    drawRect(
                        colors.accent.copy(alpha = (1f - k) * 0.9f * a0),
                        Offset(lay.left[i] - grow, lay.top[i] - grow),
                        androidx.compose.ui.geometry.Size(lay.w[i] + grow * 2f, lay.h[i] + grow * 2f),
                        style = Stroke(2.2f * w1),
                    )
                }
            }
            // names, in screen space: placed ahead of time, so this loop only draws and culls
            val placed = placedState.value
            val px = pan.x; val py = pan.y
            for (l in placed) {
                val sx = l.x + px; val sy = l.y + py
                if (sx < -260 * density || sx > size.width + 260 * density || sy < -60 * density || sy > size.height) continue
                drawText(l.text, color = l.color, topLeft = Offset(sx, sy), alpha = l.alpha * a0)
            }
        }
    }
}

/** A name ready to draw: laid out text, its top-left on screen and its opacity. */
private class CityLabel(val text: TextLayoutResult, val x: Float, val y: Float, val color: Color, val alpha: Float)

private const val RING_MS = 2400L
