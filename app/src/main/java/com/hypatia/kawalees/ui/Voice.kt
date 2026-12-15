package com.hypatia.kawalees.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.os.SystemClock
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.delay
import java.io.File
import java.util.Locale
import kotlin.math.sqrt

fun fmtMs(ms: Long): String = String.format(Locale.US, "%d:%02d", ms / 60000, (ms / 1000) % 60)

class VoiceRecorder(private val ctx: Context) {
    private var rec: MediaRecorder? = null
    private var file: File? = null
    private var startedAt = 0L

    fun start(f: File): Boolean = try {
        val r = if (Build.VERSION.SDK_INT >= 31) MediaRecorder(ctx) else @Suppress("DEPRECATION") MediaRecorder()
        rec = r
        r.setAudioSource(MediaRecorder.AudioSource.MIC)
        r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
        r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
        r.setAudioEncodingBitRate(96_000)
        r.setAudioSamplingRate(44_100)
        r.setOutputFile(f.absolutePath)
        r.prepare()
        r.start()
        file = f
        startedAt = SystemClock.elapsedRealtime()
        true
    } catch (e: Exception) {
        rec?.release(); rec = null; f.delete(); false
    }

    fun amplitude(): Int = try { rec?.maxAmplitude ?: 0 } catch (_: Exception) { 0 }

    /** Returns the duration in ms, or null if the recording was too short / failed. */
    fun stop(): Long? {
        val r = rec ?: return null
        rec = null
        val d = SystemClock.elapsedRealtime() - startedAt
        return try {
            r.stop(); r.release()
            if (d < 500) { file?.delete(); null } else d
        } catch (e: Exception) {
            r.release(); file?.delete(); null
        }
    }

    fun cancel() {
        val r = rec ?: return
        rec = null
        try { r.stop() } catch (_: Exception) {}
        r.release(); file?.delete()
    }
}

/** One shared player per screen, so starting a note stops the previous one. */
class VoicePlayer {
    var playingId by mutableStateOf<String?>(null)
        private set
    var paused by mutableStateOf(false)
        private set
    var pos by mutableIntStateOf(0)
        private set
    var dur by mutableIntStateOf(0)
        private set
    private var mp: MediaPlayer? = null

    fun toggle(id: String, f: File) {
        val m = mp
        if (playingId == id && m != null) {
            if (m.isPlaying) { m.pause(); paused = true } else { m.start(); paused = false }
            return
        }
        release()
        try {
            val n = MediaPlayer()
            n.setDataSource(f.absolutePath)
            n.prepare()
            n.setOnCompletionListener { release() }
            n.start()
            mp = n; playingId = id; dur = n.duration; pos = 0; paused = false
        } catch (e: Exception) {
            release()
        }
    }

    fun seek(ms: Int) { mp?.seekTo(ms); pos = ms }
    fun tick() { mp?.let { if (it.isPlaying) pos = it.currentPosition } }
    fun isPlaying(id: String) = playingId == id && !paused

    fun release() {
        mp?.release(); mp = null; playingId = null; pos = 0; paused = false
    }
}

