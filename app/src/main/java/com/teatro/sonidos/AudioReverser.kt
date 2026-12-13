package com.teatro.sonidos

import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import java.io.BufferedOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Crea una copia al revés (WAV) de un audio MP3, M4A, OGG, WAV, etc. */
object AudioReverser {
    // Unos 10 minutos en estéreo: de sobra para un efecto.
    private const val MAX_PCM_BYTES = 110L * 1024 * 1024

    private class PcmInfo(val sampleRate: Int, val channels: Int)

    fun reverse(source: File, target: File) {
        target.parentFile?.mkdirs()
        val pcm = File(target.path + ".pcm")
        val partial = File(target.path + ".tmp")
        try {
            val info = decode(source, pcm)
            writeReversedWav(pcm, partial, info.sampleRate, info.channels)
            check(partial.renameTo(target)) { "No se pudo guardar el audio invertido." }
        } finally {
            pcm.delete()
            partial.delete()
        }
    }

    /** Descomprime el audio a muestras de 16 bits. */
    private fun decode(source: File, pcm: File): PcmInfo {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            extractor.setDataSource(source.absolutePath)
            val track = (0 until extractor.trackCount).firstOrNull {
                extractor.getTrackFormat(it).getString(MediaFormat.KEY_MIME)!!.startsWith("audio/")
            } ?: error("El archivo no tiene audio.")
            val input = extractor.getTrackFormat(track)
            extractor.selectTrack(track)

            val decoder = MediaCodec.createDecoderByType(input.getString(MediaFormat.KEY_MIME)!!)
            codec = decoder
            decoder.configure(input, null, null, 0)
            decoder.start()

            var output = decoder.outputFormat
            val buffer = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false
            var written = 0L
            var idle = 0

            BufferedOutputStream(pcm.outputStream()).use { out ->
                while (!outputDone) {
                    if (!inputDone) {
                        val i = decoder.dequeueInputBuffer(10_000)
                        if (i >= 0) {
                            val size = extractor.readSampleData(decoder.getInputBuffer(i)!!, 0)
                            if (size < 0) {
                                decoder.queueInputBuffer(i, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                inputDone = true
                            } else {
                                decoder.queueInputBuffer(i, 0, size, extractor.sampleTime, 0)
                                extractor.advance()
                            }
                        }
                    }
                    val o = decoder.dequeueOutputBuffer(buffer, 10_000)
                    if (o >= 0) {
                        idle = 0
                        val data = decoder.getOutputBuffer(o)!!
                        data.position(buffer.offset)
                        data.limit(buffer.offset + buffer.size)
                        val bytes = to16Bit(data.slice().order(ByteOrder.nativeOrder()), encodingOf(output))
                        written += bytes.size
                        check(written <= MAX_PCM_BYTES) { "El audio es demasiado largo para invertirlo." }
                        out.write(bytes)
                        decoder.releaseOutputBuffer(o, false)
                        outputDone = buffer.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0
                    } else if (o == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                        output = decoder.outputFormat
                    } else if (inputDone) {
                        // Evita quedar esperando para siempre con un archivo dañado.
                        check(++idle < 500) { "No se pudo leer el audio completo." }
                    }
                }
            }
            check(written > 0) { "El audio está vacío." }
            return PcmInfo(
                output.getInteger(MediaFormat.KEY_SAMPLE_RATE),
                output.getInteger(MediaFormat.KEY_CHANNEL_COUNT),
            )
        } finally {
            codec?.release()
            extractor.release()
        }
    }

    private fun encodingOf(format: MediaFormat): Int =
        if (format.containsKey(MediaFormat.KEY_PCM_ENCODING)) {
            format.getInteger(MediaFormat.KEY_PCM_ENCODING)
        } else {
            AudioFormat.ENCODING_PCM_16BIT
        }

    private fun to16Bit(data: ByteBuffer, encoding: Int): ByteArray {
        if (encoding == AudioFormat.ENCODING_PCM_16BIT) {
            return ByteArray(data.remaining()).also { data.get(it) }
        }
        check(encoding == AudioFormat.ENCODING_PCM_FLOAT) { "Formato de audio no compatible." }
        val floats = data.asFloatBuffer()
        val result = ByteBuffer.allocate(floats.remaining() * 2).order(ByteOrder.LITTLE_ENDIAN)
        while (floats.hasRemaining()) {
            result.putShort((floats.get().coerceIn(-1f, 1f) * 32767).toInt().toShort())
        }
        return result.array()
    }
}
