package app.str4tus.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.sp
import app.str4tus.ui.theme.Oc
import app.str4tus.ui.theme.rememberMotionEnabled
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/*
 * Memory as a force-directed graph: one node per memory, colored by its group, linked to its group
 * and to related memories, with a central "You" node that every group hangs from. The layout is a
 * real simulation (repulsion between all nodes, springs on links, a weak pull to the center and
 * damping) stepped at a fixed 60 Hz. The draw phase only reads arrays: no allocation, no recomposition.
 * Drag a node to move it, drag the background to pan, pinch to zoom, tap a node to edit it.
 */

class MemNode(val id: String, val label: String, val kind: Int, val file: File?) {
    /** A fact: its shelf's index in the graph. A shelf or "You": -1. */
    var shelf = -1
    /** When it first showed up as new (ms), 0 for an old one. */
    var born = 0L
}

class MemGraph(val nodes: List<MemNode>, val links: List<Pair<Int, Int>>) {
    private val near = Array(nodes.size) { mutableListOf<Int>() }.also { a -> links.forEach { (i, j) -> a[i] += j; a[j] += i } }
    fun neighbours(i: Int): List<Int> = near.getOrNull(i).orEmpty()

    companion object {
        private val stop = setOf(
            "about", "after", "again", "always", "because", "before", "being", "could", "every", "never", "other", "should",
            "their", "there", "these", "thing", "things", "think", "which", "while", "would", "where", "with", "without",
            "который", "которые", "потому", "только", "сейчас", "всегда", "никогда", "можно", "нужно", "через", "после", "перед",
            "очень", "когда", "чтобы", "тоже", "также", "этого", "этой", "этот", "будет", "было", "были",
        )
        private val WORD_RE = Regex("[\\p{L}\\p{N}]{5,}")
        private val LINK_RE = Regex("\\[\\[([^\\]]+)]]")
        private fun words(s: String) = WORD_RE.findAll(s.lowercase()).map { it.value }.filter { it !in stop }.toSet()

        /** Reads the memory folder: "You", one node per shelf, one node per fact. Ids not in [seen] come in as new. */
        fun read(dir: File, seen: MutableSet<String>, firstLook: Boolean): MemGraph {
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
                var slot = 0
                runCatching { f.readLines() }.getOrDefault(emptyList()).map { it.trim() }.filter { it.startsWith("- ") || it.startsWith("* ") }.forEach { line ->
                    val text = line.drop(2).trim()
                    if (text.isEmpty()) return@forEach
                    val fi = nodes.size
                    // the slot number, not the text, so editing a fact keeps its node (no jump, no "new" ring)
                    nodes += MemNode("fact:${f.name}:${slot++}", text, 2, f).also { it.shelf = si }
                    links += si to fi
                    factWords += fi to words(text)
                }
            }
            // [[links]] to a shelf by name (not back to its own shelf, once each)
            factWords.forEach { (fi, _) ->
                val own = nodes[fi].shelf
                val added = HashSet<Int>()
                LINK_RE.findAll(nodes[fi].label).forEach { m ->
                    shelfIndex[m.groupValues[1].lowercase().replace(' ', '-')]?.let { if (it != own && added.add(it)) links += fi to it }
                }
            }
            // facts sharing a rare word: the web between groups (at most 3 per fact, so it stays readable)
            val count = HashMap<String, Int>()
            factWords.forEach { (_, w) -> w.forEach { count[it] = (count[it] ?: 0) + 1 } }
            val per = HashMap<Int, Int>()
            for (a in factWords.indices) for (b in a + 1 until factWords.size) {
                val (ia, wa) = factWords[a]; val (ib, wb) = factWords[b]
                if (nodes[ia].file == nodes[ib].file) continue
                if ((per[ia] ?: 0) >= 3 || (per[ib] ?: 0) >= 3) continue
                if (wa.any { it in wb && (count[it] ?: 0) in 2..4 }) { links += ia to ib; per[ia] = (per[ia] ?: 0) + 1; per[ib] = (per[ib] ?: 0) + 1 }
            }
            val now = System.currentTimeMillis()
            nodes.forEach { n -> n.born = if (!firstLook && n.id !in seen) now else 0L; seen += n.id }
            return MemGraph(nodes, links)
        }
    }
}

