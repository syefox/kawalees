@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)

package com.hypatia.kawalees.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hypatia.kawalees.data.Character
import com.hypatia.kawalees.data.Mark
import com.hypatia.kawalees.data.normAr
import kotlinx.coroutines.launch

/** What we know about one line of the script. */
data class LineInfo(
    val speaker: String? = null, // character id
    val nameEnd: Int = 0,         // index where the dialogue starts on "Name: dialogue" lines
    val header: Boolean = false,  // a line that is only the character's name
    val direction: Boolean = false, // stage direction in ( ) or [ ]
)

private val DELIMS = setOf(':', '：', '-', '–', '—', '.', '،')
private val PARENS = Regex("\\(.*?\\)|\\[.*?\\]")

private fun isDirection(t: String) = t.startsWith("(") || t.startsWith("[") || t.startsWith(")") || t.startsWith("]")

/** Position of the colon that ends a speaker's name, or -1. */
private fun colonAt(line: String): Int {
    val i = line.indexOfFirst { it == ':' || it == '：' }
    return if (i in 1..60) i else -1
}

/**
 * Works out who speaks each line. The name is whatever comes before «:», compared loosely
 * (أ/ا، ة/ه، ى/ي and tashkeel don't matter). Also understands:
 *   عماد (بغضب): الكلام    a direction between the name and the colon
 *   عماد                   the name alone; the lines under it are his until a blank line
 *   عماد - الكلام          a dash instead of a colon
 */
fun parseScript(lines: List<String>, chars: List<Character>): List<LineInfo> {
    val names = chars.filter { it.name.isNotBlank() }.map { it.id to normAr(it.name) }.sortedByDescending { it.second.length }
    fun match(head: String): String? {
        val h = normAr(head.replace(PARENS, ""))
        if (h.isEmpty()) return null
        return names.firstOrNull { (_, n) -> h == n }?.first
            ?: names.firstOrNull { (_, n) -> h.startsWith("$n ") }?.first
    }
    var cur: String? = null
    return lines.map { raw ->
        val t = raw.trim()
        if (t.isEmpty()) {
            cur = null; return@map LineInfo()
        }
        if (isDirection(t)) return@map LineInfo(direction = true)
        val ci = colonAt(raw)
        if (ci > 0) {
            val id = match(raw.substring(0, ci))
            if (id != null) {
                cur = id
                return@map if (raw.substring(ci + 1).isBlank()) LineInfo(speaker = id, header = true)
                else LineInfo(speaker = id, nameEnd = ci + 1)
            }
        }
        match(t)?.let { cur = it; return@map LineInfo(speaker = it, header = true) }
        val nt = normAr(t)
        for ((id, n) in names) {
            if (!nt.startsWith(n)) continue
            val r = nt.substring(n.length).trimStart()
            if (r.isNotEmpty() && r[0] in DELIMS) {
                val d = raw.indexOfFirst { it in DELIMS }
                if (d > 0) {
                    cur = id; return@map LineInfo(speaker = id, nameEnd = d + 1)
                }
            }
        }
        LineInfo(speaker = cur)
    }
}

/** Names that appear before «:» more than once but aren't characters yet. */
fun detectSpeakers(lines: List<String>, chars: List<Character>): List<String> {
    val have = chars.map { normAr(it.name) }.toSet()
    val heads = lines.mapNotNull { l ->
        val ci = colonAt(l)
        if (ci < 0) return@mapNotNull null
        val h = l.substring(0, ci).replace(PARENS, "").trim()
        if (h.length in 2..25 && h.split(' ').size <= 3 && h.none { it.isDigit() } && !isDirection(h)) h else null
    }
    return heads.groupBy { normAr(it) }
        .filter { (k, v) -> v.size >= 2 && k !in have }
        .entries.sortedByDescending { it.value.size }
        .take(15).map { it.value.first() }
}

