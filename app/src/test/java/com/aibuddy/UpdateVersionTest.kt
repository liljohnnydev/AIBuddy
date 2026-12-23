package com.aibuddy

import com.aibuddy.util.UpdateManager
import org.junit.Assert.*
import org.junit.Test

class UpdateVersionTest {
    @Test fun comparesNumericReleaseVersions() {
        val current = UpdateManager.parseVersion("2.2.0")!!
        assertTrue(UpdateManager.compareVersions(UpdateManager.parseVersion("2.10.0")!!, current) > 0)
        assertTrue(UpdateManager.compareVersions(UpdateManager.parseVersion("2.1.9")!!, current) < 0)
        assertEquals(0, UpdateManager.compareVersions(UpdateManager.parseVersion("v2.2.0")!!, current))
        assertNull(UpdateManager.parseVersion("2.2.0-beta"))
    }
}