@Immutable
class GraphColors(val line: Color, val text: Color, val dim: Color, val accent: Color, val bg: Color)

/** Fixed palette for groups; all colors sit well on the dark background. */
private val NODE_PALETTE = arrayOf(
    Color(0xFFD97757), Color(0xFF5EA0F2), Color(0xFF5CB885), Color(0xFFE0A030),
    Color(0xFFA78BFA), Color(0xFFE58BB5), Color(0xFF4FB8B0), Color(0xFFE5645C),
)

private fun nodeColor(g: MemGraph, i: Int, accent: Color): Color {
    val n = g.nodes[i]
    if (n.kind == 0) return accent
    val group = if (n.kind == 1) n.label else g.nodes.getOrNull(n.shelf)?.label ?: n.label
    return NODE_PALETTE[(group.hashCode() and 0x7fffffff) % NODE_PALETTE.size]
}

private const val STEP = 1f / 60f
private const val REPULSION = 52000f
private const val SPRING_K = 2.2f
private const val GRAVITY = 0.55f
private const val DAMPING = 3.2f
private const val MAX_SPEED = 900f
private const val AMBIENT = 5f
private const val COLLIDE_K = 14f
private const val COLLIDE_PAD = 8f
private const val REPULSE_CUT = 900f * 900f
private const val RING_MS = 2400L

/**
 * The simulation: positions and velocities in flat arrays, stepped at a fixed rate. Repulsion between
 * every pair, springs along links, a weak pull to the center, damping and a tiny ambient drift so
 * the graph never goes completely still. A pinned node (under the finger) stays where it is put.
 */
private class GraphSim(val g: MemGraph, oldPos: Map<String, FloatArray>?) {
    val n = g.nodes.size
    val x = FloatArray(n); val y = FloatArray(n)
    val vx = FloatArray(n); val vy = FloatArray(n)
    val r = FloatArray(n)
    private val ax = FloatArray(n); private val ay = FloatArray(n)
    val linkCount = g.links.size
    val li = IntArray(linkCount); val lj = IntArray(linkCount)
    private val linkLen = FloatArray(linkCount)
    val indexById = HashMap<String, Int>(n * 2)
    var pinned = -1
    private var time = 0f

    /** Snapshot of the current places by id, taken on the main thread before a reload builds the next sim. */
    companion object {
        fun places(sim: GraphSim?): Map<String, FloatArray>? = sim?.let { o ->
            o.indexById.mapValues { (_, j) -> floatArrayOf(o.x[j], o.y[j]) }
        }
    }

    init {
        val factsPerShelf = IntArray(n)
        for (i in 0 until n) {
            val nd = g.nodes[i]
            if (nd.kind == 2 && nd.shelf in 0 until n) factsPerShelf[nd.shelf]++
            indexById[nd.id] = i
        }
        for (i in 0 until n) {
            val nd = g.nodes[i]
            r[i] = when (nd.kind) {
                0 -> 19f
                1 -> 13f + min(4f, nd.label.length * 0.12f) + min(3f, sqrt(factsPerShelf[i].toFloat()) * 1.1f)
                else -> 7.5f + min(3.5f, nd.label.length * 0.035f)
            }
        }
        g.links.forEachIndexed { k, (a, b) ->
            li[k] = a; lj[k] = b
            val ka = g.nodes[a].kind; val kb = g.nodes[b].kind
            linkLen[k] = when { ka == 0 || kb == 0 -> 96f; ka == 1 || kb == 1 -> 58f; else -> 110f }
        }
        // copy old places by id, then seed the rest: "You" in the middle, shelves on a ring, facts around their shelf
        val known = BooleanArray(n)
        if (oldPos != null) {
            for (i in 0 until n) {
                val p = oldPos[g.nodes[i].id] ?: continue
                x[i] = p[0]; y[i] = p[1]; known[i] = true
            }
        }
        val shelfIds = ArrayList<Int>()
        for (i in 0 until n) if (g.nodes[i].kind == 1) shelfIds += i
        val total = shelfIds.size
        shelfIds.forEachIndexed { k, si ->
            if (known[si]) return@forEachIndexed
            val a = -PI.toFloat() / 2f + (2f * PI.toFloat() * k) / max(1, total)
            val rad = 100f + 16f * sqrt(total.toFloat())
            x[si] = cos(a) * rad; y[si] = sin(a) * rad
        }
        val perShelf = IntArray(n)
        for (i in 0 until n) {
            if (known[i]) continue
            val nd = g.nodes[i]
            when (nd.kind) {
                0 -> { x[i] = 0f; y[i] = 0f }
                1 -> { /* seeded above */ }
                else -> {
                    val si = nd.shelf
                    val k = if (si in 0 until n) perShelf[si]++ else i
                    val a = k * 2.39996f
                    val rad = 38f + 9f * sqrt(k + 0.5f)
                    val bx = if (si in 0 until n) x[si] else 0f
                    val by = if (si in 0 until n) y[si] else 0f
                    x[i] = bx + cos(a) * rad; y[i] = by + sin(a) * rad
                }
            }
        }
        val warm = when { oldPos == null -> 220; else -> 0 }
        repeat(warm) { step(STEP) }
    }

