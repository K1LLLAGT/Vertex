package com.vertex.terminal.engine.emulator.internal.unicode

internal object UnicodeWidthTable {

    internal fun wcwidth(codePoint: Int): Int {
        if (codePoint == 0) return 0
        if (codePoint < 0x20) return 0
        if (codePoint in 0x7F..0x9F) return 0
        if (isCombining(codePoint)) return 0
        if (isWide(codePoint)) return 2
        return 1
    }

    private fun isCombining(cp: Int): Boolean {
        if (cp in 0x0300..0x036F) return true
        if (cp in 0x0483..0x0489) return true
        if (cp in 0x0591..0x05BD) return true
        if (cp == 0x05BF) return true
        if (cp in 0x05C1..0x05C2) return true
        if (cp in 0x05C4..0x05C5) return true
        if (cp == 0x05C7) return true
        if (cp in 0x0610..0x061A) return true
        if (cp in 0x064B..0x065F) return true
        if (cp == 0x0670) return true
        if (cp in 0x06D6..0x06DC) return true
        if (cp in 0x06DF..0x06E4) return true
        if (cp in 0x06E7..0x06E8) return true
        if (cp in 0x06EA..0x06ED) return true
        if (cp in 0x1AB0..0x1AFF) return true
        if (cp in 0x1DC0..0x1DFF) return true
        if (cp in 0x20D0..0x20FF) return true
        if (cp in 0xFE00..0xFE0F) return true
        if (cp in 0xFE20..0xFE2F) return true
        if (cp in 0xE0100..0xE01EF) return true
        return false
    }

    private fun isWide(cp: Int): Boolean {
        if (cp in 0x1100..0x115F) return true
        if (cp in 0x2329..0x232A) return true
        if (cp in 0x2E80..0x303E) return true
        if (cp in 0x3041..0x33FF) return true
        if (cp in 0x3400..0x4DBF) return true
        if (cp in 0x4E00..0x9FFF) return true
        if (cp in 0xA000..0xA4CF) return true
        if (cp in 0xAC00..0xD7A3) return true
        if (cp in 0xF900..0xFAFF) return true
        if (cp in 0xFE30..0xFE4F) return true
        if (cp in 0xFF00..0xFF60) return true
        if (cp in 0xFFE0..0xFFE6) return true
        if (cp in 0x1F300..0x1F64F) return true
        if (cp in 0x1F680..0x1F6FF) return true
        if (cp in 0x1F700..0x1F77F) return true
        if (cp in 0x1F780..0x1F7FF) return true
        if (cp in 0x1F800..0x1F8FF) return true
        if (cp in 0x1F900..0x1F9FF) return true
        if (cp in 0x1FA00..0x1FAFF) return true
        if (cp in 0x20000..0x2A6DF) return true
        if (cp in 0x2A700..0x2B73F) return true
        if (cp in 0x2B740..0x2B81F) return true
        if (cp in 0x2B820..0x2CEAF) return true
        if (cp in 0x2CEB0..0x2EBEF) return true
        if (cp in 0x2F800..0x2FA1F) return true
        if (cp in 0x30000..0x3134F) return true
        return false
    }
}
