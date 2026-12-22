package com.gunturaa.pocketcare

import com.gunturaa.pocketcare.core.VoiceCommandRouter
import com.gunturaa.pocketcare.core.VoiceIntent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceCommandRouterTest {

    @Test
    fun routesFinanceVoiceUtteranceWithRibu() {
        val intent = VoiceCommandRouter.route("Catat pengeluaran 25 ribu beli kopi")
        assertTrue(intent is VoiceIntent.RecordFinance)
        val fin = intent as VoiceIntent.RecordFinance
        assertEquals(25000L, fin.amount)
        assertEquals("OUT", fin.direction)
        assertEquals("Makan & Minum", fin.category)
    }

    @Test
    fun routesPhoneMusicPlayQuery() {
        val intent = VoiceCommandRouter.route("Putar lagu Tulus Hati Hati di Jalan")
        assertTrue(intent is VoiceIntent.PlayMusic)
        val music = intent as VoiceIntent.PlayMusic
        assertFalse(music.targetLaptop)
        assertEquals("Tulus Hati Hati di Jalan", music.query)
    }

    @Test
    fun routesLaptopMusicAndLockCommands() {
        val playLaptop = VoiceCommandRouter.route("Putar lagu lofi di laptop")
        assertTrue(playLaptop is VoiceIntent.PlayMusic)
        assertTrue((playLaptop as VoiceIntent.PlayMusic).targetLaptop)
        assertEquals("lofi", playLaptop.query)

        val lockLaptop = VoiceCommandRouter.route("Kunci laptop sekarang")
        assertTrue(lockLaptop is VoiceIntent.LinuxAction)
        assertEquals("lock_screen", (lockLaptop as VoiceIntent.LinuxAction).action)
    }

    @Test
    fun routesDeviceAndLaptopStatusChecks() {
        val phoneStatus = VoiceCommandRouter.route("Cek RAM & penyimpanan")
        assertTrue(phoneStatus is VoiceIntent.CheckStatus)
        assertFalse((phoneStatus as VoiceIntent.CheckStatus).targetLaptop)

        val laptopStatus = VoiceCommandRouter.route("Cek laptop")
        assertTrue(laptopStatus is VoiceIntent.CheckStatus)
        assertTrue((laptopStatus as VoiceIntent.CheckStatus).targetLaptop)
    }

    @Test
    fun routesVolumeForPhoneAndLaptop() {
        val vol = VoiceCommandRouter.route("Atur volume laptop 45%")
        assertTrue(vol is VoiceIntent.SetVolume)
        val v = vol as VoiceIntent.SetVolume
        assertTrue(v.targetLaptop)
        assertEquals(45, v.percent)
    }
}
