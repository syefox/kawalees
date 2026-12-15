@file:OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)

package com.hypatia.kawalees.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hypatia.kawalees.AppViewModel
import com.hypatia.kawalees.data.Character
import com.hypatia.kawalees.data.Note
import com.hypatia.kawalees.data.Person
import com.hypatia.kawalees.data.Play
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CharacterScreen(vm: AppViewModel, pid: String, cid: String, onBack: () -> Unit) {
    val data by vm.data.collectAsStateWithLifecycle()
    val sound by vm.sound.collectAsStateWithLifecycle()
    val play = data.plays.find { it.id == pid }
    val ch = play?.characters?.find { it.id == cid }
    if (play == null || ch == null) {
        LaunchedEffect(Unit) { onBack() }; return
    }
    val snack = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val clip = LocalClipboardManager.current
    var editName by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    var themes by remember { mutableStateOf(false) }
    val theme by vm.theme.collectAsStateWithLifecycle()
    var sel by remember { mutableStateOf<String?>(null) }
    val player = remember { VoicePlayer() }
    DisposableEffect(Unit) { onDispose { player.release() } }
    LaunchedEffect(player.playingId, player.paused) {
        while (player.playingId != null && !player.paused) { player.tick(); delay(100) }
    }
    val showSug = !ch.hideSug
    val all = ch.allTags
    val conflicts = remember(all) { Traits.conflicts(all) }
    val upd: ((Character) -> Character) -> Unit = { f -> vm.updateChar(pid, cid, f) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(ch.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "رجوع") } },
                actions = {
                    IconButton(onClick = { vm.setMine(pid, cid, !ch.mine); Sfx.edit() }) {
                        Icon(if (ch.mine) Icons.Default.Star else Icons.Default.StarBorder, "دوري أنا",
                            tint = if (ch.mine) K.gold else LocalContentColor.current)
                    }
                    IconButton(onClick = { upd { it.copy(hideSug = !it.hideSug) }; Sfx.edit() }) {
                        Icon(
                            if (showSug) Icons.Default.Lightbulb else Icons.Outlined.Lightbulb,
                            if (showSug) "اخفي الاقتراحات" else "اظهر الاقتراحات",
                            tint = if (showSug) K.gold else LocalContentColor.current,
                        )
                    }
                    Box {
                        IconButton(onClick = { menu = true }) { Icon(Icons.Default.MoreVert, "اختيارات") }
                        DropdownMenu(menu, { menu = false }) {
                            DropdownMenuItem({ Text("عدّل الاسم") }, { menu = false; editName = true }, leadingIcon = { Icon(Icons.Default.Edit, null) })
                            DropdownMenuItem({ Text("انسخ التحليل كنص") }, {
                                menu = false
                                clip.setText(AnnotatedString(summary(play, ch))); Sfx.add()
                                scope.launch { snack.showSnackbar("اتنسخ التحليل كله") }
                            }, leadingIcon = { Icon(Icons.Default.ContentCopy, null) })
                            DropdownMenuItem({ Text(if (sound) "اقفل الصوت" else "شغّل الصوت") }, { menu = false; vm.toggleSound(); Sfx.edit() },
                                leadingIcon = { Icon(if (sound) Icons.Default.MusicOff else Icons.Default.MusicNote, null) })
                            DropdownMenuItem({ Text("الثيم") }, { menu = false; themes = true }, leadingIcon = { Icon(Icons.Default.Palette, null) })
                        }
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snack) },
    ) { pad ->
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp, end = 16.dp,
                top = pad.calculateTopPadding() + 8.dp, bottom = pad.calculateBottomPadding() + 40.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item { CharHeader(play, ch) }

            item {
                Row(verticalAlignment = Alignment.Bottom) {
                    Box(Modifier.weight(1f)) {
                        SectionTitle(
                            "أبعاد الشخصية",
                            if (showSug) "كل صفة بتختارها بتغيّر الاقتراحات في التلات أبعاد. دوس على أي تاج عشان تعدّله."
                            else "اكتب صفة واضغط +. دوس على أي تاج عشان تعدّله.",
                        )
                    }
                    TextButton(onClick = { upd { it.copy(hideSug = !it.hideSug) }; Sfx.edit() }) {
                        Text(if (showSug) "اخفي الاقتراحات" else "اظهر الاقتراحات")
                    }
                }
            }
            if (showSug && conflicts.isNotEmpty()) item { ConflictCard(conflicts) }
            item {
                BoxWithConstraints {
                    val cards: @Composable (Dim, Modifier) -> Unit = { d, m ->
                        val list = ch.dim(d.k)
                        DimCard(
                            d, list, Traits.suggest(d.k, all), showSug, m,
                            onAdd = { vals ->
                                val nw = vals.filter { it !in list }
                                if (nw.isNotEmpty()) { upd { it.withDim(d.k, it.dim(d.k) + nw) }; Sfx.add() }
                            },
                            onRemove = { t -> undoable(scope, snack, vm, "اتمسحت «$t»") { upd { it.withDim(d.k, it.dim(d.k) - t) } } },
                            onEdit = { old, new ->
                                when {
                                    new.isBlank() -> undoable(scope, snack, vm, "اتمسحت «$old»") { upd { it.withDim(d.k, it.dim(d.k) - old) } }
                                    new != old && new !in list -> { upd { it.withDim(d.k, it.dim(d.k).map { x -> if (x == old) new else x }) }; Sfx.edit() }
                                    else -> {}
                                }
                            },
                        )
                    }
                    if (maxWidth > 760.dp) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            DIMS.forEach { d -> cards(d, Modifier.weight(1f)) }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            DIMS.forEach { d -> cards(d, Modifier.fillMaxWidth()) }
                        }
                    }
                }
            }

            item { SectionTitle("الشبكة الاجتماعية", "كل الناس اللي في حياة الشخصية ونوع العلاقة. دوس على أي حد في الرسمة يتنوّر.") }
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    NetworkGraph(
                        ch.name, ch.people, sel,
                        onSelect = { sel = if (it == null || sel == it) null else it; Sfx.edit() },
                        modifier = Modifier.fillMaxWidth().height(360.dp),
                    )
                    FlowRow(
                        Modifier.padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        RELS.forEach { r ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(width = 16.dp, height = 4.dp).clip(RoundedCornerShape(2.dp)).background(r.color))
                                Spacer(Modifier.width(5.dp))
                                Text(r.label, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
            item {
                AddPersonForm { name, rel, desc ->
                    upd { it.copy(people = it.people + Person(name = name, rel = rel, desc = desc)) }
                    Sfx.person()
                }
            }
            items(ch.people, key = { it.id }) { p ->
                val pUpd: ((Person) -> Person) -> Unit = { f -> upd { c -> c.copy(people = c.people.map { if (it.id == p.id) f(it) else it }) } }
                PersonCard(
                    p, highlighted = sel == p.id,
                    modifier = Modifier.animateItem(),
                    onSelect = { sel = if (sel == p.id) null else p.id; Sfx.edit() },
                    onDelete = { undoable(scope, snack, vm, "اتشال «${p.name}» من الشبكة") { upd { c -> c.copy(people = c.people.filter { it.id != p.id }) } } },
                    onAddTags = { vals ->
                        val nw = vals.filter { it !in p.tags }
                        if (nw.isNotEmpty()) { pUpd { it.copy(tags = it.tags + nw) }; Sfx.add() }
                    },
                    onRemoveTag = { t -> undoable(scope, snack, vm, "اتمسحت «$t»") { pUpd { it.copy(tags = it.tags - t) } } },
                    onEditTag = { old, new ->
                        when {
                            new.isBlank() -> undoable(scope, snack, vm, "اتمسحت «$old»") { pUpd { it.copy(tags = it.tags - old) } }
                            new != old && new !in p.tags -> { pUpd { it.copy(tags = it.tags.map { x -> if (x == old) new else x }) }; Sfx.edit() }
                            else -> {}
                        }
                    },
                )
            }

            item { SectionTitle("ملاحظات عامة", "أي فكرة عن الأداء، الحركة، الإيقاع، أو حاجة قالها المخرج.") }
            item {
                NoteComposer(
                    newFile = { vm.newVoiceFile() },
                    onText = { t -> upd { it.copy(notes = listOf(Note(text = t)) + it.notes) }; Sfx.note() },
                    onVoice = { f, d, cap -> upd { it.copy(notes = listOf(Note(text = cap, audio = f, dur = d)) + it.notes) }; Sfx.note() },
                    onError = { msg -> scope.launch { snack.showSnackbar(msg) } },
                )
            }
            items(ch.notes, key = { it.id }) { n ->
                NoteCard(
                    n, Modifier.animateItem(),
                    audio = n.audio?.let { vm.voiceFile(it) }, player = player,
                    onChange = { txt -> upd { c -> c.copy(notes = c.notes.map { if (it.id == n.id) it.copy(text = txt) else it }) } },
                    onDelete = { undoable(scope, snack, vm, "اتمسحت الملاحظة") { upd { c -> c.copy(notes = c.notes.filter { it.id != n.id }) } } },
                )
            }
        }
    }

    if (themes) ThemeDialog(theme, onDismiss = { themes = false }) { vm.setTheme(it); Sfx.edit() }
    if (editName) {
        EditTextDialog("اسم الشخصية", ch.name, onDismiss = { editName = false }) { v ->
            if (v.isNotBlank()) { upd { it.copy(name = v) }; Sfx.edit() }
            editName = false
        }
    }
}

