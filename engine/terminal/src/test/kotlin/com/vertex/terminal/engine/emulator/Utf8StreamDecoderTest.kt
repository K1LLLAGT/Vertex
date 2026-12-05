package com.vertex.terminal.engine.emulator

import com.vertex.terminal.engine.emulator.internal.parser.Utf8StreamDecoder
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

internal class Utf8StreamDecoderTest {

    private fun decode(decoder: Utf8StreamDecoder, bytes: ByteArray): List<Int> {
        val out = mutableListOf<Int>()
        decoder.decode(bytes, 0, bytes.size) { out.add(it) }
        return out
    }

    @Test
    fun ascii_single_bytes() {
        val decoder = Utf8StreamDecoder()
        val out = decode(decoder, "Hello".toByteArray(Charsets.UTF_8))
        assertEquals(listOf('H'.code, 'e'.code, 'l'.code, 'l'.code, 'o'.code), out)
    }

    @Test
    fun two_byte_sequence() {
        val decoder = Utf8StreamDecoder()
        val out = decode(decoder, "é".toByteArray(Charsets.UTF_8))
        assertEquals(listOf(0x00E9), out)
    }

    @Test
    fun three_byte_sequence() {
        val decoder = Utf8StreamDecoder()
        val out = decode(decoder, "漢".toByteArray(Charsets.UTF_8))
        assertEquals(listOf(0x6F22), out)
    }

    @Test
    fun four_byte_sequence() {
        val decoder = Utf8StreamDecoder()
        val emoji = String(Character.toChars(0x1F600))
        val out = decode(decoder, emoji.toByteArray(Charsets.UTF_8))
        assertEquals(listOf(0x1F600), out)
    }

    @Test
    fun multi_byte_split_across_calls() {
        val decoder = Utf8StreamDecoder()
        val bytes = "漢".toByteArray(Charsets.UTF_8)
        val collected = mutableListOf<Int>()
        decoder.decode(bytes, 0, 1) { collected.add(it) }
        decoder.decode(bytes, 1, 1) { collected.add(it) }
        decoder.decode(bytes, 2, 1) { collected.add(it) }
        assertEquals(listOf(0x6F22), collected)
    }

    @Test
    fun invalid_lead_byte_becomes_replacement() {
        val decoder = Utf8StreamDecoder()
        val out = decode(decoder, byteArrayOf(0xC0.toByte()))
        assertEquals(listOf(0xFFFD), out)
    }

    @Test
    fun invalid_continuation_becomes_replacement() {
        val decoder = Utf8StreamDecoder()
        val out = decode(decoder, byteArrayOf(0xC3.toByte(), 0x28))
        assertEquals(listOf(0xFFFD, 0x28), out)
    }

    @Test
    fun overlong_encoding_rejected() {
        val decoder = Utf8StreamDecoder()
        val out = decode(decoder, byteArrayOf(0xC0.toByte(), 0x80.toByte()))
        assertEquals(listOf(0xFFFD, 0xFFFD), out)
    }
}
