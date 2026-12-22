package com.gunturaa.pocketcare

import com.gunturaa.pocketcare.core.NotificationParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class NotificationParserTest {

    @Test
    fun parsesGoPayQrisPayment() {
        val result = NotificationParser.parse(
            packageName = "com.gojek.app",
            title = "GoPay",
            text = "Pembayaran QRIS sebesar Rp25.000 di Kopi Kenangan berhasil."
        )
        assertNotNull(result)
        assertEquals(25000L, result!!.amount)
        assertEquals("OUT", result.direction)
        assertEquals("GoPay", result.sourceApp)
        assertEquals("QRIS", result.category)
    }

    @Test
    fun parsesIncomingTransfer() {
        val result = NotificationParser.parse(
            packageName = "id.dana",
            title = "DANA",
            text = "Kamu menerima Rp 150.000 dari Budi Santoso."
        )
        assertNotNull(result)
        assertEquals(150000L, result!!.amount)
        assertEquals("IN", result.direction)
        assertEquals("DANA", result.sourceApp)
    }

    @Test
    fun ignoresNonFinancePackages() {
        val result = NotificationParser.parse(
            packageName = "com.whatsapp",
            title = "Teman",
            text = "Bayar Rp50.000 nanti ya"
        )
        assertNull(result)
    }
}
