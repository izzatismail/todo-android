package com.izzatismail.sandbox

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Test

/** The list stays on the device: fails if the manifest turns backup on. */
class BackupOffTest {
    @Test
    fun manifestTurnsBackupOff() {
        // Unit tests run in the module directory.
        val manifest = DocumentBuilderFactory.newInstance()
            .newDocumentBuilder()
            .parse(File("src/main/AndroidManifest.xml"))
        val application = manifest.getElementsByTagName("application").item(0)

        val allowBackup = application.attributes.getNamedItem("android:allowBackup")

        // Android's default is true, so the attribute must be there.
        assertEquals("false", allowBackup?.nodeValue)
    }
}
