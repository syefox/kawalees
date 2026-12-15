package com.hypatia.kawalees

import android.os.Bundle
import android.graphics.Color as AndroidColor
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.hypatia.kawalees.ui.CharacterScreen
import com.hypatia.kawalees.ui.KTheme
import com.hypatia.kawalees.ui.PALETTES
import com.hypatia.kawalees.ui.PlayScreen
import com.hypatia.kawalees.ui.PlaysScreen
import com.hypatia.kawalees.ui.SceneScreen
import com.hypatia.kawalees.ui.ScriptEditScreen

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val theme by vm.theme.collectAsStateWithLifecycle()
            val p = PALETTES.getOrElse(theme) { PALETTES[0] }
            LaunchedEffect(p.dark) {
                val bars = if (p.dark) SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                else SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
            }
            // The whole app is Arabic, so lay it out right-to-left whatever the phone language is.
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                KTheme(p) {
                    Surface(color = MaterialTheme.colorScheme.background) { AppNav(vm) }
                }
            }
        }
    }
}

@Composable
private fun AppNav(vm: AppViewModel) {
    val nav = rememberNavController()
    val back: () -> Unit = { nav.popBackStack() }
    NavHost(nav, startDestination = "plays") {
        composable("plays") {
            PlaysScreen(vm) { pid -> nav.navigate("play/$pid") }
        }
        composable("play/{pid}") { e ->
            val pid = e.arguments?.getString("pid") ?: return@composable
            PlayScreen(
                vm, pid, onBack = back,
                openChar = { cid -> nav.navigate("char/$pid/$cid") },
                openEditor = { nav.navigate("edit/$pid") },
                openScene = { sid -> nav.navigate("scene/$pid/$sid") },
            )
        }
        composable("char/{pid}/{cid}") { e ->
            val pid = e.arguments?.getString("pid") ?: return@composable
            val cid = e.arguments?.getString("cid") ?: return@composable
            CharacterScreen(vm, pid, cid, onBack = back)
        }
        composable("scene/{pid}/{sid}") { e ->
            val pid = e.arguments?.getString("pid") ?: return@composable
            val sid = e.arguments?.getString("sid") ?: return@composable
            SceneScreen(vm, pid, sid, onBack = back)
        }
        composable("edit/{pid}") { e ->
            val pid = e.arguments?.getString("pid") ?: return@composable
            ScriptEditScreen(vm, pid, onBack = back)
        }
    }
}