@Composable
private fun CharHeader(play: Play, ch: Character) {
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.linearGradient(pal().hero))
            .padding(20.dp)
    ) {
        Column {
            Text(play.title, color = Color(0xFFF3C9B8), fontSize = 14.sp)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(ch.name, color = Color(0xFFFFF6EC), fontSize = 34.sp, lineHeight = 40.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f, fill = false))
                if (ch.mine) {
                    Spacer(Modifier.width(10.dp))
                    Surface(shape = RoundedCornerShape(50), color = K.gold) {
                        Text("دوري", Modifier.padding(horizontal = 10.dp, vertical = 2.dp), color = Color(0xFF2A0B12), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                DIMS.forEach { d -> Stat("${ch.dim(d.k).size}", d.title.removePrefix("البعد "), d.color) }
                Stat("${ch.people.size}", "علاقات", Color(0xFFFF6F91))
                Stat("${ch.notes.size}", "ملاحظات", Color(0xFFF3C9B8))
            }
        }
    }
}

@Composable
private fun Stat(n: String, label: String, c: Color) {
    Surface(shape = RoundedCornerShape(14.dp), color = Color.Black.copy(alpha = 0.25f)) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(n, color = c, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Spacer(Modifier.width(6.dp))
            Text(label, color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp)
        }
    }
}

