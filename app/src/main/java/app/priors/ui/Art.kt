package app.priors.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import app.priors.model.EffectSize
import app.priors.model.Finding
import app.priors.model.Forest
import app.priors.model.LearningPath
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

// ---------- statistics used by the effect-size panel ----------

/** Standard normal CDF (Abramowitz and Stegun 26.2.17, error below 1e-7). */
fun phi(x: Double): Double {
    val t = 1.0 / (1.0 + 0.2316419 * abs(x))
    val d = 0.3989422804014327 * exp(-x * x / 2)
    val p = d * t * (0.319381530 + t * (-0.356563782 + t * (1.781477937 + t * (-1.821255978 + t * 1.330274429))))
    return if (x > 0) 1 - p else p
}

fun dOf(es: EffectSize): Double = if (es.kind == "r") {
    val r = es.value.coerceIn(-0.99, 0.99)
    2 * r / sqrt(1 - r * r)
} else es.value

fun rOf(d: Double): Double = d / sqrt(d * d + 4)

fun pct(x: Double): String = "${(x * 100).roundToInt()}%"

fun fmt(x: Double, digits: Int = 2): String {
    val s = String.format(java.util.Locale.US, "%.${digits}f", x)
    return s.replace("-", "−")
}

private fun gauss(r: Random): Double {
    val u = max(1e-9, r.nextDouble())
    val v = r.nextDouble()
    return sqrt(-2.0 * ln(u)) * cos(2 * Math.PI * v)
}

private fun pdf(x: Double): Double = 0.3989422804014327 * exp(-x * x / 2)

// ---------- drawing primitives ----------

private fun DrawScope.curvePair(d: Double, color: Color, base: Color, stroke: Float, alpha: Float = 1f, dashed: Boolean = false) {
    val dd = abs(d).coerceAtMost(3.0)
    val lo = -3.3
    val hi = 3.3 + dd
    val w = size.width
    val h = size.height
    val padX = w * 0.05f
    val baseY = h * 0.86f
    val top = h * 0.16f
    fun px(v: Double) = padX + ((v - lo) / (hi - lo) * (w - 2 * padX)).toFloat()
    fun py(v: Double) = baseY - (pdf(v) / 0.3989423 * (baseY - top)).toFloat()
    fun curve(mu: Double, closed: Boolean): Path {
        val path = Path()
        val steps = 72
        for (i in 0..steps) {
            val x = lo + (hi - lo) * i / steps
            val X = px(x)
            val Y = py(x - mu)
            if (i == 0) {
                if (closed) { path.moveTo(X, baseY); path.lineTo(X, Y) } else path.moveTo(X, Y)
            } else path.lineTo(X, Y)
        }
        if (closed) { path.lineTo(px(hi), baseY); path.close() }
        return path
    }
    val effect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(stroke * 3, stroke * 2.5f)) else null
    if (!dashed) {
        drawPath(curve(0.0, true), base.copy(alpha = 0.16f * alpha))
        drawPath(curve(dd, true), color.copy(alpha = 0.24f * alpha))
    }
    drawPath(curve(0.0, false), base.copy(alpha = 0.9f * alpha), style = Stroke(width = stroke, pathEffect = effect))
    drawPath(curve(dd, false), color.copy(alpha = alpha), style = Stroke(width = stroke, pathEffect = effect))
    if (!dashed) drawLine(base.copy(alpha = 0.5f), Offset(padX, baseY), Offset(w - padX, baseY), strokeWidth = stroke * 0.7f)
}

