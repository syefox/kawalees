package com.hypatia.kawalees.data

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

fun newId(): String = UUID.randomUUID().toString().take(8)

/** Arabic-friendly comparison form: no tashkeel/tatweel, unified alef/yaa/taa marbuta, lower-case. */
fun normAr(s: String): String = s.trim()
    .replace(Regex("[\\u064B-\\u0652\\u0670\\u0640]"), "")
    .replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا')
    .replace('ة', 'ه').replace('ى', 'ي')
    .replace(Regex("\\s+"), " ")
    .lowercase()

data class Person(
    val id: String = newId(),
    val name: String,
    val rel: String,
    val desc: String = "",
    val tags: List<String> = emptyList(),
)

/** A note is text, a voice recording (audio = file name in app storage) or both. */
data class Note(
    val id: String = newId(),
    val text: String,
    val t: Long = System.currentTimeMillis(),
    val audio: String? = null,
    val dur: Long = 0,
)

data class Character(
    val id: String = newId(),
    val name: String,
    val mine: Boolean = false,
    val psy: List<String> = emptyList(),
    val phy: List<String> = emptyList(),
    val soc: List<String> = emptyList(),
    val people: List<Person> = emptyList(),
    val notes: List<Note> = emptyList(),
    val hideSug: Boolean = false,
) {
    fun dim(k: String): List<String> = when (k) {
        "psy" -> psy
        "phy" -> phy
        else -> soc
    }

    fun withDim(k: String, l: List<String>): Character = when (k) {
        "psy" -> copy(psy = l)
        "phy" -> copy(phy = l)
        else -> copy(soc = l)
    }

    val allTags: List<String> get() = psy + phy + soc
}

/** Meisner-style preparation for one scene: question key → answer. */
data class Scene(
    val id: String = newId(),
    val title: String,
    val a: Map<String, String> = emptyMap(),
    val t: Long = System.currentTimeMillis(),
)

/** A line the user coloured by hand in the script reader. */
data class Mark(val line: Int, val text: String, val color: Int)

data class Play(
    val id: String = newId(),
    val title: String,
    val author: String = "",
    val created: Long = System.currentTimeMillis(),
    val characters: List<Character> = emptyList(),
    val scriptChars: Int = 0,
    val marks: List<Mark> = emptyList(),
    val pdf: Boolean = false,
    val meisner: Boolean = false,
    val scenes: List<Scene> = emptyList(),
)

data class AppData(val plays: List<Play> = emptyList())

/** Keep hand-made highlights on the same lines after the script text is edited. */
fun resolveMarks(lines: List<String>, marks: List<Mark>): List<Mark> {
    val used = HashSet<Int>()
    return marks.mapNotNull { m ->
        val i = if (lines.getOrNull(m.line) == m.text && m.line !in used) m.line
        else lines.indices.filter { lines[it] == m.text && it !in used }.minByOrNull { kotlin.math.abs(it - m.line) }
        i?.let { used += it; m.copy(line = it) }
    }
}

/* ---------------- JSON ---------------- */

private fun JSONArray?.strings(): List<String> =
    if (this == null) emptyList() else List(length()) { optString(it) }

private fun List<String>.ja(): JSONArray = JSONArray().also { a -> forEach { a.put(it) } }

private inline fun <T> JSONArray?.objs(f: (JSONObject) -> T): List<T> =
    if (this == null) emptyList() else List(length()) { f(getJSONObject(it)) }

private fun Person.toJson() = JSONObject()
    .put("id", id).put("name", name).put("rel", rel).put("desc", desc).put("tags", tags.ja())

private fun Note.toJson() = JSONObject().put("id", id).put("text", text).put("t", t)
    .put("audio", audio ?: "").put("dur", dur)

private fun Mark.toJson() = JSONObject().put("line", line).put("text", text).put("color", color)

private fun Scene.toJson() = JSONObject().put("id", id).put("title", title).put("t", t)
    .put("a", JSONObject().also { o -> a.forEach { (k, v) -> o.put(k, v) } })

private fun Character.toJson() = JSONObject()
    .put("id", id).put("name", name).put("mine", mine).put("hideSug", hideSug)
    .put("psy", psy.ja()).put("phy", phy.ja()).put("soc", soc.ja())
    .put("people", JSONArray().also { a -> people.forEach { a.put(it.toJson()) } })
    .put("notes", JSONArray().also { a -> notes.forEach { a.put(it.toJson()) } })

private fun Play.toJson() = JSONObject()
    .put("id", id).put("title", title).put("author", author).put("created", created)
    .put("scriptChars", scriptChars).put("pdf", pdf).put("meisner", meisner)
    .put("scenes", JSONArray().also { a -> scenes.forEach { a.put(it.toJson()) } })
    .put("marks", JSONArray().also { a -> marks.forEach { a.put(it.toJson()) } })
    .put("characters", JSONArray().also { a -> characters.forEach { a.put(it.toJson()) } })

fun AppData.toJson(): String = JSONObject()
    .put("v", 2)
    .put("plays", JSONArray().also { a -> plays.forEach { a.put(it.toJson()) } })
    .toString()

private fun personOf(o: JSONObject) = Person(
    id = o.optString("id", newId()), name = o.optString("name"), rel = o.optString("rel", "mix"),
    desc = o.optString("desc"), tags = o.optJSONArray("tags").strings(),
)

private fun noteOf(o: JSONObject) = Note(
    id = o.optString("id", newId()), text = o.optString("text"), t = o.optLong("t"),
    audio = o.optString("audio").takeIf { it.isNotEmpty() }, dur = o.optLong("dur"),
)

private fun sceneOf(o: JSONObject): Scene {
    val ao = o.optJSONObject("a")
    val m = mutableMapOf<String, String>()
    ao?.keys()?.forEach { k -> m[k] = ao.optString(k) }
    return Scene(o.optString("id", newId()), o.optString("title"), m, o.optLong("t"))
}

private fun markOf(o: JSONObject) = Mark(o.optInt("line"), o.optString("text"), o.optInt("color"))

private fun characterOf(o: JSONObject) = Character(
    id = o.optString("id", newId()), name = o.optString("name"), mine = o.optBoolean("mine"),
    psy = o.optJSONArray("psy").strings(), phy = o.optJSONArray("phy").strings(),
    soc = o.optJSONArray("soc").strings(),
    people = o.optJSONArray("people").objs(::personOf),
    notes = o.optJSONArray("notes").objs(::noteOf),
    hideSug = o.optBoolean("hideSug"),
)

private fun playOf(o: JSONObject) = Play(
    id = o.optString("id", newId()), title = o.optString("title"), author = o.optString("author"),
    created = o.optLong("created"), scriptChars = o.optInt("scriptChars"),
    characters = o.optJSONArray("characters").objs(::characterOf),
    marks = o.optJSONArray("marks").objs(::markOf),
    pdf = o.optBoolean("pdf"),
    meisner = o.optBoolean("meisner"),
    scenes = o.optJSONArray("scenes").objs(::sceneOf),
)

fun appDataOf(s: String): AppData = AppData(JSONObject(s).optJSONArray("plays").objs(::playOf))