/** Text field + mic. While recording it turns into a live waveform with cancel / save. */
@Composable
fun NoteComposer(
    newFile: () -> File,
    onText: (String) -> Unit,
    onVoice: (fileName: String, dur: Long, caption: String) -> Unit,
    onError: (String) -> Unit,
) {
    val ctx = LocalContext.current
    val recorder = remember { VoiceRecorder(ctx) }
    DisposableEffect(Unit) { onDispose { recorder.cancel() } }
    var text by remember { mutableStateOf("") }
    var recording by remember { mutableStateOf(false) }
    var file by remember { mutableStateOf<File?>(null) }
    var elapsed by remember { mutableLongStateOf(0L) }
    val amps = remember { mutableStateListOf<Float>() }
    val stage = pal().stage
    val cs = MaterialTheme.colorScheme

    fun startRec() {
        val f = newFile()
        if (recorder.start(f)) { file = f; amps.clear(); recording = true } else onError("مقدرتش أبدأ التسجيل")
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) startRec() else onError("محتاج إذن المايك عشان تسجل فويس نوت")
    }
    LaunchedEffect(recording) {
        val t0 = SystemClock.elapsedRealtime()
        while (recording) {
            elapsed = SystemClock.elapsedRealtime() - t0
            amps.add(sqrt(recorder.amplitude() / 32767f).coerceIn(0.06f, 1f))
            if (amps.size > 48) amps.removeAt(0)
            delay(80)
        }
    }

    if (recording) {
        val pulse by rememberInfiniteTransition(label = "rec").animateFloat(0.7f, 1.2f, infiniteRepeatable(tween(600), RepeatMode.Reverse), label = "rec")
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = cs.surfaceVariant),
            border = BorderStroke(1.5.dp, Color(0xFFE53935)),
        ) {
            Column(Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(14.dp).scale(pulse).clip(CircleShape).background(Color(0xFFE53935)))
                    Spacer(Modifier.width(10.dp))
                    Text("بيسجل…  ${fmtMs(elapsed)}", fontWeight = FontWeight.Bold)
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = { recorder.cancel(); recording = false; Sfx.del() }) { Icon(Icons.Default.Close, "إلغاء التسجيل") }
                    FilledIconButton(
                        onClick = {
                            val d = recorder.stop(); recording = false
                            val f = file
                            if (d != null && f != null) { onVoice(f.name, d, text.trim()); text = "" } else onError("التسجيل قصير قوي")
                        },
                        colors = IconButtonDefaults.filledIconButtonColors(containerColor = Color(0xFFE53935), contentColor = Color.White),
                    ) { Icon(Icons.Default.Stop, "وقّف واحفظ") }
                }
                Canvas(Modifier.fillMaxWidth().height(44.dp).padding(top = 8.dp)) {
                    val n = 48
                    val bw = size.width / n
                    amps.forEachIndexed { i, a ->
                        val h = size.height * a
                        drawRoundRect(
                            stage.copy(alpha = 0.5f + a / 2), topLeft = Offset(size.width - (amps.size - i) * bw, (size.height - h) / 2),
                            size = Size(bw * 0.6f, h), cornerRadius = CornerRadius(bw),
                        )
                    }
                }
                OutlinedTextField(
                    text, { text = it }, Modifier.fillMaxWidth().padding(top = 6.dp),
                    placeholder = { Text("تعليق على التسجيل (اختياري)") }, singleLine = true, shape = RoundedCornerShape(12.dp),
                )
            }
        }
    } else {
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(text, { text = it }, Modifier.weight(1f), placeholder = { Text("اكتب ملاحظة… أو سجّل بصوتك") }, minLines = 2, shape = RoundedCornerShape(14.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                FilledIconButton(
                    onClick = {
                        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) startRec()
                        else permission.launch(Manifest.permission.RECORD_AUDIO)
                    },
                    modifier = Modifier.size(width = 64.dp, height = 44.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = Color(0xFFE53935), contentColor = Color.White),
                ) { Icon(Icons.Default.Mic, "سجّل فويس نوت") }
                Button(
                    onClick = { if (text.isNotBlank()) { onText(text.trim()); text = "" } },
                    modifier = Modifier.size(width = 64.dp, height = 44.dp),
                    contentPadding = PaddingValues(0.dp), shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = stage, contentColor = Color.White),
                ) { Text("ضيف", fontWeight = FontWeight.Bold) }
            }
        }
    }
}

/** Play / pause, seek bar and time for a recorded note. */
@Composable
fun VoiceBar(id: String, file: File, durMs: Long, player: VoicePlayer) {
    val cs = MaterialTheme.colorScheme
    val active = player.playingId == id
    val total = if (active && player.dur > 0) player.dur else durMs.toInt()
    if (!file.exists()) {
        Text("التسجيل مش موجود", color = cs.onSurfaceVariant, fontSize = 13.sp, modifier = Modifier.padding(8.dp)); return
    }
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
        FilledIconButton(
            onClick = { player.toggle(id, file); Sfx.edit() },
            colors = IconButtonDefaults.filledIconButtonColors(containerColor = pal().stage, contentColor = Color.White),
        ) { Icon(if (player.isPlaying(id)) Icons.Default.Pause else Icons.Default.PlayArrow, if (player.isPlaying(id)) "وقّف" else "شغّل") }
        Slider(
            value = if (active && total > 0) player.pos.toFloat() / total else 0f,
            onValueChange = { if (active) player.seek((it * total).toInt()) },
            modifier = Modifier.weight(1f).padding(horizontal = 6.dp),
        )
        Text(
            if (active) "${fmtMs(player.pos.toLong())} / ${fmtMs(total.toLong())}" else fmtMs(durMs),
            fontSize = 12.sp, color = cs.onSurfaceVariant,
        )
    }
}