private fun DrawScope.forestMini(f: Forest, color: Color, base: Color, stroke: Float) {
    val smd = f.kind == "SMD"
    val vals = f.rows.flatMap { listOfNotNull(it.lo, it.est, it.hi) } + (if (smd) 0.0 else 1.0)
    val tf: (Double) -> Double = if (smd) { v -> v } else { v -> ln(v) }
    var a = tf(vals.minOrNull() ?: 0.5)
    var b = tf(vals.maxOrNull() ?: 2.0)
    val pad = max(b - a, 0.3) * 0.18
    a -= pad; b += pad
    val w = size.width
    val h = size.height
    fun px(v: Double) = (w * 0.1f) + ((tf(v) - a) / (b - a) * w * 0.8f).toFloat()
    val nx = px(if (smd) 0.0 else 1.0)
    drawLine(base.copy(alpha = 0.7f), Offset(nx, h * 0.12f), Offset(nx, h * 0.88f), strokeWidth = stroke * 0.8f,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(stroke * 2, stroke * 2)))
    val n = f.rows.size
    f.rows.forEachIndexed { i, r ->
        val y = h * (0.2f + 0.6f * (if (n == 1) 0.5f else i / (n - 1f)))
        val lo = r.lo
        val hi = r.hi
        if (lo != null && hi != null) {
            drawLine(color, Offset(px(lo), y), Offset(px(hi), y), strokeWidth = stroke * 1.2f, cap = StrokeCap.Round)
        }
        drawCircle(color, radius = stroke * 2.2f, center = Offset(px(r.est), y))
    }
}

private fun DrawScope.scatterMotif(rnd: Random, color: Color, base: Color, stroke: Float) {
    val rho = 0.25 + rnd.nextDouble() * 0.5
    val w = size.width
    val h = size.height
    fun px(x: Double) = (w * 0.5f + (x / 3.0 * w * 0.42f).toFloat())
    fun py(y: Double) = (h * 0.5f - (y / 3.0 * h * 0.40f).toFloat())
    repeat(54) {
        val x = gauss(rnd).coerceIn(-2.8, 2.8)
        val y = (rho * x + sqrt(1 - rho * rho) * gauss(rnd)).coerceIn(-2.8, 2.8)
        drawCircle(color.copy(alpha = 0.55f), radius = stroke * 1.25f, center = Offset(px(x), py(y)))
    }
    drawLine(base, Offset(px(-2.8), py(-2.8 * rho)), Offset(px(2.8), py(2.8 * rho)), strokeWidth = stroke, cap = StrokeCap.Round)
}

private fun DrawScope.histogramMotif(rnd: Random, color: Color, base: Color, stroke: Float) {
    val bins = 15
    val w = size.width
    val h = size.height
    val bw = w * 0.84f / bins
    val shift = rnd.nextDouble() * 0.8 - 0.4
    for (i in 0 until bins) {
        val x = -3.0 + 6.0 * (i + 0.5) / bins
        val v = pdf(x - shift) / 0.3989 * (0.85 + rnd.nextDouble() * 0.3)
        val bh = (v * h * 0.66f).toFloat()
        val left = w * 0.08f + i * bw
        drawRect(color.copy(alpha = 0.22f + 0.5f * v.toFloat().coerceAtMost(1f)), topLeft = Offset(left + bw * 0.12f, h * 0.84f - bh),
            size = androidx.compose.ui.geometry.Size(bw * 0.76f, bh))
    }
    drawLine(base.copy(alpha = 0.6f), Offset(w * 0.06f, h * 0.84f), Offset(w * 0.94f, h * 0.84f), strokeWidth = stroke * 0.7f)
}

private fun DrawScope.iconArrayMotif(rnd: Random, color: Color, base: Color, stroke: Float) {
    val cols = 14
    val rows = 6
    val filled = 3 + rnd.nextInt(14)
    val w = size.width
    val h = size.height
    val cell = min(w * 0.86f / cols, h * 0.8f / rows)
    val x0 = (w - cell * cols) / 2
    val y0 = (h - cell * rows) / 2
    val chosen = (0 until cols * rows).shuffled(rnd).take(filled).toSet()
    for (r in 0 until rows) for (c in 0 until cols) {
        val idx = r * cols + c
        val center = Offset(x0 + cell * (c + 0.5f), y0 + cell * (r + 0.5f))
        if (idx in chosen) drawCircle(color, radius = cell * 0.32f, center = center)
        else drawCircle(base.copy(alpha = 0.35f), radius = cell * 0.30f, center = center, style = Stroke(width = stroke * 0.7f))
    }
}