    fun step(dt: Float) {
        time += dt
        java.util.Arrays.fill(ax, 0f)
        java.util.Arrays.fill(ay, 0f)
        // repulsion between all pairs, and a soft collision so circles never overlap
        for (i in 0 until n) {
            val xi = x[i]; val yi = y[i]; val ri = r[i]
            for (j in i + 1 until n) {
                var dx = xi - x[j]; var dy = yi - y[j]
                var d2 = dx * dx + dy * dy
                // far pairs barely push: skip them before the square root, so big graphs stay cheap
                if (d2 < 0.01f) { dx = 0.05f + (i % 5) * 0.02f; dy = 0.05f + (j % 5) * 0.02f; d2 = dx * dx + dy * dy }
                if (d2 > REPULSE_CUT) continue
                val d = sqrt(d2)
                val inv = 1f / d
                val ux = dx * inv; val uy = dy * inv
                val f = REPULSION / (d2 + 900f)
                ax[i] += ux * f; ay[i] += uy * f
                ax[j] -= ux * f; ay[j] -= uy * f
                val minD = ri + r[j] + COLLIDE_PAD
                if (d < minD) {
                    val push = (minD - d) * COLLIDE_K
                    ax[i] += ux * push; ay[i] += uy * push
                    ax[j] -= ux * push; ay[j] -= uy * push
                }
            }
        }
        // springs along links
        for (k in 0 until linkCount) {
            val i = li[k]; val j = lj[k]
            val dx = x[j] - x[i]; val dy = y[j] - y[i]
            val d = sqrt(dx * dx + dy * dy).coerceAtLeast(0.1f)
            val f = SPRING_K * (d - linkLen[k]) / d
            val fx = dx * f; val fy = dy * f
            ax[i] += fx; ay[i] += fy
            ax[j] -= fx; ay[j] -= fy
        }
        val damp = exp(-DAMPING * dt)
        for (i in 0 until n) {
            if (i == pinned) { vx[i] = 0f; vy[i] = 0f; continue }
            val ph = i * 1.7f
            vx[i] += (ax[i] - GRAVITY * x[i] + sin(time * 0.6f + ph) * AMBIENT) * dt
            vy[i] += (ay[i] - GRAVITY * y[i] + cos(time * 0.53f + ph * 1.3f) * AMBIENT) * dt
            vx[i] *= damp; vy[i] *= damp
            val sp2 = vx[i] * vx[i] + vy[i] * vy[i]
            if (sp2 > MAX_SPEED * MAX_SPEED) {
                val s = MAX_SPEED / sqrt(sp2)
                vx[i] *= s; vy[i] *= s
            }
            x[i] += vx[i] * dt; y[i] += vy[i] * dt
        }
    }
}

/**
 * The force-directed graph. Drag a node to move it (it stays pinned while you hold it), drag the
 * background to pan, pinch to zoom, tap a node to open its editor. [selectedId] is highlighted and
 * its neighbors stay bright while the rest dims. [rev] re-reads the memory folder.
 */
