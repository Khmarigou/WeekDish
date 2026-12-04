package com.khmarigou.weekdish.core.recipetext

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TextFileDecoderTest {

    private val recipe = "Crème brûlée\n4 jaunes d’œufs"

    @Test
    fun `utf-8 with or without byte order mark`() {
        assertEquals(recipe, TextFileDecoder.decode(recipe.toByteArray(Charsets.UTF_8)))
        val withBom = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()) + recipe.toByteArray(Charsets.UTF_8)
        assertEquals(recipe, TextFileDecoder.decode(withBom))
    }

    @Test
    fun `utf-16 as saved by windows notepad`() {
        val bytes = byteArrayOf(0xFF.toByte(), 0xFE.toByte()) + recipe.toByteArray(Charsets.UTF_16LE)
        assertEquals(recipe, TextFileDecoder.decode(bytes))
    }

    @Test
    fun `older windows-1252 files keep their accents`() {
        val bytes = "Crème brûlée\n4 jaunes d’œufs".toByteArray(charset("windows-1252"))
        assertEquals(recipe, TextFileDecoder.decode(bytes))
    }

    @Test
    fun `binary files are refused`() {
        val zipHeader = byteArrayOf(0x50, 0x4B, 0x03, 0x04, 0x14, 0x00, 0x00, 0x00)
        assertNull(TextFileDecoder.decode(zipHeader))
        assertNull(TextFileDecoder.decode("%PDF-1.7\n1 0 obj".toByteArray()))
        assertNull(TextFileDecoder.decode(ByteArray(0)))
        assertNull(TextFileDecoder.decode(ByteArray(TextFileDecoder.MAX_BYTES + 1) { 'a'.code.toByte() }))
    }
}