private fun DrawScope.waveMotif(rnd: Random, color: Color, base: Color, stroke: Float) {
    val w = size.width
    val h = size.height
    val lines = 7
    val phase = rnd.nextDouble() * 6.28
    val freq = 1.2 + rnd.nextDouble() * 1.4
    for (k in 0 until lines) {
        val path = Path()
        val amp = h * (0.03f + 0.07f * (1f - abs(k - lines / 2f) / (lines / 2f)))
        val yBase = h * (0.18f + 0.64f * k / (lines - 1f))
        for (i in 0..60) {
            val x = w * i / 60f
            val y = yBase + amp * sin(phase + freq * 6.28 * i / 60.0 + k * 0.5).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, if (k == lines / 2) color else base.copy(alpha = 0.35f), style = Stroke(width = if (k == lines / 2) stroke * 1.4f else stroke * 0.8f))
    }
}

private fun DrawScope.motif(seed: Int, kind: Int, color: Color, base: Color, stroke: Float) {
    val rnd = Random(seed)
    when (kind) {
        0 -> scatterMotif(rnd, color, base, stroke)
        1 -> histogramMotif(rnd, color, base, stroke)
        2 -> iconArrayMotif(rnd, color, base, stroke)
        else -> waveMotif(rnd, color, base, stroke)
    }
}

/** Generative cover for a finding: its effect-size curves or forest plot when it has one, otherwise a seeded motif. */
@Composable
fun CoverArt(f: Finding, modifier: Modifier = Modifier, strokeDp: Float = 2f) {
    val p = pal
    val c = areaColor(f.area, p.dark)
    val bg = lerp(p.surface, c, if (p.dark) 0.14f else 0.09f)
    val base = lerp(p.faint, p.ink, 0.25f)
    Canvas(modifier.background(bg)) {
        val stroke = strokeDp.dp.toPx()
        val es = f.es
        val forest = f.forest
        when {
            f.area == "revised" && es == null && forest == null -> {
                curvePair(1.1, c, base, stroke, alpha = 0.5f, dashed = true)
                curvePair(0.12, c, base, stroke)
            }
            es != null -> curvePair(dOf(es), c, base, stroke)
            forest != null && forest.rows.isNotEmpty() -> forestMini(forest, c, base, stroke)
            else -> {
                val h = f.id.hashCode()
                motif(h, Math.floorMod(h, 4), c, base, stroke)
            }
        }
    }
}

@Composable
fun PathArt(path: LearningPath, modifier: Modifier = Modifier) {
    val p = pal
    val c = areaColor(path.area, p.dark)
    val bg = lerp(p.surface, c, if (p.dark) 0.18f else 0.12f)
    val base = lerp(p.faint, p.ink, 0.2f)
    Canvas(modifier.background(bg)) {
        val stroke = 2.dp.toPx()
        val h = path.id.hashCode()
        motif(h, Math.floorMod(h / 7, 4), c, base, stroke)
    }
}

/** The two distributions behind a standardised effect, with the translations a reader can use. */
@Composable
fun EffectPanel(es: EffectSize, color: Color, modifier: Modifier = Modifier) {
    val p = pal
    val t = type
    val d = dOf(es)
    val ad = abs(d)
    val cl = phi(ad / sqrt(2.0))
    val u3 = phi(ad)
    val overlap = 2 * phi(-ad / 2)
    val r = rOf(ad)
    Column(modifier) {
        Canvas(Modifier.fillMaxWidth().height(120.dp)) {
            curvePair(d, color, lerp(p.faint, p.ink, 0.25f), 2.dp.toPx())
        }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)) {
            Spacer(Modifier.size(10.dp).background(p.faint, CircleShape))
            Text("  comparison group", style = t.tiny, color = p.muted)
            Spacer(Modifier.width(14.dp))
            Spacer(Modifier.size(10.dp).background(color, CircleShape))
            Text("  group with the effect", style = t.tiny, color = p.muted)
        }
        val first = if (es.kind == "r") "r = ${fmt(es.value)}, shown as d = ${fmt(d)}" else "${if (es.kind == "g") "g" else "d"} = ${fmt(es.value)}"
        StatLine(first, "Standardised difference between the groups, in standard deviations")
        StatLine(pct(cl), "Chance that a random person from the group with the effect scores better than a random person from the comparison group (50% means no difference)")
        StatLine(pct(u3), "Share of the group with the effect above the comparison group's average (50% means no difference)")
        StatLine(pct(overlap), "Overlap between the two distributions")
        if (es.kind != "r") StatLine("r = ${fmt(r)}", "The same effect expressed as a correlation")
        if (ad >= 0.1) {
            val nnt = 1.0 / (2 * cl - 1)
            StatLine(if (nnt < 100) fmt(nnt, 1) else "${nnt.roundToInt()}", "Number needed to treat for one extra good outcome, by Kraemer's conversion; a rough guide only")
        }
    }
}