@Composable
fun ScriptReader(
    text: String, chars: List<Character>, marks: List<Mark>,
    onMark: (line: Int, text: String, color: Int?) -> Unit,
    onEdit: () -> Unit, onTxt: () -> Unit, onPdf: () -> Unit, onCopy: () -> Unit,
) {
    val lines = remember(text) { text.lines() }
    val parsed = remember(lines, chars) { parseScript(lines, chars) }
    var selId by rememberSaveable(chars.map { it.id }) { mutableStateOf(chars.firstOrNull { it.mine }?.id) }
    var query by rememberSaveable { mutableStateOf("") }
    var searching by rememberSaveable { mutableStateOf(false) }
    val matches = remember(query, lines) {
        if (query.isBlank()) emptyList() else lines.indices.filter { lines[it].contains(query, ignoreCase = true) }
    }
    var cur by remember(matches) { mutableIntStateOf(0) }
    var rehearse by rememberSaveable { mutableStateOf(false) }
    val revealed = remember(selId, rehearse) { mutableStateListOf<Int>() }
    var fs by rememberSaveable { mutableFloatStateOf(17f) }
    var menu by remember { mutableStateOf(false) }
    val ls = rememberLazyListState()
    LaunchedEffect(cur, matches) { matches.getOrNull(cur)?.let { ls.animateScrollToItem(it) } }
    val selName = chars.find { it.id == selId }?.name
    val markMap = remember(marks, lines) { marks.filter { lines.getOrNull(it.line) == it.text }.associate { it.line to it.color } }
    var pen by rememberSaveable { mutableStateOf(false) }
    var penColor by rememberSaveable { mutableIntStateOf(0) }
    var markLine by remember { mutableStateOf<Int?>(null) }
    val scope = rememberCoroutineScope()
    val owned = remember(parsed, selId) {
        if (selId == null) 0 else parsed.count { it.speaker == selId && !it.header && !it.direction }
    }
    val cs = MaterialTheme.colorScheme

    Column(Modifier.fillMaxSize()) {
        Surface(color = cs.surfaceVariant) {
            Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (searching) {
                        OutlinedTextField(
                            query, { query = it }, Modifier.weight(1f),
                            singleLine = true, shape = RoundedCornerShape(12.dp),
                            placeholder = { Text("دوّر في النص…") },
                            leadingIcon = { Icon(Icons.Default.Search, null) },
                            trailingIcon = {
                                if (query.isNotEmpty()) Text(
                                    if (matches.isEmpty()) "0" else "${cur + 1}/${matches.size}",
                                    Modifier.padding(horizontal = 10.dp), fontSize = 13.sp,
                                )
                            },
                        )
                        IconButton(onClick = { if (matches.isNotEmpty()) cur = (cur - 1 + matches.size) % matches.size }) {
                            Icon(Icons.Default.KeyboardArrowUp, "اللي قبله")
                        }
                        IconButton(onClick = { if (matches.isNotEmpty()) cur = (cur + 1) % matches.size }) {
                            Icon(Icons.Default.KeyboardArrowDown, "اللي بعده")
                        }
                        IconButton(onClick = { searching = false; query = "" }) { Icon(Icons.Default.Close, "اقفل البحث") }
                    } else {
                        Text(
                            if (selName != null) "$owned سطر لـ $selName" else "${lines.size} سطر",
                            Modifier.weight(1f), fontWeight = FontWeight.SemiBold,
                        )
                        IconButton(onClick = { searching = true }) { Icon(Icons.Default.Search, "دوّر") }
                        IconButton(onClick = { fs = (fs - 1f).coerceAtLeast(12f) }) { Icon(Icons.Default.ZoomOut, "صغّر الخط") }
                        IconButton(onClick = { fs = (fs + 1f).coerceAtMost(32f) }) { Icon(Icons.Default.ZoomIn, "كبّر الخط") }
                        Box {
                            IconButton(onClick = { menu = true }) { Icon(Icons.Default.MoreVert, "اختيارات") }
                            DropdownMenu(menu, { menu = false }) {
                                DropdownMenuItem({ Text("عدّل النص") }, { menu = false; onEdit() }, leadingIcon = { Icon(Icons.Default.EditNote, null) })
                                DropdownMenuItem({ Text("استورد ملف نص") }, { menu = false; onTxt() }, leadingIcon = { Icon(Icons.Default.UploadFile, null) })
                                DropdownMenuItem({ Text("استورد PDF") }, { menu = false; onPdf() }, leadingIcon = { Icon(Icons.Default.PictureAsPdf, null) })
                                DropdownMenuItem({ Text("انسخ النص كله") }, { menu = false; onCopy() }, leadingIcon = { Icon(Icons.Default.ContentCopy, null) })
                            }
                        }
                    }
                }
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = pen, onClick = { pen = !pen; Sfx.edit() },
                        label = { Text("قلم التلوين") },
                        leadingIcon = { Box(Modifier.size(14.dp).clip(CircleShape).background(MARK_COLORS[penColor])) },
                    )
                    if (markMap.isNotEmpty()) {
                        AssistChip(
                            onClick = {
                                val sorted = markMap.keys.sorted()
                                val next = sorted.firstOrNull { it > ls.firstVisibleItemIndex } ?: sorted.first()
                                scope.launch { ls.animateScrollToItem(next) }; Sfx.edit()
                            },
                            label = { Text("المتلوّن (${markMap.size}) ⬇") },
                        )
                    }
                }
                if (pen) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                        Text("دوس على أي سطر يتلوّن، ودوس تاني يتشال:", fontSize = 13.sp, color = cs.onSurfaceVariant, modifier = Modifier.weight(1f))
                        MARK_COLORS.forEachIndexed { i, c ->
                            Box(
                                Modifier.padding(2.dp).size(28.dp).clip(CircleShape).background(c)
                                    .border(if (i == penColor) 3.dp else 0.dp, cs.onSurface, CircleShape)
                                    .clickable { penColor = i; Sfx.edit() }
                            )
                        }
                    }
                }
                if (chars.isEmpty()) {
                    Text("ضيف شخصيات للمسرحية عشان تقدر تلوّن سطورها أوتوماتيك وتعمل بروفة.", fontSize = 13.sp, color = cs.onSurfaceVariant)
                } else {
                    Row(Modifier.padding(top = 4.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = rehearse, enabled = selId != null,
                            onClick = { rehearse = !rehearse; Sfx.edit() },
                            label = { Text("وضع البروفة") },
                            leadingIcon = { Icon(Icons.Default.Visibility, null, Modifier.size(18.dp)) },
                        )
                        chars.forEach { c ->
                            FilterChip(
                                selected = selId == c.id,
                                onClick = {
                                    selId = if (selId == c.id) null else c.id
                                    if (selId == null) rehearse = false
                                    Sfx.edit()
                                },
                                label = { Text(if (c.mine) "★ ${c.name}" else c.name) },
                            )
                        }
                    }
                    if (rehearse) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("سطور $selName متخبية. قولها، وبعدين دوس عليها تشوف.", Modifier.weight(1f), fontSize = 13.sp, color = cs.onSurfaceVariant)
                            if (revealed.isNotEmpty()) TextButton(onClick = { revealed.clear(); Sfx.edit() }) { Text("خبّي تاني") }
                        }
                    }
                }
            }
        }
        LazyColumn(
            state = ls, modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 96.dp),
        ) {
            itemsIndexed(lines) { i, line ->
                ScriptLine(
                    line, parsed[i], selId,
                    hide = rehearse && i !in revealed,
                    query = query, current = matches.getOrNull(cur) == i, fs = fs,
                    mark = markMap[i],
                    onReveal = { revealed.add(i); Sfx.edit() },
                    onTap = {
                        if (pen) {
                            if (markMap[i] == penColor) { onMark(i, line, null); Sfx.del() } else { onMark(i, line, penColor); Sfx.add() }
                        }
                    },
                    onLongPress = { markLine = i },
                )
            }
        }
    }

    markLine?.let { i ->
        AlertDialog(
            onDismissRequest = { markLine = null },
            title = { Text("لوّن السطر") },
            text = {
                Column {
                    Text(lines.getOrNull(i).orEmpty(), maxLines = 3, fontSize = 14.sp, color = cs.onSurfaceVariant,
                        style = TextStyle(textDirection = TextDirection.Content))
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MARK_COLORS.forEachIndexed { c, col ->
                            Box(
                                Modifier.size(40.dp).clip(CircleShape).background(col)
                                    .border(if (markMap[i] == c) 3.dp else 0.dp, cs.onSurface, CircleShape)
                                    .clickable { onMark(i, lines[i], c); Sfx.add(); markLine = null }
                            )
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { markLine = null }) { Text("تمام") } },
            dismissButton = {
                if (markMap[i] != null) TextButton(onClick = { onMark(i, lines[i], null); Sfx.del(); markLine = null }) { Text("شيل اللون") }
            },
        )
    }
}

