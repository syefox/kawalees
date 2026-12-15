package com.hypatia.kawalees.ui

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.Random
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.pow
import kotlin.math.sin

/** Small synthesized sound effects (no audio files), same sounds as the web version. */
object Sfx {
    @Volatile
    var enabled = true

    private const val SR = 22050
    private val exec = Executors.newSingleThreadScheduledExecutor()
    private val cache = ConcurrentHashMap<String, ShortArray>()

    private data class T(
        val f1: Double, val f2: Double, val d: Double,
        val delay: Double = 0.0, val vol: Double = 0.18, val tri: Boolean = false,
    )

    private fun synth(ts: List<T>): ShortArray {
        val total = ts.maxOf { it.delay + it.d } + 0.03
        val n = (total * SR).toInt()
        val buf = DoubleArray(n)
        for (t in ts) {
            val start = (t.delay * SR).toInt()
            val len = (t.d * SR).toInt()
            var ph = 0.0
            for (i in 0 until len) {
                val x = i.toDouble() / len
                val f = t.f1 * (t.f2 / t.f1).pow(x)
                ph += 2 * PI * f / SR
                val w = if (t.tri) (2 / PI) * asin(sin(ph)) else sin(ph)
                val tt = i.toDouble() / SR
                val env = if (tt < 0.01) tt / 0.01 else 0.001.pow((tt - 0.01) / (t.d - 0.01).coerceAtLeast(0.001))
                val j = start + i
                if (j < n) buf[j] += w * env * t.vol
            }
        }
        return ShortArray(n) { (buf[it].coerceIn(-1.0, 1.0) * 32767).toInt().toShort() }
    }

    private fun swooshBuf(): ShortArray {
        val n = (1.4 * SR).toInt()
        val noise = DoubleArray(n)
        val r = Random(7)
        var lo = 0.0
        var lo2 = 0.0
        for (i in 0 until n) {
            val x = i.toDouble() / n
            val env = sin(PI * x).pow(2)
            val a = 0.03 + 0.4 * x
            lo += a * ((r.nextDouble() * 2 - 1) - lo)
            lo2 += 0.02 * (lo - lo2)
            noise[i] = (lo - lo2) * env * 1.2
        }
        val chime = synth(listOf(392.0, 494.0, 587.0, 784.0).mapIndexed { i, f -> T(f, f, 0.6, 0.9 + i * 0.12, 0.07) })
        val m = maxOf(n, chime.size)
        return ShortArray(m) { i ->
            val v = (if (i < n) noise[i] else 0.0) + (if (i < chime.size) chime[i] / 32767.0 else 0.0)
            (v.coerceIn(-1.0, 1.0) * 32767).toInt().toShort()
        }
    }

    private fun build(k: String): ShortArray = when (k) {
        "add" -> synth(listOf(T(660.0, 990.0, 0.12, tri = true), T(990.0, 1320.0, 0.14, 0.06, 0.1)))
        "del" -> synth(listOf(T(520.0, 180.0, 0.18, vol = 0.15, tri = true)))
        "edit" -> synth(listOf(T(880.0, 880.0, 0.06, vol = 0.08)))
        "person" -> synth(listOf(523.0, 659.0, 784.0).mapIndexed { i, f -> T(f, f, 0.25, i * 0.07, 0.12) })
        "note" -> synth(listOf(T(392.0, 587.0, 0.2, vol = 0.12, tri = true)))
        else -> swooshBuf()
    }

    private fun play(k: String) {
        if (!enabled) return
        exec.execute {
            try {
                val s = cache.getOrPut(k) { build(k) }
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SR)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .setBufferSizeInBytes(s.size * 2)
                    .build()
                track.write(s, 0, s.size)
                track.play()
                exec.schedule({
                    try { track.stop() } catch (_: Exception) {}
                    track.release()
                }, s.size * 1000L / SR + 150, TimeUnit.MILLISECONDS)
            } catch (_: Exception) {
            }
        }
    }

    fun add() = play("add")
    fun del() = play("del")
    fun edit() = play("edit")
    fun person() = play("person")
    fun note() = play("note")
    fun swoosh() = play("swoosh")
}
