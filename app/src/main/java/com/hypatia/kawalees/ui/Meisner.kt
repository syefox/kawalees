@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.hypatia.kawalees.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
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
import com.hypatia.kawalees.data.Scene
import kotlinx.coroutines.launch

/** One question of the scene preparation. Questions with the same [group] are shown together. */
data class MQ(val key: String, val group: String, val title: String, val hint: String)

val MEISNER = listOf(
    MQ("about", "ما الذي يدور هذا المشهد حوله؟", "ما الذي يدور هذا المشهد حوله؟", "الحدث الأساسي في جملة أو اتنين: إيه اللي بيحصل فعلاً؟"),
    MQ("others", "من؟", "علاقتي بالأشخاص الآخرين", "مين معايا في المشهد، وأنا بالنسبة لكل واحد إيه؟"),
    MQ("self", "من؟", "علاقتي بنفسي", "أنا شايف نفسي إزاي في اللحظة دي؟"),
    MQ("place", "من؟", "علاقتي بالمكان اللي أنا فيه", "المكان ده بالنسبة لي إيه؟ بيفكرني بإيه؟"),
    MQ("loves", "من؟", "أشياء أحبها فيه", "حاجات في المكان أو في الناس بحبها"),
    MQ("hates", "من؟", "أشياء أكرهها فيه", "حاجات بتضايقني أو بكرهها"),
    MQ("bio", "من؟", "نبذة", "خلفية سريعة عني قبل المشهد ده"),
    MQ("when", "متى؟", "موعد المشهد", "الساعة، اليوم، الموسم، وإيه اللي حصل قبله على طول"),
    MQ("where", "أين؟", "مكان المشهد", "المكان بالتفصيل: شكله، ريحته، صوته، حرارته"),
    MQ("why", "لماذا؟", "لماذا يُقال هذا الكلام الآن؟", "إيه اللي خلّى الكلام ده يطلع دلوقتي بالذات ومش قبل كده أو بعده؟"),
)

private val GROUPS = MEISNER.map { it.group }.distinct()

fun sceneProgress(s: Scene): Int = MEISNER.count { !s.a[it.key].isNullOrBlank() }

fun sceneText(play: Play, s: Scene): String = buildString {
    appendLine("${play.title} — ${s.title}")
    GROUPS.forEach { g ->
        appendLine(); appendLine(g)
        MEISNER.filter { it.group == g }.forEach { q ->
            val v = s.a[q.key].orEmpty().trim()
            if (q.title != g) append("• ${q.title}: ") else append("• ")
            appendLine(v.ifEmpty { "—" })
        }
    }
}

/* ---------------- scenes tab (inside a play) ---------------- */

@Composable
fun ScenesTab(play: Play, open: (String) -> Unit, onDelete: (Scene) -> Unit) {
    val cs = MaterialTheme.colorScheme
    if (play.scenes.isEmpty()) {
        Column(
            Modifier.fillMaxSize().padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
        ) {
            Text("تحضير المشاهد بطريقة مايزنر", fontSize = 20.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Spacer(Modifier.height(8.dp))
            Text(
                "لكل مشهد: ما الذي يدور حوله؟ من؟ متى؟ أين؟ لماذا؟\nدوس «مشهد جديد» وابدأ.",
                textAlign = TextAlign.Center, color = cs.onSurfaceVariant, lineHeight = 26.sp,
            )
        }
        return
    }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(play.scenes, key = { it.id }) { s ->
            val done = sceneProgress(s)
            Card(
                onClick = { Sfx.edit(); open(s.id) }, modifier = Modifier.fillMaxWidth().animateItem(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = cs.surfaceVariant),
                border = BorderStroke(1.dp, if (done == MEISNER.size) K.gold else cs.outlineVariant),
            ) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(46.dp).clip(CircleShape).background(pal().stage),
                        contentAlignment = Alignment.Center,
                    ) { Text("${play.scenes.indexOf(s) + 1}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp) }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(s.title, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        s.a["about"]?.takeIf { it.isNotBlank() }?.let {
                            Text(it, fontSize = 14.sp, color = cs.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            LinearProgressIndicator(
                                progress = { done / MEISNER.size.toFloat() },
                                modifier = Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(3.dp)),
                                color = if (done == MEISNER.size) K.gold else cs.primary,
                                trackColor = cs.outline,
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("$done/${MEISNER.size}", fontSize = 12.sp, color = cs.onSurfaceVariant)
                        }
                    }
                    IconButton(onClick = { onDelete(s) }) { Icon(Icons.Default.Close, "امسح ${s.title}", tint = cs.onSurfaceVariant) }
                }
            }
        }
    }
}

/* ---------------- one scene ---------------- */

