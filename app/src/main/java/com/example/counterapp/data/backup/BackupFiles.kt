package com.example.counterapp.data.backup

import android.content.ContentResolver
import android.net.Uri
import com.example.counterapp.data.readAtMost
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

/** Reads and writes backups in files chosen by the user. */
class BackupFiles(
    private val contentResolver: ContentResolver,
    private val defaultPageName: String,
) {
    /** @throws IOException if the file cannot be written. */
    suspend fun write(uri: Uri, backup: Backup) = access {
        // "wt" empties an existing file first, otherwise the end of its old content would remain.
        val output = contentResolver.openOutputStream(uri, "wt") ?: throw IOException("No output")
        output.use { it.write(backup.toJson().toByteArray()) }
    }

    /**
     * @throws IOException if the file cannot be read.
     * @throws InvalidBackupException if it is not a valid backup.
     */
    suspend fun read(uri: Uri): Backup = access {
        val content = contentResolver.readAtMost(uri, MAX_SIZE)
            ?: throw InvalidBackupException(isTooRecent = false)
        Backup.parse(content.decodeToString(), defaultPageName)
    }

    private suspend fun <T> access(block: () -> T): T = withContext(Dispatchers.IO) {
        try {
            block()
        } catch (e: SecurityException) {
            throw IOException(e)
        }
    }

    private companion object {
        /** Leaves room for the sounds, which take a third more space in this format. */
        const val MAX_SIZE = 20 * 1024 * 1024
    }
}
