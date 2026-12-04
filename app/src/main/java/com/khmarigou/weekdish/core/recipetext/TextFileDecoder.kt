package com.khmarigou.weekdish.core.recipetext

import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction

/**
 * Decodes the bytes of a text file whatever its origin: UTF-8 (with or without BOM), UTF-16 as saved by
 * Windows Notepad, or the Windows-1252 of older files. Returns null for a binary file (image, PDF, Word…),
 * which must not be shown as garbled text.
 */
object TextFileDecoder {

    /** Larger files are not recipes typed by hand; reading them would only waste memory. */
    const val MAX_BYTES = 512 * 1024

    private val utf8Bom = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte())

    fun decode(bytes: ByteArray): String? {
        if (bytes.isEmpty() || bytes.size > MAX_BYTES) return null
        val text = when {
            bytes.startsWith(0xFF, 0xFE) -> String(bytes, 2, bytes.size - 2, Charsets.UTF_16LE)
            bytes.startsWith(0xFE, 0xFF) -> String(bytes, 2, bytes.size - 2, Charsets.UTF_16BE)
            bytes.any { it == 0.toByte() } -> return null
            else -> {
                val content = if (bytes.startsWithBom()) bytes.copyOfRange(utf8Bom.size, bytes.size) else bytes
                strictUtf8(content) ?: String(content, windows1252())
            }
        }
        return text.takeUnless { looksBinary(it) }
    }

    private fun strictUtf8(bytes: ByteArray): String? = try {
        Charsets.UTF_8.newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)
            .decode(ByteBuffer.wrap(bytes))
            .toString()
    } catch (_: CharacterCodingException) {
        null
    }

    private fun windows1252(): Charset =
        runCatching { Charset.forName("windows-1252") }.getOrDefault(Charsets.ISO_8859_1)

    /** Control characters other than tabs and line breaks give away a binary file read as text. */
    private fun looksBinary(text: String): Boolean {
        if (text.startsWith("%PDF")) return true
        val controls = text.count { it < ' ' && it != '\n' && it != '\r' && it != '\t' }
        return controls > text.length / 100
    }

    private fun ByteArray.startsWith(first: Int, second: Int): Boolean =
        size >= 2 && this[0] == first.toByte() && this[1] == second.toByte()

    private fun ByteArray.startsWithBom(): Boolean =
        size >= utf8Bom.size && utf8Bom.indices.all { this[it] == utf8Bom[it] }
}
