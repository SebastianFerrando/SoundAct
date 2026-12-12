package com.teatro.sonidos

import android.content.Context
import android.net.Uri
import android.util.Xml
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import org.xmlpull.v1.XmlPullParser
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.Charset
import java.util.zip.ZipInputStream

/** Lee un guion en TXT, DOCX (Word) o PDF y devuelve su texto. */
object ScriptImporter {
    fun read(context: Context, uri: Uri): String {
        val name = context.displayName(uri).lowercase()
        val mime = context.contentResolver.getType(uri).orEmpty()
        val text = context.contentResolver.openInputStream(uri)!!.use { input ->
            when {
                name.endsWith(".pdf") || mime == "application/pdf" -> readPdf(context, input)
                name.endsWith(".docx") || mime.contains("wordprocessingml") -> readDocx(input)
                name.endsWith(".txt") || mime.startsWith("text/") -> decode(input.readBytes())
                else -> error("Formato no compatible. Usa TXT, DOCX o PDF.")
            }
        }
        return clean(text)
    }

    fun clean(text: String): String =
        text.replace("\r\n", "\n").replace('\r', '\n').removePrefix("﻿").trimEnd()

    private fun decode(bytes: ByteArray): String = try {
        Charsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString()
    } catch (e: CharacterCodingException) {
        // Archivos antiguos de Windows: conserva tildes y eñes.
        String(bytes, Charset.forName("windows-1252"))
    }

    private fun readPdf(context: Context, input: InputStream): String {
        PDFBoxResourceLoader.init(context.applicationContext)
        return PDDocument.load(input).use { PDFTextStripper().getText(it) }
    }

    private fun readDocx(input: InputStream): String {
        ZipInputStream(input).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                if (entry.name != "word/document.xml") continue
                val parser = Xml.newPullParser()
                parser.setInput(zip, "UTF-8")
                val result = StringBuilder()
                var inText = false
                var inRun = false
                var event = parser.eventType
                while (event != XmlPullParser.END_DOCUMENT) {
                    if (event == XmlPullParser.START_TAG) {
                        when (parser.name) {
                            "w:r" -> inRun = true
                            "w:t" -> inText = true
                            // Solo dentro de un fragmento: fuera son definiciones de tabulación.
                            "w:tab" -> if (inRun) result.append('\t')
                            "w:br" -> if (inRun) result.append('\n')
                        }
                    } else if (event == XmlPullParser.TEXT && inText) {
                        result.append(parser.text)
                    } else if (event == XmlPullParser.END_TAG) {
                        when (parser.name) {
                            "w:r" -> inRun = false
                            "w:t" -> inText = false
                            "w:p" -> result.append('\n')
                        }
                    }
                    event = parser.next()
                }
                return result.toString()
            }
        }
        error("El archivo Word no se pudo leer.")
    }
}
