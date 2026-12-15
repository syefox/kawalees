@file:OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)

package com.hypatia.kawalees.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hypatia.kawalees.AppViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

fun splitTags(s: String): List<String> =
    s.split(Regex("[,،\\n]+")).map { it.trim() }.filter { it.isNotEmpty() }.distinct()

/** Do a destructive change, play the delete sound and offer "تراجع" in a snackbar. */
fun undoable(scope: CoroutineScope, snack: SnackbarHostState, vm: AppViewModel, msg: String, action: () -> Unit) {
    val snap = vm.snapshot()
    action()
    Sfx.del()
    scope.launch {
        snack.currentSnackbarData?.dismiss()
        if (snack.showSnackbar(msg, actionLabel = "تراجع", duration = SnackbarDuration.Short) == SnackbarResult.ActionPerformed) {
            vm.restore(snap); Sfx.add()
        }
    }
}

/** A coloured strip on the start edge (right side in Arabic). */
fun Modifier.startStripe(color: Color, width: Float = 6f): Modifier = drawBehind {
    val w = width * density
    val x = if (layoutDirection == LayoutDirection.Rtl) size.width - w else 0f
    drawRect(color, topLeft = Offset(x, 0f), size = Size(w, size.height))
}

@Composable
fun SoundButton(on: Boolean, tint: Color = LocalContentColor.current, onToggle: () -> Unit) {
    IconButton(onClick = { onToggle(); Sfx.edit() }) {
        Icon(if (on) Icons.Default.MusicNote else Icons.Default.MusicOff, if (on) "اقفل الصوت" else "شغّل الصوت", tint = tint)
    }
}

@Composable
fun SectionTitle(title: String, sub: String) {
    Column(Modifier.padding(top = 12.dp)) {
        Text(title, fontSize = 26.sp, fontWeight = FontWeight.Bold, lineHeight = 30.sp)
        Text(sub, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
    }
}

@Composable
fun PillChip(text: String, color: Color, onClick: () -> Unit, onRemove: () -> Unit) {
    val scale = remember { Animatable(0.4f) }
    LaunchedEffect(Unit) { scale.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMediumLow)) }
    Surface(
        shape = RoundedCornerShape(50),
        color = color.copy(alpha = 0.16f),
        border = BorderStroke(1.5.dp, color.copy(alpha = 0.6f)),
        modifier = Modifier.graphicsLayer { scaleX = scale.value; scaleY = scale.value },
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text,
                Modifier
                    .clickable(onClick = onClick)
                    .padding(start = 12.dp, end = 2.dp, top = 7.dp, bottom = 7.dp),
                fontWeight = FontWeight.SemiBold, fontSize = 15.sp,
            )
            IconButton(onClick = onRemove, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Default.Close, "امسح $text", Modifier.size(16.dp))
            }
        }
    }
}

@Composable
fun SugChip(text: String, color: Color, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = Color.Transparent,
        border = BorderStroke(1.dp, color.copy(alpha = 0.5f)),
    ) {
        Text("+ $text", Modifier.padding(horizontal = 12.dp, vertical = 6.dp), fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun TagInput(color: Color, hint: String, compact: Boolean = false, onAdd: (List<String>) -> Unit) {
    var v by remember { mutableStateOf("") }
    val submit = {
        val parts = splitTags(v)
        if (parts.isNotEmpty()) onAdd(parts)
        v = ""
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = v, onValueChange = { v = it },
            modifier = Modifier.weight(1f),
            placeholder = { Text(hint, fontSize = 14.sp) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { submit() }),
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = color, cursorColor = color),
        )
        FilledIconButton(
            onClick = { submit() },
            modifier = Modifier.size(if (compact) 46.dp else 54.dp),
            shape = RoundedCornerShape(12.dp),
            colors = IconButtonDefaults.filledIconButtonColors(containerColor = color, contentColor = Color.White),
        ) { Icon(Icons.Default.Add, "ضيف") }
    }
}

