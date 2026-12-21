package eu.zerocatch.safety.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import kotlin.concurrent.thread
import kotlin.math.sin

class SirenPlayer {
    @Volatile
    private var running = false
    private var worker: Thread? = null
    private var track: AudioTrack? = null

    fun start() {
        if (running) return
        running = true
        worker = thread(name = "zerocatch-siren", isDaemon = true) {
            val sampleRate = 22_050
            val minBuffer = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
            )
            val audioTrack = AudioTrack(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .setLegacyStreamType(AudioManager.STREAM_ALARM)
                    .build(),
                AudioFormat.Builder()
                    .setSampleRate(sampleRate)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build(),
                minBuffer,
                AudioTrack.MODE_STREAM,
                AudioManager.AUDIO_SESSION_ID_GENERATE,
            )
            track = audioTrack
            audioTrack.play()
            val buffer = ShortArray(1024)
            var phase = 0.0
            var t = 0.0
            while (running) {
                for (i in buffer.indices) {
                    val sweep = 700.0 + 700.0 * ((sin(t) + 1.0) / 2.0)
                    phase += 2.0 * Math.PI * sweep / sampleRate
                    buffer[i] = (sin(phase) * Short.MAX_VALUE * 0.9).toInt().toShort()
                    t += 0.00035
                }
                audioTrack.write(buffer, 0, buffer.size)
            }
            runCatching { audioTrack.stop() }
            runCatching { audioTrack.release() }
        }
    }

    fun stop() {
        running = false
        worker?.join(400)
        worker = null
        track = null
    }
}
