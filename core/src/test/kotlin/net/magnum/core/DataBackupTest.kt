package net.magnum.core

import org.junit.Assert.*
import org.junit.Test

class DataBackupTest {
    @Test fun onlyUserFilesPass() {
        assertTrue(DataBackup.isUserFile("databases/user.db"))
        assertTrue(DataBackup.isUserFile("shared_prefs/tarot.xml"))
        assertFalse(DataBackup.isUserFile("databases/core.sqlite"))
        assertFalse(DataBackup.isUserFile("../databases/user.db"))
        assertFalse(DataBackup.isUserFile("databases/../../x"))
        assertFalse(DataBackup.isUserFile("files/secret.txt"))
        assertFalse(DataBackup.isUserFile("databases/a/b.db"))
        assertTrue(DataBackup.isUserFile("app_webview/Default/Local Storage/leveldb/000003.log"))
        assertFalse(DataBackup.isUserFile("app_webview/Default/GPUCache/data_0"))
    }
}
