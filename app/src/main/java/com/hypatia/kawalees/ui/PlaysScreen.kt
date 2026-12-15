@file:OptIn(ExperimentalMaterial3Api::class)

package com.hypatia.kawalees.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.TheaterComedy
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hypatia.kawalees.AppViewModel
import com.hypatia.kawalees.data.Play

@Composable
fun PlaysScreen(vm: AppViewModel, open: (String) -> Unit) {
    val data by vm.data.collectAsStateWithLifecycle()
    val sound by vm.sound.collectAsStateWithLifecycle()
    var add by remember { mutableStateOf(false) }
    var replay by remember { mutableIntStateOf(0) }
    var themes by remember { mutableStateOf(false) }
    val theme by vm.theme.collectAsStateWithLifecycle()
    val snack = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    Scaffold(
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { add = true },
                icon = { Icon(Icons.Default.Add, null) },
                text = { Text("مسرحية جديدة", fontWeight = FontWeight.Bold) },
                containerColor = pal().stage, contentColor = Color.White,
            )
        },
        snackbarHost = { SnackbarHost(snack) },
    ) { pad ->
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = pad.calculateBottomPadding() + 100.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Curtain("كواليس", "مسرحياتك، شخصياتك، ونصوصك", replay) {
                    HeaderBtn(if (sound) Icons.Default.MusicNote else Icons.Default.MusicOff, if (sound) "الصوت" else "صامت") {
                        vm.toggleSound(); Sfx.edit()
                    }
                    HeaderBtn(Icons.Default.Palette, "الثيم") { themes = true }
                    HeaderBtn(Icons.Default.Refresh, "الستارة") { replay++; Sfx.swoosh() }
                }
            }
            item {
                Text("المسرحيات", Modifier.padding(horizontal = 16.dp, vertical = 4.dp), fontSize = 26.sp, fontWeight = FontWeight.Bold)
            }
            if (data.plays.isEmpty()) {
                item {
                    Text(
                        "لسه مفيش مسرحيات.\nدوس «مسرحية جديدة» وابدأ بأول واحدة، وبعدها ضيف شخصياتها والنص.",
                        Modifier.fillMaxWidth().padding(32.dp), textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 26.sp,
                    )
                }
            }
            items(data.plays, key = { it.id }) { p ->
                PlayCard(
                    p, Modifier.padding(horizontal = 16.dp).animateItem(),
                    onClick = { Sfx.edit(); open(p.id) },
                    onDelete = { undoable(scope, snack, vm, "اتمسحت «${p.title}»") { vm.deletePlay(p.id) } },
                )
            }
        }
    }

    if (themes) ThemeDialog(theme, onDismiss = { themes = false }) { vm.setTheme(it); replay++; Sfx.swoosh() }
    if (add) {
        TwoFieldDialog("مسرحية جديدة", "اسم المسرحية", "", "الكاتب (اختياري)", "", "ضيف", onDismiss = { add = false }) { a, b ->
            if (a.isNotBlank()) {
                val id = vm.addPlay(a, b); Sfx.person(); add = false; open(id)
            }
        }
    }
}

@Composable
private fun PlayCard(p: Play, modifier: Modifier, onClick: () -> Unit, onDelete: () -> Unit) {
    Card(
        onClick = onClick, modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(56.dp).clip(RoundedCornerShape(16.dp))
                    .background(Brush.linearGradient(listOf(pal().curtain[1], pal().curtain[2]))),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Default.TheaterComedy, null, tint = Color(0xFFFFE7C2)) }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(p.title, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                if (p.author.isNotBlank()) Text(p.author, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                val n = p.characters.size
                Text(
                    countLabel(n, "شخصية واحدة", "شخصيتين", "شخصيات", "شخصية") + " · " + (if (p.scriptChars > 0) "النص موجود" else "من غير نص"),
                    fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                p.characters.find { it.mine }?.let {
                    Text("دوري: ${it.name}", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                }
            }
            IconButton(onClick = onDelete) { Icon(Icons.Default.Delete, "امسح ${p.title}", tint = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    }
}