@Composable
private fun AddPersonForm(onAdd: (String, String, String) -> Unit) {
    var name by remember { mutableStateOf("") }
    var rel by remember { mutableStateOf("fam") }
    var desc by remember { mutableStateOf("") }
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("ضيف شخص للشبكة", fontWeight = FontWeight.Bold, fontSize = 17.sp)
            OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("اسم الشخص") }, singleLine = true, shape = RoundedCornerShape(12.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RELS.forEach { r ->
                    FilterChip(
                        selected = rel == r.key, onClick = { rel = r.key },
                        label = { Text(r.label) },
                        leadingIcon = { Box(Modifier.size(10.dp).clip(CircleShape).background(r.color)) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = r.color.copy(alpha = 0.28f)),
                    )
                }
            }
            OutlinedTextField(desc, { desc = it }, Modifier.fillMaxWidth(), label = { Text("هو بالنسبة له إيه؟ (مثلاً: أخوه الكبير)") }, singleLine = true, shape = RoundedCornerShape(12.dp))
            Button(
                onClick = { if (name.isNotBlank()) { onAdd(name.trim(), rel, desc.trim()); name = ""; desc = "" } },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = pal().stage, contentColor = Color.White),
            ) {
                Icon(Icons.Default.Add, null); Spacer(Modifier.width(6.dp)); Text("ضيف للشبكة", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun PersonCard(
    p: Person, highlighted: Boolean, modifier: Modifier,
    onSelect: () -> Unit, onDelete: () -> Unit,
    onAddTags: (List<String>) -> Unit, onRemoveTag: (String) -> Unit, onEditTag: (String, String) -> Unit,
) {
    val rel = relOf(p.rel)
    var editing by remember { mutableStateOf<String?>(null) }
    Card(
        onClick = onSelect, modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = if (highlighted) BorderStroke(2.5.dp, rel.color) else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.fillMaxWidth().startStripe(rel.color).padding(start = 18.dp, end = 8.dp, top = 8.dp, bottom = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(p.name, fontWeight = FontWeight.Bold, fontSize = 17.sp, modifier = Modifier.weight(1f))
                Surface(shape = RoundedCornerShape(50), color = rel.color.copy(alpha = 0.22f)) {
                    Text(rel.label, Modifier.padding(horizontal = 10.dp, vertical = 2.dp), fontSize = 12.sp)
                }
                IconButton(onClick = onDelete) { Icon(Icons.Default.Close, "امسح ${p.name}") }
            }
            if (p.desc.isNotBlank()) Text(p.desc, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
            if (p.tags.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    p.tags.forEach { t -> key(t) { PillChip(t, rel.color, { editing = t }, { onRemoveTag(t) }) } }
                }
            }
            Spacer(Modifier.height(8.dp))
            Box(Modifier.padding(end = 6.dp)) {
                TagInput(rel.color, "صفة العلاقة (مثلاً: بيخاف منه)", compact = true, onAdd = onAddTags)
            }
        }
    }
    editing?.let { e ->
        EditTextDialog("عدّل الصفة", e, hint = "لو فضّيتها هتتمسح", onDismiss = { editing = null }) { v -> onEditTag(e, v); editing = null }
    }
}

private val dateFmt = SimpleDateFormat("d MMMM", Locale("ar"))

@Composable
private fun NoteCard(
    n: Note, modifier: Modifier, audio: java.io.File?, player: VoicePlayer,
    onChange: (String) -> Unit, onDelete: () -> Unit,
) {
    var text by remember(n.id) { mutableStateOf(n.text) }
    Card(
        modifier, shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.fillMaxWidth().startStripe(MaterialTheme.colorScheme.primary).padding(start = 10.dp)) {
            if (audio != null) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 6.dp, end = 4.dp)) {
                    Icon(Icons.Default.Mic, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                    Box(Modifier.weight(1f)) { VoiceBar(n.id, audio, n.dur, player) }
                }
            }
            Row(verticalAlignment = Alignment.Top) {
                TextField(
                    text, { text = it; onChange(it) }, Modifier.weight(1f),
                    placeholder = { if (audio != null) Text("تعليق على التسجيل…") },
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
                    ),
                )
                IconButton(onClick = onDelete) { Icon(Icons.Default.Close, "امسح الملاحظة") }
            }
            Text(dateFmt.format(Date(n.t)), Modifier.padding(start = 16.dp, bottom = 8.dp), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

fun summary(play: Play, ch: Character): String = buildString {
    appendLine("الشخصية: ${ch.name} — ${play.title}")
    DIMS.forEach { d ->
        appendLine(); appendLine("${d.title}:")
        ch.dim(d.k).forEach { appendLine("• $it") }
    }
    appendLine(); appendLine("الشبكة الاجتماعية:")
    ch.people.forEach { p ->
        append("• ${p.name} — ${relOf(p.rel).label}")
        if (p.desc.isNotBlank()) append(" — ${p.desc}")
        if (p.tags.isNotEmpty()) append(" (${p.tags.joinToString("، ")})")
        appendLine()
    }
    appendLine(); appendLine("ملاحظات:")
    ch.notes.forEach { appendLine("• ${it.text}") }
}
