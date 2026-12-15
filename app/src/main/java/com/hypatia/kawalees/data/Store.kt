package com.hypatia.kawalees.data

import android.content.Context
import java.io.File

/** Everything lives in the app's private storage: data.json, scripts/, pdf/, voice/. */
class Store(ctx: Context) {
    private val file = File(ctx.filesDir, "data.json")
    private val scripts = File(ctx.filesDir, "scripts").apply { mkdirs() }
    private val pdfs = File(ctx.filesDir, "pdf").apply { mkdirs() }
    private val voices = File(ctx.filesDir, "voice").apply { mkdirs() }
    private val prefs = ctx.getSharedPreferences("kawalees", Context.MODE_PRIVATE)

    fun load(): AppData = try {
        if (file.exists()) appDataOf(file.readText()) else AppData()
    } catch (e: Exception) {
        AppData()
    }

    @Synchronized
    fun save(d: AppData) {
        val tmp = File(file.path + ".tmp")
        tmp.writeText(d.toJson())
        if (!tmp.renameTo(file)) {
            file.writeText(tmp.readText()); tmp.delete()
        }
    }

    fun script(pid: String): String = File(scripts, "$pid.txt").let { if (it.exists()) it.readText() else "" }

    @Synchronized
    fun saveScript(pid: String, text: String) = File(scripts, "$pid.txt").writeText(text)

    fun pdfFile(pid: String) = File(pdfs, "$pid.pdf")
    fun voiceFile(name: String) = File(voices, name)

    /** Files of deleted plays/notes stay until the next launch, so "undo" can bring them back. */
    fun cleanUp(playIds: Set<String>, voiceNames: Set<String>) {
        scripts.listFiles()?.forEach { if (it.nameWithoutExtension !in playIds) it.delete() }
        pdfs.listFiles()?.forEach { if (it.nameWithoutExtension !in playIds) it.delete() }
        voices.listFiles()?.forEach { if (it.name !in voiceNames) it.delete() }
    }

    var sound: Boolean
        get() = prefs.getBoolean("sound", true)
        set(v) = prefs.edit().putBoolean("sound", v).apply()

    var theme: Int
        get() = prefs.getInt("theme", 0)
        set(v) = prefs.edit().putInt("theme", v).apply()
}