/** One of the three columns: psychological / physical / social. */
@Composable
fun DimCard(
    d: Dim, tags: List<String>, smart: List<Traits.Sug>, showSug: Boolean, modifier: Modifier,
    onAdd: (List<String>) -> Unit, onRemove: (String) -> Unit, onEdit: (String, String) -> Unit,
) {
    var editing by remember { mutableStateOf<String?>(null) }
    val cs = MaterialTheme.colorScheme
    Card(
        modifier, shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = cs.surfaceVariant),
        border = BorderStroke(1.dp, cs.outlineVariant),
    ) {
        Box(Modifier.fillMaxWidth().background(d.color).padding(16.dp)) {
            Column(Modifier.padding(end = 44.dp)) {
                Text(d.title, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text(d.sub, color = Color.White.copy(alpha = 0.9f), fontSize = 13.sp)
            }
            Surface(Modifier.align(Alignment.TopEnd), shape = RoundedCornerShape(50), color = Color.Black.copy(alpha = 0.22f)) {
                Text("${tags.size}", Modifier.padding(horizontal = 12.dp, vertical = 2.dp), color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
        Column(Modifier.padding(14.dp).animateContentSize()) {
            TagInput(d.color, "ضيف صفة…", onAdd = onAdd)
            Spacer(Modifier.height(12.dp))
            if (tags.isEmpty()) {
                Text("لسه مفيش حاجة هنا… ابدأ ضيف.", color = cs.onSurfaceVariant, fontSize = 14.sp)
            } else {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    tags.forEach { t -> key(t) { PillChip(t, d.color, { editing = t }, { onRemove(t) }) } }
                }
            }
            if (showSug) {
                if (smart.isNotEmpty()) {
                    HorizontalDivider(Modifier.padding(vertical = 12.dp), color = cs.outlineVariant)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AutoAwesome, null, Modifier.size(16.dp), tint = d.color)
                        Spacer(Modifier.width(6.dp))
                        Text("مرتبط باللي اخترته:", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = cs.onSurface)
                    }
                    Spacer(Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        smart.forEach { s -> key(s.name) { SmartChip(s, d.color) { onAdd(listOf(s.name)) } } }
                    }
                }
                val base = d.sug.filter { it !in tags && smart.none { s -> s.name == it } }
                    .take(if (smart.size >= 4) 0 else 10 - smart.size * 2)
                if (base.isNotEmpty()) {
                    HorizontalDivider(Modifier.padding(vertical = 12.dp), color = cs.outlineVariant)
                    Text(if (smart.isEmpty()) "اقتراحات سريعة:" else "اقتراحات عامة:", fontSize = 13.sp, color = cs.onSurfaceVariant)
                    Spacer(Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        base.forEach { s -> SugChip(s, d.color) { onAdd(listOf(s)) } }
                    }
                }
            }
        }
    }
    editing?.let { e ->
        EditTextDialog("عدّل الصفة", e, hint = "لو فضّيتها هتتمسح", onDismiss = { editing = null }) { v ->
            onEdit(e, v); editing = null
        }
    }
}

/** A suggestion that comes with its reason ("عشان بيدخن"). */
@Composable
fun SmartChip(s: Traits.Sug, color: Color, onClick: () -> Unit) {
    val scale = remember { Animatable(0.6f) }
    LaunchedEffect(Unit) { scale.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMediumLow)) }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = color.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.55f)),
        modifier = Modifier.graphicsLayer { scaleX = scale.value; scaleY = scale.value },
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 5.dp)) {
            Text("+ ${s.name}", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            val why = s.because.first() + if (s.because.size > 1) " +${s.because.size - 1}" else ""
            Text("عشان $why", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Shown when two chosen traits pull in opposite directions. */
@Composable
fun ConflictCard(pairs: List<Pair<String, String>>) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = K.gold.copy(alpha = 0.14f)),
        border = BorderStroke(1.dp, K.gold.copy(alpha = 0.6f)),
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.WarningAmber, null, tint = K.gold)
                Spacer(Modifier.width(8.dp))
                Text("صفات عكس بعض", fontWeight = FontWeight.Bold)
            }
            pairs.forEach { (a, b) -> Text("• «$a» و«$b»", fontSize = 14.sp, modifier = Modifier.padding(top = 4.dp)) }
            Text(
                "لو ده مقصود، التناقض ده غالباً هو مفتاح الشخصية: إمتى يبان ده وإمتى يبان التاني؟",
                fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
}

@Composable
fun EditTextDialog(
    title: String, initial: String, hint: String? = null, singleLine: Boolean = true,
    onDismiss: () -> Unit, onSave: (String) -> Unit,
) {
    var v by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                OutlinedTextField(v, { v = it }, Modifier.fillMaxWidth(), singleLine = singleLine, shape = RoundedCornerShape(12.dp))
                hint?.let { Text(it, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp)) }
            }
        },
        confirmButton = { TextButton(onClick = { onSave(v.trim()) }) { Text("حفظ") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } },
    )
}

@Composable
fun TwoFieldDialog(
    title: String, l1: String, v1: String, l2: String, v2: String, confirm: String,
    onDismiss: () -> Unit, onSave: (String, String) -> Unit,
) {
    var a by remember { mutableStateOf(v1) }
    var b by remember { mutableStateOf(v2) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(a, { a = it }, Modifier.fillMaxWidth(), label = { Text(l1) }, singleLine = true, shape = RoundedCornerShape(12.dp))
                OutlinedTextField(b, { b = it }, Modifier.fillMaxWidth(), label = { Text(l2) }, singleLine = true, shape = RoundedCornerShape(12.dp))
            }
        },
        confirmButton = { TextButton(onClick = { onSave(a, b) }, enabled = a.isNotBlank()) { Text(confirm) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } },
    )
}

