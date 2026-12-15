@file:OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)

package com.hypatia.kawalees.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.TheaterComedy
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hypatia.kawalees.AppViewModel
import com.hypatia.kawalees.data.Character
import com.hypatia.kawalees.data.Play
import kotlinx.coroutines.launch

@Composable
fun PlayScreen(
    vm: AppViewModel, pid: String, onBack: () -> Unit,
    openChar: (String) -> Unit, openEditor: () -> Unit, openScene: (String) -> Unit,
) {
    val data by vm.data.collectAsStateWithLifecycle()
    val sound by vm.sound.collectAsStateWithLifecycle()
    val play = data.plays.find { it.id == pid }
    if (play == null) {
        LaunchedEffect(Unit) { onBack() }; return
    }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var editPlay by remember { mutableStateOf(false) }
    var addChar by remember { mutableStateOf(false) }
    var addScene by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    if (!play.meisner && tab == 2) tab = 0
    var themes by remember { mutableStateOf(false) }
    val theme by vm.theme.collectAsStateWithLifecycle()
    val snack = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(play.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (play.author.isNotBlank()) Text(play.author, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "رجوع") } },
                actions = {
                    SoundButton(sound) { vm.toggleSound() }
                    Box {
                        IconButton(onClick = { menu = true }) { Icon(Icons.Default.MoreVert, "اختيارات") }
                        DropdownMenu(menu, { menu = false }) {
                            DropdownMenuItem({ Text("عدّل المسرحية") }, { menu = false; editPlay = true }, leadingIcon = { Icon(Icons.Default.Edit, null) })
                            DropdownMenuItem(
                                text = { Text("تحضير المشاهد (مايزنر)") },
                                onClick = {
                                    vm.updatePlay(pid) { it.copy(meisner = !it.meisner) }; Sfx.edit()
                                    if (!play.meisner) tab = 2
                                },
                                leadingIcon = { Icon(Icons.Default.TheaterComedy, null) },
                                trailingIcon = { Switch(checked = play.meisner, onCheckedChange = null) },
                            )
                            DropdownMenuItem({ Text("الثيم") }, { menu = false; themes = true }, leadingIcon = { Icon(Icons.Default.Palette, null) })
                        }
                    }
                },
            )
        },
        floatingActionButton = {
            if (tab == 0) {
                ExtendedFloatingActionButton(
                    onClick = { addChar = true },
                    icon = { Icon(Icons.Default.PersonAdd, null) },
                    text = { Text("شخصية جديدة", fontWeight = FontWeight.Bold) },
                    containerColor = pal().stage, contentColor = Color.White,
                )
            } else if (tab == 2) {
                ExtendedFloatingActionButton(
                    onClick = { addScene = true },
                    icon = { Icon(Icons.Default.Add, null) },
                    text = { Text("مشهد جديد", fontWeight = FontWeight.Bold) },
                    containerColor = pal().stage, contentColor = Color.White,
                )
            }
        },
        snackbarHost = { SnackbarHost(snack) },
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            TabRow(selectedTabIndex = tab) {
                Tab(tab == 0, { tab = 0; Sfx.edit() }, text = { Text("الشخصيات (${play.characters.size})") })
                Tab(tab == 1, { tab = 1; Sfx.edit() }, text = { Text("النص") })
                if (play.meisner) Tab(tab == 2, { tab = 2; Sfx.edit() }, text = { Text("المشاهد (${play.scenes.size})") })
            }
            if (tab == 0) {
                CharactersList(play, openChar) { c ->
                    undoable(scope, snack, vm, "اتمسحت «${c.name}»") { vm.deleteCharacter(pid, c.id) }
                }
            } else if (tab == 1) {
                ScriptPane(vm, play, openEditor, snack)
            } else {
                ScenesTab(play, openScene) { sc ->
                    undoable(scope, snack, vm, "اتمسح «${sc.title}»") { vm.deleteScene(pid, sc.id) }
                }
            }
        }
    }

    if (addScene) {
        EditTextDialog("مشهد جديد", "المشهد ${play.scenes.size + 1}", hint = "مثلاً: المشهد التاني — في القهوة", onDismiss = { addScene = false }) { v ->
            if (v.isNotBlank()) { val sid = vm.addScene(pid, v); Sfx.person(); openScene(sid) }
            addScene = false
        }
    }
    if (themes) ThemeDialog(theme, onDismiss = { themes = false }) { vm.setTheme(it); Sfx.edit() }
    if (editPlay) {
        TwoFieldDialog("عدّل المسرحية", "اسم المسرحية", play.title, "الكاتب", play.author, "حفظ", onDismiss = { editPlay = false }) { a, b ->
            vm.updatePlay(pid) { it.copy(title = a.trim(), author = b.trim()) }; Sfx.edit(); editPlay = false
        }
    }
    if (addChar) {
        AddCharacterDialog(onDismiss = { addChar = false }) { name, mine ->
            val cid = vm.addCharacter(pid, name, mine); Sfx.person(); addChar = false; openChar(cid)
        }
    }
}