@Composable
fun MemoryGraphView(
    dir: File,
    seenFile: File,
    rev: Int,
    colors: GraphColors,
    modifier: Modifier = Modifier,
    selectedId: String? = null,
    onSelect: (MemNode?) -> Unit = {},
    onNew: () -> Unit = {},
) {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current.density
    val labelFont = Oc.body
    var size by remember { mutableStateOf(IntSize.Zero) }
    var graph by remember { mutableStateOf<MemGraph?>(null) }
    var sim by remember { mutableStateOf<GraphSim?>(null) }
    var tick by remember { mutableIntStateOf(0) }
    var scale by remember { mutableFloatStateOf(1f) }
    var pan by remember { mutableStateOf(Offset.Zero) }
    var fitted by remember { mutableStateOf(false) }
    val appear = remember { Animatable(0f) }
    val motion = rememberMotionEnabled()
    val currentSim = rememberUpdatedState(sim)
    val currentOnSelect = rememberUpdatedState(onSelect)

    LaunchedEffect(graph != null, motion) {
        if (graph == null) return@LaunchedEffect
        if (motion) appear.animateTo(1f, tween(560, easing = LinearEasing)) else appear.snapTo(1f)
    }
    LaunchedEffect(rev, dir) {
        val seen = runCatching { seenFile.readLines().toMutableSet() }.getOrDefault(mutableSetOf())
        val first = !seenFile.exists()
        // take the old places on the main thread, then read the files and warm the layout off it
        val oldPos = GraphSim.places(sim)
        val next = withContext(Dispatchers.Default) {
            val g = MemGraph.read(dir, seen, first)
            g to GraphSim(g, oldPos)
        }
        graph = next.first
        sim = next.second
        if (next.first.nodes.any { it.born > 0 && System.currentTimeMillis() - it.born < 1000 }) onNew()
        runCatching { seenFile.parentFile?.mkdirs(); seenFile.writeText(seen.joinToString("\n")) }
        tick++
    }
    // fixed 60 Hz simulation: at 120 fps the step runs every other frame, at slow frames it catches up (bounded)
    LaunchedEffect(sim, motion) {
        val s = sim ?: return@LaunchedEffect
        if (!motion) return@LaunchedEffect
        var last = withFrameNanos { it }
        var acc = 0f
        while (true) {
            val now = withFrameNanos { it }
            val dt = ((now - last) / 1_000_000_000f).coerceIn(0f, 0.05f)
            last = now
            acc += dt
            var steps = 0
            while (acc >= STEP && steps < 3) { s.step(STEP); acc -= STEP; steps++ }
            if (steps > 0) tick++
        }
    }
    // fit the whole graph on screen the first time the size is known
    LaunchedEffect(sim, size, fitted) {
        val s = sim ?: return@LaunchedEffect
        if (fitted || size.width == 0 || size.height == 0) return@LaunchedEffect
        var rad = 40f
        for (i in 0 until s.n) rad = max(rad, hypot(s.x[i], s.y[i]) + s.r[i])
        val fit = min(size.width, size.height) * 0.40f / (rad * density)
        scale = fit.coerceIn(0.3f, 1.15f)
        pan = Offset.Zero
        fitted = true
        tick++
    }
    val nodeColors = remember(graph, colors.accent) {
        val g = graph
        if (g == null) emptyArray() else Array(g.nodes.size) { i -> nodeColor(g, i, colors.accent) }
    }
    // names are measured once per graph, at a fixed screen size, and only drawn when zoomed in enough
    val labels = remember(graph, measurer, density, labelFont) {
        val g = graph
        if (g == null) emptyArray() else Array(g.nodes.size) { i ->
            val nd = g.nodes[i]
            val maxW = when (nd.kind) { 0 -> 130; 1 -> 150; else -> 130 } * density
            measurer.measure(
                nd.label,
                TextStyle(fontSize = when (nd.kind) { 0 -> 14.sp; 1 -> 13.sp; else -> 11.sp }, fontFamily = labelFont),
                maxLines = if (nd.kind == 2) 1 else 2,
                overflow = TextOverflow.Ellipsis,
                constraints = Constraints(maxWidth = maxW.roundToInt().coerceAtLeast(10)),
            )
        }
    }

    Box(
        modifier.fillMaxSize().clipToBounds().onSizeChanged { size = it }
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    var mode = 0 // 0 idle, 1 drag node, 2 pan, 3 pinch
                    var startPos = Offset.Zero
                    var moved = false
                    var dragIdx = -1
                    var lastSpan = 0f
                    var lastCenter = Offset.Zero
                    while (true) {
                        val e = awaitPointerEvent()
                        val s = currentSim.value ?: continue
                        if (e.type == PointerEventType.Scroll) {
                            val ch = e.changes.first()
                            val f = if (ch.scrollDelta.y > 0) 0.9f else 1.1f
                            val c = ch.position - Offset(size.width / 2f, size.height / 2f)
                            val old = scale
                            val ns = (old * f).coerceIn(0.25f, 4f)
                            pan = c - (c - pan) * (ns / old)
                            scale = ns
                            ch.consume(); tick++
                            continue
                        }
                        val down = e.changes.filter { it.pressed }
                        when {
                            down.size >= 2 -> {
                                if (dragIdx >= 0) { s.pinned = -1; dragIdx = -1 }
                                mode = 3
                                val a = down[0].position; val b = down[1].position
                                val span = (a - b).getDistance().coerceAtLeast(1f)
                                val center = (a + b) / 2f
                                if (lastSpan > 0f) {
                                    val old = scale
                                    val ns = (old * span / lastSpan).coerceIn(0.25f, 4f)
                                    val c = center - Offset(size.width / 2f, size.height / 2f)
                                    pan = c - (c - pan) * (ns / old) + (center - lastCenter)
                                    scale = ns
                                    tick++
                                }
                                lastSpan = span; lastCenter = center; moved = true
                                down.forEach { it.consume() }
                            }
                            down.size == 1 -> {
                                val ch = down[0]
                                if (!ch.previousPressed) {
                                    lastSpan = 0f
                                    startPos = ch.position; moved = false
                                    // hit test against the current places on screen
                                    val cw = size.width / 2f; val chh = size.height / 2f
                                    val sc = scale * density; val pn = pan
                                    var best = -1; var bestD = Float.MAX_VALUE
                                    for (i in 0 until s.n) {
                                        val nx = cw + pn.x + s.x[i] * sc
                                        val ny = chh + pn.y + s.y[i] * sc
                                        val d = hypot(ch.position.x - nx, ch.position.y - ny)
                                        val hitR = max(s.r[i] * sc + 10f * density, 24f * density)
                                        if (d <= hitR && d < bestD) { best = i; bestD = d }
                                    }
                                    if (best >= 0) { dragIdx = best; s.pinned = best; mode = 1 }
                                    else { dragIdx = -1; mode = 2 }
                                } else {
                                    lastSpan = 0f
                                    if (mode == 3) { mode = 2; startPos = ch.position; moved = true }
                                    if (ch.positionChanged()) {
                                        if ((ch.position - startPos).getDistance() > 8f * density) moved = true
                                        if (mode == 1 && dragIdx >= 0) {
                                            val unit = scale * density
                                            s.x[dragIdx] = (ch.position.x - size.width / 2f - pan.x) / unit
                                            s.y[dragIdx] = (ch.position.y - size.height / 2f - pan.y) / unit
                                            s.vx[dragIdx] = 0f; s.vy[dragIdx] = 0f
                                            tick++
                                        } else if (mode == 2) {
                                            pan += ch.position - ch.previousPosition
                                            tick++
                                        }
                                    }
                                }
                                ch.consume()
                            }
                            else -> {
                                val wasPressed = e.changes.any { it.previousPressed }
                                if (wasPressed) {
                                    if (mode == 1 && dragIdx >= 0) {
                                        s.pinned = -1
                                        if (!moved) currentOnSelect.value(s.g.nodes.getOrNull(dragIdx))
                                    } else if (mode == 2 && !moved) {
                                        currentOnSelect.value(null)
                                    }
                                }
                                dragIdx = -1; mode = 0; lastSpan = 0f; moved = false
                            }
                        }
                    }
                }
            },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            tick
            val a0 = appear.value
            drawRect(colors.bg)
            val s = sim ?: return@Canvas
            val g = s.g
            val labs = labels
            val cols = nodeColors
            if (labs.size != s.n || cols.size != s.n) return@Canvas
            val sc = scale * density
            val px0 = size.width / 2f + pan.x
            val py0 = size.height / 2f + pan.y
            val w = size.width
            val h = size.height
            val sel = if (selectedId == null) -1 else s.indexById[selectedId] ?: -1
            val nearSel = if (sel >= 0) g.neighbours(sel) else emptyList()
            val margin = 90f * density
            val xa = s.x; val ya = s.y
            val edgeW = 1.1f * density
            val hotW = 2.0f * density

            // edges: thin and quiet, bright on the selected node's links
            for (k in 0 until s.linkCount) {
                val i = s.li[k]; val j = s.lj[k]
                val x1 = px0 + xa[i] * sc; val y1 = py0 + ya[i] * sc
                val x2 = px0 + xa[j] * sc; val y2 = py0 + ya[j] * sc
                if ((x1 < -margin && x2 < -margin) || (x1 > w + margin && x2 > w + margin) ||
                    (y1 < -margin && y2 < -margin) || (y1 > h + margin && y2 > h + margin)) continue
                val hot = sel >= 0 && (i == sel || j == sel)
                val alpha = (if (sel < 0) 0.32f else if (hot) 0.95f else 0.10f) * a0
                drawLine(
                    if (hot) colors.accent else colors.line,
                    Offset(x1, y1), Offset(x2, y2),
                    strokeWidth = if (hot) hotW else edgeW, alpha = alpha,
                )
            }

            // nodes: filled circles with a soft highlight, a ring for selected, dragged and new ones
            val nodeStroke = 2.2f * density
            val now = System.currentTimeMillis()
            for (i in 0 until s.n) {
                val sx = px0 + xa[i] * sc
                val sy = py0 + ya[i] * sc
                val rr = s.r[i] * sc
                if (sx < -rr - margin || sx > w + rr + margin || sy < -rr - margin || sy > h + rr + margin) continue
                val nd = g.nodes[i]
                val dimmed = sel >= 0 && i != sel && i !in nearSel
                val a = if (dimmed) 0.28f else 1f
                if (i == s.pinned) drawCircle(colors.text, rr + 4f * density, Offset(sx, sy), style = Stroke(nodeStroke * 0.8f), alpha = 0.7f * a0)
                drawCircle(cols[i], rr, Offset(sx, sy), alpha = a * a0)
                drawCircle(Color.White, rr * 0.40f, Offset(sx - rr * 0.28f, sy - rr * 0.30f), alpha = 0.10f * a * a0)
                if (i == sel) {
                    drawCircle(colors.accent, rr + 5f * density, Offset(sx, sy), style = Stroke(nodeStroke), alpha = 0.95f * a0)
                } else if (sel >= 0 && i in nearSel) {
                    drawCircle(cols[i], rr + 3.5f * density, Offset(sx, sy), style = Stroke(nodeStroke * 0.7f), alpha = 0.65f * a0)
                }
                if (nd.born > 0) {
                    val age = now - nd.born
                    if (age in 0 until RING_MS) {
                        val k = (age % 1200) / 1200f
                        drawCircle(colors.accent, rr + (6f + k * 28f) * density, Offset(sx, sy), style = Stroke(nodeStroke * 0.8f), alpha = (1f - k) * 0.8f * a0)
                    }
                }
                // label under the node: fades in with zoom, facts show only when zoomed in
                val threshold = when (nd.kind) { 0 -> 0.22f; 1 -> 0.42f; else -> 0.80f }
                val fade = ((scale - threshold) / 0.16f).coerceIn(0f, 1f)
                val la = (if (i == sel) 1f else fade) * (if (dimmed) 0.35f else 1f) * a0
                if (la > 0.02f) {
                    val lay = labs[i]
                    val lw = lay.size.width
                    val lh = lay.size.height
                    val lx = sx - lw / 2f
                    val ly = sy + rr + 4f * density
                    if (lx + lw > -12f && lx < w + 12f && ly + lh > -12f && ly < h + 12f) {
                        drawText(
                            lay, topLeft = Offset(lx, ly),
                            color = if (i == sel) colors.text else if (nd.kind == 2) colors.dim else colors.text,
                            alpha = la,
                        )
                    }
                }
            }
        }
    }
}
