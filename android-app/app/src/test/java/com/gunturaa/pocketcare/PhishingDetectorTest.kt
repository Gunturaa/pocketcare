package com.gunturaa.pocketcare

import com.gunturaa.pocketcare.core.PhishingDetector
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class PhishingDetectorTest {

    @Test
    fun detectsApkWeddingScamInWhatsApp() {
        val finding = PhishingDetector.inspect(
            packageName = "com.whatsapp",
            title = "+62 812-0000-1111",
            text = "Mohon kehadiran bapak/ibu, ini undangan pernikahan kami: Undangan_Nikah.apk"
        )
        assertNotNull(finding)
        assertEquals("HIGH", finding!!.severity)
    }

    @Test
    fun detectsShortenedLinkWithCourierLure() {
        val finding = PhishingDetector.inspect(
            packageName = "com.google.android.apps.messaging",
            title = "Kurir",
            text = "Paket tertahan, silakan cek resi di https://bit.ly/cek-paket-x"
        )
        assertNotNull(finding)
        assertEquals("HIGH", finding!!.severity)
    }

    @Test
    fun ignoresNormalWhatsAppMessage() {
        val finding = PhishingDetector.inspect(
            packageName = "com.whatsapp",
            title = "Raka",
            text = "Besok jadi ngopi jam 7 malam?"
        )
        assertNull(finding)
    }
}