@Composable
private fun CharactersList(play: Play, open: (String) -> Unit, onDelete: (Character) -> Unit) {
    if (play.characters.isEmpty()) {
        Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
            Text(
                "لسه مفيش شخصيات.\nضيف شخصيتك وباقي الشخصيات، وعلّم على دورك بالنجمة عشان النص يلوّن سطورك.",
                textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 26.sp,
            )
        }
        return
    }
    val sorted = play.characters.sortedByDescending { it.mine }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(sorted, key = { it.id }) { c ->
            Card(
                onClick = { Sfx.edit(); open(c.id) }, modifier = Modifier.fillMaxWidth().animateItem(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                border = BorderStroke(if (c.mine) 2.dp else 1.dp, if (c.mine) K.gold else MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                    Box(
                        Modifier.size(48.dp).clip(CircleShape).background(if (c.mine) pal().stage else MaterialTheme.colorScheme.outline),
                        contentAlignment = Alignment.Center,
                    ) { Text(c.name.take(1), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp) }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(c.name, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                            if (c.mine) {
                                Spacer(Modifier.width(8.dp))
                                Surface(shape = RoundedCornerShape(50), color = K.gold) {
                                    Text("دوري", Modifier.padding(horizontal = 8.dp), color = Color(0xFF2A0B12), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        Text(
                            DIMS.joinToString(" · ") { "${it.title.removePrefix("البعد ")} ${c.dim(it.k).size}" } + " · علاقات ${c.people.size}",
                            fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        val preview = DIMS.flatMap { d -> c.dim(d.k).map { it to d.color } }.take(6)
                        if (preview.isNotEmpty()) {
                            Spacer(Modifier.height(8.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                preview.forEach { (t, col) ->
                                    Surface(shape = RoundedCornerShape(50), color = col.copy(alpha = 0.18f)) {
                                        Text(t, Modifier.padding(horizontal = 10.dp, vertical = 3.dp), fontSize = 13.sp)
                                    }
                                }
                            }
                        }
                    }
                    IconButton(onClick = { onDelete(c) }) { Icon(Icons.Default.Close, "امسح ${c.name}", tint = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
            }
        }
    }
}

@Composable
private fun AddCharacterDialog(onDismiss: () -> Unit, onSave: (String, Boolean) -> Unit) {
    var name by remember { mutableStateOf("") }
    var mine by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("شخصية جديدة") },
        text = {
            Column {
                OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("اسم الشخصية") }, singleLine = true, shape = RoundedCornerShape(12.dp))
                Row(
                    Modifier.fillMaxWidth().clickable { mine = !mine }.padding(top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(mine, { mine = it })
                    Text("ده الدور اللي هلعبه")
                }
            }
        },
        confirmButton = { TextButton(onClick = { onSave(name.trim(), mine) }, enabled = name.isNotBlank()) { Text("ضيف") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } },
    )
}

/* ---------------- script tab ---------------- */

@Composable
private fun ScriptPane(vm: AppViewModel, play: Play, openEditor: () -> Unit, snack: SnackbarHostState) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val clip = LocalClipboardManager.current
    var text by remember(play.id) { mutableStateOf<String?>(null) }
    LaunchedEffect(play.id, play.scriptChars) { text = vm.loadScript(play.id) }
    var busy by remember { mutableStateOf(false) }
    var pending by remember { mutableStateOf<String?>(null) }
    var showPdf by rememberSaveable { mutableStateOf(false) }
    var namesHidden by rememberSaveable { mutableStateOf(false) }
    val pdfFile = remember(play.id) { vm.pdfFile(play.id) }

    fun extract(mode: Int) {
        scope.launch {
            busy = true
            val r = runCatching { readPdf(ctx, pdfFile, mode) }
            busy = false
            r.onFailure { snack.showSnackbar("معرفتش أقرا الـ PDF ده") }
            r.onSuccess { t ->
                if (t.isBlank()) {
                    showPdf = true
                    snack.showSnackbar("الـ PDF ده صفحاته صور، فمفيش نص يتقرا. تقدر تقراه زي ما هو من «الـ PDF الأصلي».")
                    return@onSuccess
                }
                vm.saveScript(play.id, t); text = t; Sfx.add()
                val res = snack.showSnackbar(
                    "اتقرا النص من الـ PDF. لو حاجة مش مظبوطة جرّب الطريقة التانية.",
                    actionLabel = if (mode == 0) "الطريقة التانية" else "الطريقة الأولى",
                    duration = SnackbarDuration.Long,
                )
                if (res == SnackbarResult.ActionPerformed) extract(1 - mode)
            }
        }
    }

    val txtLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            busy = true
            val r = runCatching { readTxt(ctx, uri) }
            busy = false
            r.onSuccess { t ->
                if (t.isBlank()) snack.showSnackbar("الملف فاضي.")
                else { vm.saveScript(play.id, t); text = t; Sfx.add(); snack.showSnackbar("اتحمّل النص") }
            }.onFailure { snack.showSnackbar("معرفتش أقرا الملف ده") }
        }
    }
    val pdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            busy = true
            val ok = runCatching { copyPdf(ctx, uri, pdfFile) }.isSuccess
            busy = false
            if (!ok) { snack.showSnackbar("معرفتش أفتح الـ PDF ده"); return@launch }
            vm.updatePlay(play.id) { it.copy(pdf = true) }
            showPdf = false
            extract(0)
        }
    }
    fun pick(kind: String) {
        if (kind == "pdf") pdfLauncher.launch(arrayOf("application/pdf")) else txtLauncher.launch(arrayOf("text/*"))
    }
    fun startImport(kind: String) {
        if (!text.isNullOrBlank()) pending = kind else pick(kind)
    }

    Column(Modifier.fillMaxSize()) {
        if (busy) {
            LinearProgressIndicator(Modifier.fillMaxWidth())
            Text("بقرا الملف…", Modifier.padding(12.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        val hasPdf = play.pdf && pdfFile.exists()
        if (hasPdf) {
            Row(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = !showPdf, onClick = { showPdf = false; Sfx.edit() }, label = { Text("النص") },
                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.Notes, null, Modifier.size(18.dp)) })
                FilterChip(selected = showPdf, onClick = { showPdf = true; Sfx.edit() }, label = { Text("الـ PDF الأصلي") },
                    leadingIcon = { Icon(Icons.Default.PictureAsPdf, null, Modifier.size(18.dp)) })
            }
        }
        val t = text
        when {
            hasPdf && showPdf -> PdfPages(pdfFile, Modifier.weight(1f))
            t == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            t.isBlank() -> EmptyScript(openEditor, { startImport("txt") }, { startImport("pdf") })
            else -> {
                val found = remember(t, play.characters) { detectSpeakers(t.lines(), play.characters) }
                if (found.isNotEmpty() && !namesHidden) {
                    FoundNamesCard(
                        found,
                        onAdd = { vm.addCharacters(play.id, listOf(it)); Sfx.person() },
                        onAddAll = { vm.addCharacters(play.id, found); Sfx.person() },
                        onHide = { namesHidden = true },
                    )
                }
                ScriptReader(
                    t, play.characters, play.marks,
                    onMark = { line, lt, color -> vm.setMark(play.id, line, lt, color) },
                    onEdit = openEditor,
                    onTxt = { startImport("txt") },
                    onPdf = { startImport("pdf") },
                    onCopy = {
                        clip.setText(AnnotatedString(t)); Sfx.add()
                        scope.launch { snack.showSnackbar("اتنسخ النص كله") }
                    },
                )
            }
        }
    }

    pending?.let { k ->
        AlertDialog(
            onDismissRequest = { pending = null },
            title = { Text("هتستبدل النص؟") },
            text = { Text("النص الحالي هيتشال ويتحط مكانه النص اللي في الملف الجديد.") },
            confirmButton = { TextButton(onClick = { pending = null; pick(k) }) { Text("استبدل") } },
            dismissButton = { TextButton(onClick = { pending = null }) { Text("إلغاء") } },
        )
    }
}

