package com.gunturaa.pocketcare

import com.gunturaa.pocketcare.core.ByteFormatter
import org.junit.Assert.assertEquals
import org.junit.Test

class ByteFormatterTest {

    @Test
    fun formatsBytesReadable() {
        assertEquals("0 B", ByteFormatter.formatBytes(0))
        assertEquals("512 B", ByteFormatter.formatBytes(512))
        assertEquals("2 KB", ByteFormatter.formatBytes(2048))
        assertEquals("1.5 MB", ByteFormatter.formatBytes(1572864))
    }

    @Test
    fun formatsRupiahWithDots() {
        assertEquals("Rp 25.000", ByteFormatter.formatRupiah(25000))
        assertEquals("Rp 1.250.000", ByteFormatter.formatRupiah(1250000))
        assertEquals("-Rp 5.000", ByteFormatter.formatRupiah(-5000))
    }
}