@Composable
fun HeaderBtn(icon: ImageVector, label: String, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f)),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White.copy(alpha = 0.08f), contentColor = Color(0xFFFFF3E8)),
    ) {
        Icon(icon, null, Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(label)
    }
}

/** Red stage curtain that slides open; bump [replay] to play it again. */
@Composable
fun Curtain(title: String, kicker: String, replay: Int, height: Int = 300, actions: @Composable RowScope.() -> Unit) {
    val p = remember { Animatable(0f) }
    LaunchedEffect(replay) {
        p.snapTo(0f)
        p.animateTo(1f, tween(1600, delayMillis = 300, easing = CubicBezierEasing(0.7f, 0f, 0.2f, 1f)))
    }
    val pl = pal()
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .height(height.dp)
            .background(Brush.verticalGradient(pl.sky))
    ) {
        val w = constraints.maxWidth.toFloat()
        Canvas(Modifier.matchParentSize()) {
            val r = size.height * 1.1f
            drawCircle(
                Brush.radialGradient(listOf(Color(0x59FFECC8), Color.Transparent), center = Offset(size.width / 2, 0f), radius = r),
                radius = r, center = Offset(size.width / 2, 0f),
            )
            val fh = 18.dp.toPx()
            drawRect(Color(0xFF4A2210), topLeft = Offset(0f, size.height - fh), size = Size(size.width, fh))
        }
        Column(
            Modifier
                .align(Alignment.Center)
                .statusBarsPadding()
                .padding(16.dp)
                .graphicsLayer {
                    alpha = ((p.value - 0.45f) * 2f).coerceIn(0f, 1f)
                    translationY = (1f - p.value) * 40f
                },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(kicker, color = Color(0xFFF3C9B8), fontSize = 15.sp, textAlign = TextAlign.Center)
            Text(title, color = Color(0xFFFFF6EC), fontSize = 46.sp, lineHeight = 52.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), content = actions)
        }
        val stripes = Brush.horizontalGradient(
            listOf(pl.curtain[0], pl.curtain[1], pl.curtain[0], pl.curtain[2]),
            startX = 0f, endX = 130f, tileMode = TileMode.Repeated,
        )
        val shift = w * 0.51f * 0.93f * p.value
        Box(
            Modifier
                .align(AbsoluteAlignment.TopLeft)
                .fillMaxHeight()
                .fillMaxWidth(0.51f)
                .absoluteOffset { IntOffset(-shift.roundToInt(), 0) }
                .background(stripes)
        )
        Box(
            Modifier
                .align(AbsoluteAlignment.TopRight)
                .fillMaxHeight()
                .fillMaxWidth(0.51f)
                .absoluteOffset { IntOffset(shift.roundToInt(), 0) }
                .background(stripes)
        )
        Canvas(Modifier.fillMaxWidth().height(34.dp).align(Alignment.TopCenter)) {
            val r = 22.dp.toPx()
            drawRect(pl.curtain[2], size = Size(size.width, 10.dp.toPx()))
            var x = 0f
            while (x < size.width + r) {
                drawCircle(pl.curtain[0], r, Offset(x, 0f)); x += r * 2
            }
        }
    }
}

fun countLabel(n: Int, one: String, two: String, few: String, many: String): String = when {
    n == 0 -> "مفيش $few"
    n == 1 -> one
    n == 2 -> two
    n in 3..10 -> "$n $few"
    else -> "$n $many"
}

/** Pick one of the five themes. */
@Composable
fun ThemeDialog(current: Int, onDismiss: () -> Unit, onPick: (Int) -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("اختار الثيم") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                PALETTES.forEachIndexed { i, p ->
                    val sel = i == current
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(p.bg)
                            .border(if (sel) 2.5.dp else 1.dp, if (sel) p.accent else p.outline, RoundedCornerShape(14.dp))
                            .clickable { onPick(i) }
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            Modifier.size(width = 44.dp, height = 36.dp).clip(RoundedCornerShape(8.dp))
                                .background(Brush.horizontalGradient(listOf(p.curtain[0], p.curtain[1], p.curtain[2], p.curtain[1]), tileMode = TileMode.Repeated, startX = 0f, endX = 30f))
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(p.name, color = p.ink, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(top = 4.dp)) {
                                listOf(p.card, p.accent, p.stage, p.muted).forEach {
                                    Box(Modifier.size(14.dp).clip(CircleShape).background(it).border(1.dp, p.outline, CircleShape))
                                }
                            }
                        }
                        if (sel) Icon(Icons.Default.Check, null, tint = p.accent)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("تمام") } },
    )
}