@Composable
private fun ScriptLine(
    line: String, info: LineInfo, selId: String?, hide: Boolean,
    query: String, current: Boolean, fs: Float, mark: Int?,
    onReveal: () -> Unit, onTap: () -> Unit, onLongPress: () -> Unit,
) {
    if (line.isBlank()) {
        Spacer(Modifier.height((fs * 0.7f).dp)); return
    }
    val cs = MaterialTheme.colorScheme
    val mine = selId != null && info.speaker == selId
    val hidable = mine && !info.header && !info.direction
    val style = TextStyle(
        fontSize = fs.sp, lineHeight = (fs * 1.7f).sp,
        textDirection = TextDirection.Content, color = cs.onBackground,
    )
    val shape = RoundedCornerShape(10.dp)
    var m = Modifier.fillMaxWidth().padding(vertical = 1.dp)
    m = when {
        mark != null -> m.background(MARK_COLORS[mark].copy(alpha = 0.42f), shape)
        mine -> m.background(cs.primary.copy(alpha = 0.13f), shape)
        else -> m
    }
    if (mine && mark != null) m = m.startStripe(cs.primary, 4f)
    if (current) m = m.border(2.dp, K.gold, shape)
    m = m.clip(shape).combinedClickable(onClick = onTap, onLongClick = onLongPress)
    Box(m.padding(horizontal = 10.dp, vertical = 4.dp)) {
        if (hidable && hide) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (info.nameEnd > 0) {
                    Text(line.substring(0, info.nameEnd).trim(), style = style.copy(fontWeight = FontWeight.Bold, color = cs.primary))
                    Spacer(Modifier.width(8.dp))
                }
                Surface(onClick = onReveal, shape = RoundedCornerShape(50), color = cs.primary.copy(alpha = 0.2f)) {
                    Text("••• دوس تشوف الجملة", Modifier.padding(horizontal = 14.dp, vertical = 4.dp), fontSize = (fs * 0.8f).sp, color = cs.primary)
                }
            }
        } else {
            val annotated = buildAnnotatedString {
                append(line)
                if (info.speaker != null) {
                    val end = if (info.header) line.length else info.nameEnd
                    if (end > 0) addStyle(SpanStyle(fontWeight = FontWeight.Bold, color = if (mine) cs.primary else cs.onSurfaceVariant), 0, end.coerceAtMost(line.length))
                }
                if (query.isNotBlank()) {
                    var idx = line.indexOf(query, ignoreCase = true)
                    while (idx >= 0) {
                        addStyle(SpanStyle(background = Color(0x80FFC94D)), idx, idx + query.length)
                        idx = line.indexOf(query, idx + query.length, ignoreCase = true)
                    }
                }
            }
            Text(
                annotated,
                style = if (info.direction) style.copy(fontStyle = FontStyle.Italic, color = cs.onSurfaceVariant) else style,
            )
        }
    }
}
