package com.hypatia.kawalees.ui

import android.content.Context
import android.net.Uri
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import com.tom_roush.pdfbox.text.TextPosition
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction
import java.text.Normalizer
import kotlin.math.abs

private fun clean(s: String): String = s.removePrefix("﻿").replace("\r\n", "\n").replace('\r', '\n')

/** Reads a text file as UTF-8, falling back to Windows-1256 (old Arabic Word/Notepad files). */
suspend fun readTxt(ctx: Context, uri: Uri): String = withContext(Dispatchers.IO) {
    val bytes = ctx.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: ByteArray(0)
    val s = try {
        Charsets.UTF_8.newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)
            .decode(ByteBuffer.wrap(bytes)).toString()
    } catch (e: CharacterCodingException) {
        String(bytes, Charset.forName("windows-1256"))
    }
    clean(s)
}

/** Copies the picked PDF into the app, so it can be shown as-is and re-read later. */
suspend fun copyPdf(ctx: Context, uri: Uri, dest: File) = withContext(Dispatchers.IO) {
    ctx.contentResolver.openInputStream(uri)?.use { i -> dest.outputStream().use { o -> i.copyTo(o) } }
        ?: error("can't open")
}

/**
 * Text of a PDF.
 * mode 0 (default): rebuilds every line from where each letter sits on the page, the way you see it,
 *                   so Arabic comes out in reading order without flipping letters.
 * mode 1: the PDF's own text order (better for some files).
 */
suspend fun readPdf(ctx: Context, file: File, mode: Int = 0): String = withContext(Dispatchers.IO) {
    PDFBoxResourceLoader.init(ctx.applicationContext)
    PDDocument.load(file).use { doc ->
        val raw = if (mode == 1) {
            PDFTextStripper().getText(doc)
        } else {
            val st = PositionStripper()
            buildString {
                for (page in 1..doc.numberOfPages) {
                    st.glyphs.clear()
                    st.startPage = page
                    st.endPage = page
                    st.getText(doc)
                    append(layoutPage(st.glyphs))
                    append("\n\n")
                }
            }
        }
        clean(Normalizer.normalize(raw, Normalizer.Form.NFKC)).replace(Regex("\n{3,}"), "\n\n").trim()
    }
}

/** Collects every glyph with its position instead of writing text. */
private class PositionStripper : PDFTextStripper() {
    val glyphs = ArrayList<TextPosition>()
    override fun processTextPosition(text: TextPosition) {
        glyphs.add(text)
    }
}

private fun isArabic(c: Char) = c in '؀'..'ۿ' || c in 'ݐ'..'ݿ' || c in 'ﭐ'..'﷿' || c in 'ﹰ'..'﻿'
private fun isLtrRun(c: Char) = c in 'A'..'Z' || c in 'a'..'z' || c in '0'..'9' || c in '٠'..'٩'

private val MIRROR = mapOf('(' to ')', ')' to '(', '[' to ']', ']' to '[', '{' to '}', '}' to '{', '«' to '»', '»' to '«', '<' to '>', '>' to '<')

private class G(val x: Float, val y: Float, val w: Float, val h: Float, val u: String)

private fun layoutPage(raw: List<TextPosition>): String {
    val gs = raw.mapNotNull { t ->
        val u = t.unicode ?: return@mapNotNull null
        if (u.isEmpty()) null else G(t.xDirAdj, t.yDirAdj, t.widthDirAdj, t.heightDir.coerceAtLeast(1f), u)
    }
    if (gs.isEmpty()) return ""

    // group glyphs into lines by their baseline
    val lines = mutableListOf<MutableList<G>>()
    for (g in gs.sortedBy { it.y }) {
        val last = lines.lastOrNull()
        if (last != null && abs(last.first().y - g.y) <= maxOf(2f, last.first().h * 0.5f)) last += g
        else lines += mutableListOf(g)
    }

    val out = StringBuilder()
    var prevY = Float.NaN
    var prevH = 0f
    for (line in lines) {
        // drop duplicated glyphs (fake bold draws each letter twice)
        val uniq = mutableListOf<G>()
        for (g in line) if (uniq.none { it.u == g.u && abs(it.x - g.x) < 0.6f }) uniq += g

        val text = uniq.joinToString("") { it.u }
        val ar = text.count(::isArabic)
        val lat = text.count { it in 'A'..'Z' || it in 'a'..'z' }
        val rtl = ar > 0 && ar >= lat
        val ordered = if (rtl) uniq.sortedByDescending { it.x } else uniq.sortedBy { it.x }
        val widths = ordered.map { it.w }.filter { it > 0 }.sorted()
        val gapMin = maxOf(1f, (widths.getOrNull(widths.size / 2) ?: 4f) * 0.3f)

        val sb = StringBuilder()
        var prev: G? = null
        for (g in ordered) {
            val p = prev
            if (p != null && g.u != " " && !sb.endsWith(" ")) {
                val gap = if (rtl) p.x - (g.x + g.w) else g.x - (p.x + p.w)
                if (gap > gapMin) sb.append(' ')
            }
            sb.append(g.u)
            prev = g
        }
        var s = sb.toString()
        if (rtl) s = fixRtlLine(s)

        // keep paragraph breaks: a big vertical jump becomes a blank line
        val y = line.first().y
        if (!prevY.isNaN() && y - prevY > prevH * 1.9f) out.append('\n')
        out.append(s.trim()).append('\n')
        prevY = y; prevH = line.first().h
    }
    return out.toString()
}

/** In a right-to-left line built visually, numbers/Latin words read backwards and brackets face the wrong way. */
private fun fixRtlLine(s: String): String {
    val sb = StringBuilder()
    var i = 0
    while (i < s.length) {
        val c = s[i]
        if (isLtrRun(c)) {
            var j = i
            while (j < s.length && (isLtrRun(s[j]) || (s[j] in ".,:/-" && j + 1 < s.length && isLtrRun(s[j + 1])))) j++
            sb.append(s.substring(i, j).reversed())
            i = j
        } else {
            sb.append(MIRROR[c] ?: c)
            i++
        }
    }
    return sb.toString()
}
