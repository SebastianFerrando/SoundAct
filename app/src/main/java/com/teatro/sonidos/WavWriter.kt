package com.teatro.sonidos

import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Escribe un WAV con las muestras de 16 bits en orden inverso, leyendo por partes. */
fun writeReversedWav(pcm: File, wav: File, sampleRate: Int, channels: Int) {
    val frame = channels * 2
    val length = pcm.length() / frame * frame

    val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
    header.put("RIFF".toByteArray()).putInt((36 + length).toInt()).put("WAVE".toByteArray())
    header.put("fmt ".toByteArray()).putInt(16).putShort(1).putShort(channels.toShort())
    header.putInt(sampleRate).putInt(sampleRate * frame).putShort(frame.toShort()).putShort(16)
    header.put("data".toByteArray()).putInt(length.toInt())

    RandomAccessFile(pcm, "r").use { input ->
        wav.outputStream().use { output ->
            output.write(header.array())
            val block = ByteArray(frame * 4096)
            val reversed = ByteArray(block.size)
            var end = length
            while (end > 0) {
                val size = minOf(block.size.toLong(), end).toInt()
                end -= size
                input.seek(end)
                input.readFully(block, 0, size)
                // Se invierte el orden de los instantes, sin cruzar los canales izquierdo y derecho.
                var from = size - frame
                var to = 0
                while (from >= 0) {
                    block.copyInto(reversed, to, from, from + frame)
                    from -= frame
                    to += frame
                }
                output.write(reversed, 0, size)
            }
        }
    }
}
