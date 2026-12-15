package com.hypatia.kawalees.ui

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

private class PdfDoc(file: File) {
    private val fd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
    private val renderer = PdfRenderer(fd)
    private val lock = Mutex()
    val count = renderer.pageCount

    suspend fun render(i: Int, width: Int): Bitmap = lock.withLock {
        withContext(Dispatchers.IO) {
            val page = renderer.openPage(i)
            try {
                val h = (width * page.height / page.width.toFloat()).toInt().coerceAtLeast(1)
                val b = Bitmap.createBitmap(width, h, Bitmap.Config.ARGB_8888)
                b.eraseColor(android.graphics.Color.WHITE)
                page.render(b, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                b
            } finally {
                page.close()
            }
        }
    }

    fun close() {
        try { renderer.close() } catch (_: Exception) {}
        try { fd.close() } catch (_: Exception) {}
    }
}

/** The original PDF, page by page, exactly as it looks. Pinch to zoom. */
@Composable
fun PdfPages(file: File, modifier: Modifier = Modifier) {
    val doc by produceState<PdfDoc?>(null, file) {
        value = withContext(Dispatchers.IO) { try { PdfDoc(file) } catch (e: Exception) { null } }
        awaitDispose { value?.close() }
    }
    var zoom by remember { mutableFloatStateOf(1f) }
    val d = doc
    if (d == null) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    val hScroll = rememberScrollState()
    Box(modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 90.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(d.count) { i ->
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val pageW = maxWidth * zoom
                    val px = (constraints.maxWidth * zoom).toInt().coerceIn(200, 2400)
                    val bmp by produceState<Bitmap?>(null, d, i, px) { value = d.render(i, px) }
                    val b = bmp
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.fillMaxWidth().horizontalScroll(hScroll)) {
                            if (b != null) {
                                Image(
                                    b.asImageBitmap(), "صفحة ${i + 1}",
                                    Modifier.width(pageW).clip(RoundedCornerShape(6.dp)),
                                    contentScale = ContentScale.FillWidth,
                                )
                            } else {
                                Box(Modifier.width(pageW).aspectRatio(0.707f).clip(RoundedCornerShape(6.dp)).background(MaterialTheme.colorScheme.surfaceVariant))
                            }
                        }
                        Text("${i + 1} / ${d.count}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
                    }
                }
            }
        }
        Row(
            Modifier.align(Alignment.BottomCenter).padding(16.dp)
                .clip(RoundedCornerShape(50)).background(MaterialTheme.colorScheme.surfaceVariant),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = { zoom = (zoom - 0.25f).coerceAtLeast(1f) }) { Icon(Icons.Default.ZoomOut, "صغّر") }
            Text("${(zoom * 100).toInt()}%", fontSize = 13.sp)
            IconButton(onClick = { zoom = (zoom + 0.25f).coerceAtMost(3f) }) { Icon(Icons.Default.ZoomIn, "كبّر") }
        }
    }
}
