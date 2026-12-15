package com.hypatia.kawalees.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.sp
import com.hypatia.kawalees.data.Person
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** The character in the middle, the people in its life around it, edges coloured by relation. */
@Composable
fun NetworkGraph(
    center: String, people: List<Person>, selected: String?,
    onSelect: (String?) -> Unit, modifier: Modifier = Modifier,
) {
    val tm = rememberTextMeasurer()
    val cs = MaterialTheme.colorScheme
    val dens = LocalDensity.current.density
    val stage = pal().stage
    val pulse by rememberInfiniteTransition(label = "pulse").animateFloat(
        1f, 1.14f, infiniteRepeatable(tween(1200), RepeatMode.Reverse), label = "pulse",
    )
    val lastId = people.lastOrNull()?.id
    val pop = remember(lastId) { Animatable(0f) }
    LaunchedEffect(lastId) { pop.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessLow)) }
    var sz by remember { mutableStateOf(IntSize.Zero) }

    fun points(w: Float, h: Float): List<Offset> {
        val n = people.size
        val r = max(70f * dens, min(w, h) / 2f - 62f * dens)
        return List(n) { i ->
            val a = -PI / 2 + i * 2 * PI / n + (if (n == 2) PI / 2 else 0.0)
            Offset(w / 2 + r * cos(a).toFloat(), h / 2 + r * sin(a).toFloat() * 0.88f)
        }
    }

    Canvas(
        modifier
            .onSizeChanged { sz = it }
            .pointerInput(people, selected) {
                detectTapGestures { pos ->
                    val pts = points(sz.width.toFloat(), sz.height.toFloat())
                    val hit = pts.indexOfFirst { (it - pos).getDistance() < 36f * dens }
                    onSelect(if (hit >= 0) people[hit].id else null)
                }
            }
    ) {
        val c = Offset(size.width / 2, size.height / 2)
        val pts = points(size.width, size.height)
        val glow = size.minDimension * 0.6f
        drawCircle(Brush.radialGradient(listOf(cs.primary.copy(alpha = 0.14f), Color.Transparent), c, glow), glow, c)

        fun label(t: TextLayoutResult, at: Offset, bg: Color, alpha: Float) {
            val pad = 5f * dens
            drawRoundRect(
                bg.copy(alpha = 0.88f * alpha),
                topLeft = Offset(at.x - t.size.width / 2f - pad, at.y - t.size.height / 2f),
                size = Size(t.size.width + pad * 2, t.size.height.toFloat()),
                cornerRadius = CornerRadius(8f * dens),
            )
            drawText(t, topLeft = Offset(at.x - t.size.width / 2f, at.y - t.size.height / 2f), alpha = alpha)
        }

        // edges
        people.forEachIndexed { i, p ->
            val rel = relOf(p.rel)
            val e = pts[i]
            val a = if (selected != null && selected != p.id) 0.18f else 1f
            val k = if (p.id == lastId) pop.value.coerceIn(0f, 1f) else 1f
            val m = Offset((c.x + e.x) / 2 + (e.y - c.y) * 0.12f, (c.y + e.y) / 2 - (e.x - c.x) * 0.12f)
            val path = Path().apply { moveTo(c.x, c.y); quadraticBezierTo(m.x, m.y, e.x, e.y) }
            drawPath(
                path, rel.color.copy(alpha = a * k),
                style = Stroke(
                    3f * dens, cap = StrokeCap.Round,
                    pathEffect = if (p.rel == "foe") PathEffect.dashPathEffect(floatArrayOf(10f * dens, 8f * dens)) else null,
                ),
            )
            val t = tm.measure(rel.label, TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Bold, color = rel.color))
            label(t, m, cs.surfaceVariant, a * k)
        }

        // centre
        drawCircle(stage.copy(alpha = 0.25f), 48f * dens * pulse, c)
        drawCircle(stage, 38f * dens, c)
        val ct = tm.measure(
            center.ifBlank { "الشخصية" },
            TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White, textAlign = TextAlign.Center),
            overflow = TextOverflow.Ellipsis, maxLines = 2,
            constraints = Constraints(maxWidth = (68f * dens).toInt()),
        )
        drawText(ct, topLeft = Offset(c.x - ct.size.width / 2f, c.y - ct.size.height / 2f))

        // nodes
        people.forEachIndexed { i, p ->
            val rel = relOf(p.rel)
            val e = pts[i]
            val a = if (selected != null && selected != p.id) 0.25f else 1f
            val k = if (p.id == lastId) pop.value else 1f
            val sel = selected == p.id
            drawCircle(rel.color.copy(alpha = (if (sel) 0.4f else 0.22f) * a), (if (sel) 31f else 26f) * dens * k, e)
            drawCircle(rel.color.copy(alpha = a), 17f * dens * k, e)
            val ini = tm.measure(p.name.take(1), TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White))
            drawText(ini, topLeft = Offset(e.x - ini.size.width / 2f, e.y - ini.size.height / 2f), alpha = a * k.coerceIn(0f, 1f))
            val nt = tm.measure(
                p.name, TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = cs.onSurface),
                overflow = TextOverflow.Ellipsis, maxLines = 1,
                constraints = Constraints(maxWidth = (96f * dens).toInt()),
            )
            label(nt, Offset(e.x, e.y + 40f * dens), cs.surfaceVariant, a * k.coerceIn(0f, 1f))
        }

        if (people.isEmpty()) {
            val h = tm.measure("العلاقات هتظهر هنا", TextStyle(fontSize = 14.sp, color = cs.onSurfaceVariant))
            drawText(h, topLeft = Offset(c.x - h.size.width / 2f, c.y + 64f * dens))
        }
    }
}