@Composable
private fun StatLine(value: String, label: String) {
    val p = pal
    val t = type
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.Top) {
        Text(value, style = t.uiStrong, color = p.ink, modifier = Modifier.width(112.dp))
        Text(label, style = t.uiS, color = p.muted, modifier = Modifier.weight(1f))
    }
}

private fun niceTicks(a: Double, b: Double, log: Boolean): List<Double> {
    if (log) {
        val cands = listOf(0.05, 0.1, 0.2, 0.25, 0.33, 0.5, 0.67, 0.75, 1.0, 1.25, 1.5, 2.0, 3.0, 4.0, 5.0, 8.0, 10.0, 20.0)
        val inside = cands.filter { ln(it) in a..b }
        if (inside.size <= 5) return inside
        val keep = mutableListOf(1.0)
        val step = inside.size / 4.0
        var i = 0.0
        while (i < inside.size) { keep.add(inside[i.toInt()]); i += step }
        keep.add(inside.last())
        return keep.distinct().sorted()
    }
    val span = b - a
    val step = when { span > 3 -> 1.0; span > 1.5 -> 0.5; span > 0.6 -> 0.25; else -> 0.1 }
    val out = mutableListOf<Double>()
    var v = Math.ceil(a / step) * step
    while (v <= b + 1e-9) { out.add(if (abs(v) < 1e-9) 0.0 else v); v += step }
    return out
}

private fun tickLabel(v: Double, log: Boolean): String = when {
    !log -> fmt(v, if (abs(v * 4 - Math.round(v * 4)) < 1e-6 && abs(v * 2 - Math.round(v * 2)) > 1e-6) 2 else 1)
    v >= 1 && abs(v - Math.round(v)) < 1e-9 -> v.roundToInt().toString()
    else -> fmt(v, 2).trimEnd('0').trimEnd('.')
}

fun forestKindName(kind: String): String = when (kind) {
    "RR" -> "Risk ratio"
    "HR" -> "Hazard ratio"
    "OR" -> "Odds ratio"
    "SMD" -> "Standardised mean difference"
    else -> kind
}