/** Speaker names found before «:» in the script that aren't characters yet. */
@Composable
private fun FoundNamesCard(names: List<String>, onAdd: (String) -> Unit, onAddAll: () -> Unit, onHide: () -> Unit) {
    Card(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("لقيت الأسامي دي قبل «:» في النص، تضيفهم كشخصيات؟", Modifier.weight(1f), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                IconButton(onClick = onHide) { Icon(Icons.Default.Close, "اقفل") }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                names.forEach { n -> AssistChip(onClick = { onAdd(n) }, label = { Text("+ $n") }) }
            }
            TextButton(onClick = onAddAll) { Text("ضيفهم كلهم") }
        }
    }
}

@Composable
private fun EmptyScript(onWrite: () -> Unit, onTxt: () -> Unit, onPdf: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text("لسه مفيش نص للمسرحية", fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text(
            "عشان التطبيق يلوّن سطورك، يكون كل سطر حوار بادئ باسم الشخصية وبعده «:».",
            textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(20.dp))
        val m = Modifier.fillMaxWidth().height(52.dp)
        Button(onClick = onWrite, modifier = m, shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = pal().stage, contentColor = Color.White)) {
            Icon(Icons.Default.EditNote, null); Spacer(Modifier.width(8.dp)); Text("اكتب أو الصق النص")
        }
        Spacer(Modifier.height(10.dp))
        OutlinedButton(onClick = onTxt, modifier = m, shape = RoundedCornerShape(14.dp)) {
            Icon(Icons.Default.UploadFile, null); Spacer(Modifier.width(8.dp)); Text("استورد ملف نص (.txt)")
        }
        Spacer(Modifier.height(10.dp))
        OutlinedButton(onClick = onPdf, modifier = m, shape = RoundedCornerShape(14.dp)) {
            Icon(Icons.Default.PictureAsPdf, null); Spacer(Modifier.width(8.dp)); Text("استورد PDF")
        }
    }
}
