package com.teatro.sonidos

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.AtomicFile
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

fun newId(): String = UUID.randomUUID().toString()

fun Context.displayName(uri: Uri): String {
    contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
        if (it.moveToFirst()) return it.getString(0) ?: "archivo"
    }
    return uri.lastPathSegment ?: "archivo"
}

/** Guarda las obras en un JSON y copia los audios al almacenamiento privado de la app. */
class Repository(private val context: Context) {
    private val dataFile = AtomicFile(File(context.filesDir, "obras.json"))
    private val audioDir = File(context.filesDir, "audio").apply { mkdirs() }

    fun audioFile(sound: Sound) = File(audioDir, sound.fileName)

    /** Copia el audio para que siga disponible aunque se borre o mueva el original. */
    fun importSound(uri: Uri): Sound {
        val original = context.displayName(uri)
        val id = newId()
        val ext = original.substringAfterLast('.', "")
        val fileName = if (ext.isEmpty()) id else "$id.$ext"
        val target = File(audioDir, fileName)
        try {
            context.contentResolver.openInputStream(uri)!!.use { input ->
                target.outputStream().use { input.copyTo(it) }
            }
        } catch (e: Exception) {
            target.delete()
            throw e
        }
        return Sound(id, original.substringBeforeLast('.'), fileName)
    }

    fun deleteAudio(sound: Sound) {
        audioFile(sound).delete()
    }

    fun load(): List<Play> {
        if (!dataFile.baseFile.exists()) return emptyList()
        return try {
            val array = JSONArray(dataFile.readFully().decodeToString())
            array.objects().map { p ->
                Play(
                    id = p.getString("id"),
                    title = p.getString("title"),
                    script = p.getString("script"),
                    sounds = p.getJSONArray("sounds").objects().map { s ->
                        Sound(s.getString("id"), s.getString("name"), s.getString("file"), s.getBoolean("loop"))
                    },
                    cues = p.getJSONArray("cues").objects().map { c ->
                        Cue(c.getString("id"), c.getString("sound"), c.getInt("start"), c.getInt("end"), c.getString("text"), c.optInt("color", 0))
                    },
                )
            }
        } catch (e: Exception) {
            // Si el archivo está dañado, se conserva una copia antes de empezar de cero.
            dataFile.baseFile.copyTo(File(context.filesDir, "obras_respaldo.json"), overwrite = true)
            emptyList()
        }
    }

    fun save(plays: List<Play>) {
        val array = JSONArray()
        plays.forEach { play ->
            val sounds = JSONArray()
            play.sounds.forEach {
                sounds.put(JSONObject().put("id", it.id).put("name", it.name).put("file", it.fileName).put("loop", it.loop))
            }
            val cues = JSONArray()
            play.cues.forEach {
                cues.put(
                    JSONObject().put("id", it.id).put("sound", it.soundId)
                        .put("start", it.start).put("end", it.end).put("text", it.text).put("color", it.color)
                )
            }
            array.put(
                JSONObject().put("id", play.id).put("title", play.title).put("script", play.script)
                    .put("sounds", sounds).put("cues", cues)
            )
        }
        val out = dataFile.startWrite()
        try {
            out.write(array.toString().encodeToByteArray())
            dataFile.finishWrite(out)
        } catch (e: Exception) {
            dataFile.failWrite(out)
            throw e
        }
    }

    private fun JSONArray.objects(): List<JSONObject> = List(length()) { getJSONObject(it) }
}package com.teatro.sonidos

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.AtomicFile
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

fun newId(): String = UUID.randomUUID().toString()

fun Context.displayName(uri: Uri): String {
    contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
        if (it.moveToFirst()) return it.getString(0) ?: "archivo"
    }
    return uri.lastPathSegment ?: "archivo"
}

/** Guarda las obras en un JSON y copia los audios al almacenamiento privado de la app. */
class Repository(private val context: Context) {
    private val dataFile = AtomicFile(File(context.filesDir, "obras.json"))
    private val audioDir = File(context.filesDir, "audio").apply { mkdirs() }

    fun audioFile(sound: Sound) = File(audioDir, sound.fileName)

    /** Copia el audio para que siga disponible aunque se borre o mueva el original. */
    fun importSound(uri: Uri): Sound {
        val original = context.displayName(uri)
        val id = newId()
        val ext = original.substringAfterLast('.', "")
        val fileName = if (ext.isEmpty()) id else "$id.$ext"
        val target = File(audioDir, fileName)
        try {
            context.contentResolver.openInputStream(uri)!!.use { input ->
                target.outputStream().use { input.copyTo(it) }
            }
        } catch (e: Exception) {
            target.delete()
            throw e
        }
        return Sound(id, original.substringBeforeLast('.'), fileName)
    }

    fun deleteAudio(sound: Sound) {
        audioFile(sound).delete()
    }

    fun load(): List<Play> {
        if (!dataFile.baseFile.exists()) return emptyList()
        return try {
            val array = JSONArray(dataFile.readFully().decodeToString())
            array.objects().map { p ->
                Play(
                    id = p.getString("id"),
                    title = p.getString("title"),
                    script = p.getString("script"),
                    sounds = p.getJSONArray("sounds").objects().map { s ->
                        Sound(s.getString("id"), s.getString("name"), s.getString("file"), s.getBoolean("loop"))
                    },
                    cues = p.getJSONArray("cues").objects().map { c ->
                        Cue(c.getString("id"), c.getString("sound"), c.getInt("start"), c.getInt("end"), c.getString("text"), c.optInt("color", 0))
                    },
                )
            }
        } catch (e: Exception) {
            // Si el archivo está dañado, se conserva una copia antes de empezar de cero.
            dataFile.baseFile.copyTo(File(context.filesDir, "obras_respaldo.json"), overwrite = true)
            emptyList()
        }
    }

    fun save(plays: List<Play>) {
        val array = JSONArray()
        plays.forEach { play ->
            val sounds = JSONArray()
            play.sounds.forEach {
                sounds.put(JSONObject().put("id", it.id).put("name", it.name).put("file", it.fileName).put("loop", it.loop))
            }
            val cues = JSONArray()
            play.cues.forEach {
                cues.put(
                    JSONObject().put("id", it.id).put("sound", it.soundId)
                        .put("start", it.start).put("end", it.end).put("text", it.text).put("color", it.color)
                )
            }
            array.put(
                JSONObject().put("id", play.id).put("title", play.title).put("script", play.script)
                    .put("sounds", sounds).put("cues", cues)
            )
        }
        val out = dataFile.startWrite()
        try {
            out.write(array.toString().encodeToByteArray())
            dataFile.finishWrite(out)
        } catch (e: Exception) {
            dataFile.failWrite(out)
            throw e
        }
    }

    private fun JSONArray.objects(): List<JSONObject> = List(length()) { getJSONObject(it) }
}
