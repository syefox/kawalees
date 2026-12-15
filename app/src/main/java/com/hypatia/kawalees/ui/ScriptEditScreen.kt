@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.hypatia.kawalees.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hypatia.kawalees.AppViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun ScriptEditScreen(vm: AppViewModel, pid: String, onBack: () -> Unit) {
    val data by vm.data.collectAsStateWithLifecycle()
    val title = data.plays.find { it.id == pid }?.title ?: ""
    var tfv by remember { mutableStateOf<TextFieldValue?>(null) }
    var saved by remember { mutableStateOf("") }
    val snack = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val cs = MaterialTheme.colorScheme

    LaunchedEffect(pid) {
        val s = vm.loadScript(pid); saved = s; tfv = TextFieldValue(s)
    }
    fun save() {
        val v = tfv ?: return
        if (v.text != saved) { vm.saveScript(pid, v.text); saved = v.text }
    }
    LaunchedEffect(tfv?.text) { delay(1500); save() } // autosave
    val exit = { save(); onBack() }
    BackHandler { exit() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("نص: $title", maxLines = 1) },
                navigationIcon = { IconButton(onClick = exit) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "رجوع") } },
                actions = {
                    IconButton(onClick = {
                        save(); Sfx.add(); scope.launch { snack.showSnackbar("اتحفظ") }
                    }) { Icon(Icons.Default.Check, "احفظ") }
                },
            )
        },
        snackbarHost = { SnackbarHost(snack) },
    ) { pad ->
        val v = tfv
        Box(
            Modifier.padding(pad).consumeWindowInsets(pad).imePadding().fillMaxSize(),
        ) {
            if (v == null) {
                CircularProgressIndicator(Modifier.align(Alignment.Center))
            } else {
                if (v.text.isEmpty()) {
                    Text(
                        "الصق أو اكتب نص المسرحية هنا.\n\nاكتب اسم الشخصية وبعده «:» في أول كل جملة، مثلاً:\nأحمد: أنا مش هسيب البيت ده.\n(يخرج من الباب)",
                        Modifier.padding(16.dp), color = cs.onSurfaceVariant, fontSize = 16.sp, lineHeight = 27.sp,
                    )
                }
                BasicTextField(
                    value = v, onValueChange = { tfv = it },
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    textStyle = TextStyle(color = cs.onBackground, fontSize = 16.sp, lineHeight = 27.sp, textDirection = TextDirection.Content),
                    cursorBrush = SolidColor(cs.primary),
                )
            }
        }
    }
}