@Composable
fun SceneScreen(vm: AppViewModel, pid: String, sid: String, onBack: () -> Unit) {
    val data by vm.data.collectAsStateWithLifecycle()
    val play = data.plays.find { it.id == pid }
    val scene = play?.scenes?.find { it.id == sid }
    if (play == null || scene == null) {
        LaunchedEffect(Unit) { onBack() }; return
    }
    val me = play.characters.find { it.mine }
    val snack = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val clip = LocalClipboardManager.current
    var rename by remember { mutableStateOf(false) }
    val cs = MaterialTheme.colorScheme
    val done = sceneProgress(scene)
    val setAnswer: (String, String) -> Unit = { k, v -> vm.updateScene(pid, sid) { it.copy(a = it.a + (k to v)) } }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(scene.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("تحضير مايزنر · ${play.title}", fontSize = 13.sp, color = cs.onSurfaceVariant)
                    }
                },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "رجوع") } },
                actions = {
                    IconButton(onClick = { rename = true }) { Icon(Icons.Default.Edit, "غيّر اسم المشهد") }
                    IconButton(onClick = {
                        clip.setText(AnnotatedString(sceneText(play, scene))); Sfx.add()
                        scope.launch { snack.showSnackbar("اتنسخ تحضير المشهد") }
                    }) { Icon(Icons.Default.ContentCopy, "انسخ كنص") }
                },
            )
        },
        snackbarHost = { SnackbarHost(snack) },
    ) { pad ->
        LazyColumn(
            Modifier.fillMaxSize().imePadding(),
            contentPadding = PaddingValues(
                start = 16.dp, end = 16.dp,
                top = pad.calculateTopPadding() + 8.dp, bottom = pad.calculateBottomPadding() + 40.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LinearProgressIndicator(
                            progress = { done / MEISNER.size.toFloat() },
                            modifier = Modifier.weight(1f).height(8.dp).clip(RoundedCornerShape(4.dp)),
                            color = if (done == MEISNER.size) K.gold else cs.primary, trackColor = cs.outline,
                        )
                        Spacer(Modifier.width(10.dp))
                        Text("$done من ${MEISNER.size}", fontWeight = FontWeight.SemiBold)
                    }
                    if (me == null) {
                        Text(
                            "علّم دورك بالنجمة في الشخصيات عشان تقدر تجيب علاقاتك وصفاتك من التحليل بدوسة.",
                            fontSize = 13.sp, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                }
            }
            GROUPS.forEachIndexed { gi, g ->
                item(key = g) {
                    QuestionGroup(gi + 1, g, MEISNER.filter { it.group == g }, scene, me, setAnswer)
                }
            }
        }
    }

    if (rename) {
        EditTextDialog("اسم المشهد", scene.title, onDismiss = { rename = false }) { v ->
            if (v.isNotBlank()) vm.updateScene(pid, sid) { it.copy(title = v) }
            rename = false
        }
    }
}

@Composable
private fun QuestionGroup(n: Int, group: String, qs: List<MQ>, scene: Scene, me: Character?, set: (String, String) -> Unit) {
    val cs = MaterialTheme.colorScheme
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = cs.surfaceVariant),
        border = BorderStroke(1.dp, cs.outlineVariant),
    ) {
        Row(
            Modifier.fillMaxWidth().background(pal().stage).padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(30.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.2f)), contentAlignment = Alignment.Center) {
                Text("$n", color = Color.White, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(10.dp))
            Text(group, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            qs.forEach { q -> key(q.key) { Answer(q, showTitle = qs.size > 1 || q.title != group, scene, me, set) } }
        }
    }
}

@Composable
private fun Answer(q: MQ, showTitle: Boolean, scene: Scene, me: Character?, set: (String, String) -> Unit) {
    val cs = MaterialTheme.colorScheme
    var v by remember(scene.id, q.key) { mutableStateOf(scene.a[q.key].orEmpty()) }
    val put: (String) -> Unit = { nv -> v = nv; set(q.key, nv) }
    val append: (String) -> Unit = { line -> put(if (v.isBlank()) line else v.trimEnd() + "\n" + line); Sfx.add() }
    Column {
        if (showTitle) Text(q.title, fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.padding(bottom = 4.dp))
        OutlinedTextField(
            v, put, Modifier.fillMaxWidth(),
            placeholder = { Text(q.hint, fontSize = 14.sp) },
            minLines = 2, shape = RoundedCornerShape(12.dp),
        )
        // helpers that pull from the character analysis
        if (me != null) {
            when (q.key) {
                "others" -> if (me.people.isNotEmpty()) {
                    Helper("من شبكة ${me.name}:") {
                        me.people.forEach { p ->
                            AssistChip(onClick = {
                                val extra = listOf(p.desc, p.tags.joinToString("، ")).filter { it.isNotBlank() }.joinToString(" — ")
                                append("• ${p.name} (${relOf(p.rel).label})" + if (extra.isNotEmpty()) ": $extra" else ": ")
                            }, label = { Text("+ ${p.name}") })
                        }
                    }
                }
                "self" -> if (me.psy.isNotEmpty()) {
                    Helper("من البعد النفسي:") {
                        me.psy.forEach { t -> AssistChip(onClick = { append("• $t") }, label = { Text("+ $t") }) }
                    }
                }
                "bio" -> if (me.allTags.isNotEmpty()) {
                    Helper(null) {
                        AssistChip(onClick = {
                            append(DIMS.filter { me.dim(it.k).isNotEmpty() }.joinToString("\n") { d -> "${d.title}: ${me.dim(d.k).joinToString("، ")}" })
                        }, label = { Text("اكتب النبذة من تحليل ${me.name}") })
                    }
                }
                else -> {}
            }
        }
    }
}

@Composable
private fun Helper(label: String?, content: @Composable () -> Unit) {
    Column(Modifier.padding(top = 6.dp)) {
        label?.let { Text(it, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) { content() }
    }
}
