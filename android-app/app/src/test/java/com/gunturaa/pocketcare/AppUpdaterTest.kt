package com.gunturaa.pocketcare

import com.gunturaa.pocketcare.core.AppUpdater
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdaterTest {

    @Test
    fun comparesSemanticVersionsProperly() {
        assertTrue(AppUpdater.isVersionNewer("v2.3.0", "2.2.0"))
        assertTrue(AppUpdater.isVersionNewer("2.10.0", "2.2.0"))
        assertTrue(AppUpdater.isVersionNewer("2.2.1", "2.2.0-debug"))
        assertFalse(AppUpdater.isVersionNewer("v2.2.0", "2.2.0"))
        assertFalse(AppUpdater.isVersionNewer("v2.2.0", "2.2.0-debug"))
        assertFalse(AppUpdater.isVersionNewer("2.1.9", "2.2.0"))
    }
}