/** A forest plot: each row an estimate with its 95% interval, on a log scale for ratios. */
@OptIn(ExperimentalTextApi::class)
@Composable
fun ForestPlot(forest: Forest, color: Color, modifier: Modifier = Modifier) {
    val p = pal
    val t = type
    val smd = forest.kind == "SMD"
    val tf: (Double) -> Double = if (smd) { v -> v } else { v -> ln(v) }
    val vals = forest.rows.flatMap { listOfNotNull(it.lo, it.est, it.hi) } + (if (smd) 0.0 else 1.0)
    var a = tf(vals.minOrNull() ?: 0.5)
    var b = tf(vals.maxOrNull() ?: 2.0)
    val pad = max(b - a, if (smd) 0.4 else 0.3) * 0.12
    a -= pad
    b += pad
    val ticks = niceTicks(a, b, !smd)
    val measurer = rememberTextMeasurer()
    val tickStyle = t.tiny.copy(color = p.faint)
    val nullValue = if (smd) 0.0 else 1.0
    Column(modifier) {
        forest.rows.forEach { r ->
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(0.46f).padding(end = 10.dp)) {
                    Text(r.label, style = t.uiS, color = p.ink)
                    val ci = if (r.lo != null && r.hi != null) "  [${fmt(r.lo)}, ${fmt(r.hi)}]" else ""
                    Text(fmt(r.est) + ci, style = t.tiny, color = p.muted)
                }
                Canvas(Modifier.weight(0.54f).height(34.dp)) {
                    val w = size.width
                    fun px(v: Double) = ((tf(v) - a) / (b - a) * w).toFloat()
                    val nx = px(nullValue)
                    drawLine(p.faint, Offset(nx, 0f), Offset(nx, size.height), strokeWidth = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx())))
                    val cy = size.height / 2
                    val lo = r.lo
                    val hi = r.hi
                    if (lo != null && hi != null) {
                        drawLine(color, Offset(px(lo), cy), Offset(px(hi), cy), strokeWidth = 2.5.dp.toPx(), cap = StrokeCap.Round)
                    }
                    drawCircle(p.surface, radius = 6.5.dp.toPx(), center = Offset(px(r.est), cy))
                    drawCircle(color, radius = 5.dp.toPx(), center = Offset(px(r.est), cy))
                }
            }
        }
        Row(Modifier.fillMaxWidth()) {
            Spacer(Modifier.weight(0.46f))
            Canvas(Modifier.weight(0.54f).height(26.dp)) {
                val w = size.width
                drawLine(p.line, Offset(0f, 1f), Offset(w, 1f), strokeWidth = 1.dp.toPx())
                ticks.forEach { v ->
                    val x = ((tf(v) - a) / (b - a) * w).toFloat()
                    drawLine(p.faint, Offset(x, 0f), Offset(x, 4.dp.toPx()), strokeWidth = 1.dp.toPx())
                    val layout = measurer.measure(AnnotatedString(tickLabel(v, !smd)), style = tickStyle)
                    val lx = (x - layout.size.width / 2f).coerceIn(0f, w - layout.size.width)
                    drawText(layout, topLeft = Offset(lx, 6.dp.toPx()))
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            forestKindName(forest.kind) + (if (forest.note.isNotBlank()) ", " + forest.note else "") +
                ". Dots are estimates, lines 95% confidence intervals; the dashed line marks no difference" +
                (if (smd) "." else " (a ratio of 1)."),
            style = t.uiS, color = p.muted,
        )
    }
}

/** Evidence grade as signal bars: four for strong, three moderate, two limited; contested alternates. */
@Composable
fun GradeBars(grade: String, color: Color, modifier: Modifier = Modifier) {
    val p = pal
    Canvas(modifier.size(width = 22.dp, height = 16.dp)) {
        val bw = size.width / 4f * 0.62f
        val gap = size.width / 4f * 0.38f
        val filled: (Int) -> Boolean = when (grade) {
            "A" -> { _ -> true }
            "B" -> { i -> i < 3 }
            "C" -> { i -> i < 2 }
            else -> { i -> i % 2 == 0 }
        }
        for (i in 0 until 4) {
            val bh = size.height * (0.4f + 0.2f * i)
            val left = i * (bw + gap)
            val tl = Offset(left, size.height - bh)
            val sz = androidx.compose.ui.geometry.Size(bw, bh)
            if (filled(i)) drawRect(color, topLeft = tl, size = sz)
            else drawRect(p.faint.copy(alpha = 0.45f), topLeft = tl, size = sz)
        }
    }
}

fun gradeName(g: String): String = when (g) {
    "A" -> "Strong"
    "B" -> "Moderate"
    "C" -> "Limited"
    else -> "Contested"
}

fun gradeMeaning(g: String): String = when (g) {
    "A" -> "Meta-analyses, large preregistered replications or large trials agree."
    "B" -> "Good evidence with real limits: observational, short, unblinded or heterogeneous."
    "C" -> "Few or small studies, or a model-based estimate. Provisional."
    else -> "Qualified researchers disagree, or the evidence conflicts."
}

@Composable
fun gradeColor(g: String): Color {
    val p = pal
    return when (g) {
        "A" -> p.good
        "B" -> p.accent
        "C" -> p.warn
        else -> p.bad
    }
}
