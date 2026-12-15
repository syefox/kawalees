package com.hypatia.kawalees

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.hypatia.kawalees.data.AppData
import com.hypatia.kawalees.data.Character
import com.hypatia.kawalees.data.Mark
import com.hypatia.kawalees.data.Play
import com.hypatia.kawalees.data.Scene
import com.hypatia.kawalees.data.Store
import com.hypatia.kawalees.data.newId
import com.hypatia.kawalees.data.resolveMarks
import com.hypatia.kawalees.ui.Sfx
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val store = Store(app)
    private val io = Mutex()

    private val _data = MutableStateFlow(store.load())
    val data: StateFlow<AppData> = _data.asStateFlow()

    private val _sound = MutableStateFlow(store.sound)
    val sound: StateFlow<Boolean> = _sound.asStateFlow()

    private val _theme = MutableStateFlow(store.theme)
    val theme: StateFlow<Int> = _theme.asStateFlow()

    init {
        Sfx.enabled = _sound.value
        viewModelScope.launch(Dispatchers.IO) {
            val d = _data.value
            val voices = d.plays.flatMap { p -> p.characters.flatMap { c -> c.notes.mapNotNull { it.audio } } }.toSet()
            io.withLock { store.cleanUp(d.plays.map { it.id }.toSet(), voices) }
        }
    }

    fun toggleSound() {
        val v = !_sound.value
        _sound.value = v; store.sound = v; Sfx.enabled = v
    }

    fun setTheme(i: Int) {
        _theme.value = i; store.theme = i
    }

    private fun persist() {
        viewModelScope.launch(Dispatchers.IO) { io.withLock { store.save(_data.value) } }
    }

    private fun edit(f: (AppData) -> AppData) {
        _data.update(f); persist()
    }

    /** For undo: take a snapshot before a delete, put it back if the user taps "تراجع". */
    fun snapshot(): AppData = _data.value
    fun restore(d: AppData) {
        _data.value = d; persist()
    }

    /* ---- plays ---- */
    fun addPlay(title: String, author: String): String {
        val p = Play(title = title.trim(), author = author.trim())
        edit { it.copy(plays = listOf(p) + it.plays) }
        return p.id
    }

    fun updatePlay(pid: String, f: (Play) -> Play) =
        edit { d -> d.copy(plays = d.plays.map { if (it.id == pid) f(it) else it }) }

    fun deletePlay(pid: String) = edit { d -> d.copy(plays = d.plays.filter { it.id != pid }) }

    /* ---- characters ---- */
    fun addCharacter(pid: String, name: String, mine: Boolean): String {
        val c = Character(name = name.trim(), mine = mine)
        updatePlay(pid) { p ->
            p.copy(characters = (if (mine) p.characters.map { it.copy(mine = false) } else p.characters) + c)
        }
        return c.id
    }

    fun addCharacters(pid: String, names: List<String>) = updatePlay(pid) { p ->
        p.copy(characters = p.characters + names.map { Character(name = it.trim()) })
    }

    fun updateChar(pid: String, cid: String, f: (Character) -> Character) =
        updatePlay(pid) { p -> p.copy(characters = p.characters.map { if (it.id == cid) f(it) else it }) }

    fun setMine(pid: String, cid: String, mine: Boolean) = updatePlay(pid) { p ->
        p.copy(characters = p.characters.map {
            when {
                it.id == cid -> it.copy(mine = mine)
                mine -> it.copy(mine = false)
                else -> it
            }
        })
    }

    fun deleteCharacter(pid: String, cid: String) =
        updatePlay(pid) { p -> p.copy(characters = p.characters.filter { it.id != cid }) }

    /* ---- scripts, pdf, highlights ---- */
    suspend fun loadScript(pid: String): String = withContext(Dispatchers.IO) { io.withLock { store.script(pid) } }

    fun saveScript(pid: String, text: String) {
        val lines = text.lines()
        updatePlay(pid) { it.copy(scriptChars = text.length, marks = resolveMarks(lines, it.marks)) }
        viewModelScope.launch(Dispatchers.IO) { io.withLock { store.saveScript(pid, text) } }
    }

    fun pdfFile(pid: String): File = store.pdfFile(pid)

    fun setMark(pid: String, line: Int, text: String, color: Int?) = updatePlay(pid) { p ->
        val rest = p.marks.filterNot { it.line == line }
        p.copy(marks = if (color == null) rest else rest + Mark(line, text, color))
    }

    /* ---- Meisner scenes ---- */
    fun addScene(pid: String, title: String): String {
        val sc = Scene(title = title.trim())
        updatePlay(pid) { it.copy(scenes = it.scenes + sc) }
        return sc.id
    }

    fun updateScene(pid: String, sid: String, f: (Scene) -> Scene) =
        updatePlay(pid) { p -> p.copy(scenes = p.scenes.map { if (it.id == sid) f(it) else it }) }

    fun deleteScene(pid: String, sid: String) =
        updatePlay(pid) { p -> p.copy(scenes = p.scenes.filter { it.id != sid }) }

    /* ---- voice notes ---- */
    fun voiceFile(name: String): File = store.voiceFile(name)
    fun newVoiceFile(): File = store.voiceFile("${newId()}.m4a")
}
