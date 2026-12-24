package com.izzatismail.sandbox

import android.content.pm.ApplicationInfo
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Test

/** The same rule as BackupOffTest, on the installed package. */
class BackupFlagTest {
    @Test
    fun installedPackageDoesNotAllowBackup() {
        val info = InstrumentationRegistry.getInstrumentation().targetContext.applicationInfo

        assertEquals(0, info.flags and ApplicationInfo.FLAG_ALLOW_BACKUP)
    }
}
