package com.example.counterapp.ui.counters

import android.content.Intent
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.counterapp.data.PAGE
import com.example.counterapp.data.backup.Backup
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BackupMenuTest : ScreenTest() {
    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun export_overwrites_the_chosen_local_file() {
        runBlocking { repository.addCounter(PAGE, "Pompes", 0, step = 5) }
        val file = folder.newFile().apply { writeText("x".repeat(10_000)) }
        showScreen(file)
        chooseOption("Plus d'options", "Exporter une sauvegarde")
        node(hasText("Sauvegarde exportée"))

        assertEquals(runBlocking { repository.exportBackup() }, Backup.parse(file.readText(), "Principal"))
        assertTrue(pickerIntent!!.getBooleanExtra(Intent.EXTRA_LOCAL_ONLY, false))
    }

    @Test
    fun import_replaces_data_only_after_confirmation() {
        val file = folder.newFile()
        runBlocking {
            repository.addCounter(PAGE, "Ancien", 0)
            file.writeText(repository.exportBackup().toJson().replace("Ancien", "Importé"))
        }
        showScreen(file)
        chooseOption("Plus d'options", "Importer une sauvegarde")
        dialogButton("Annuler").performClick()
        compose.waitForIdle()
        assertEquals("Ancien", counters().single().name)

        chooseOption("Plus d'options", "Importer une sauvegarde")
        dialogButton("Remplacer").performClick()
        node(hasText("Sauvegarde importée"))
        assertEquals("Importé", counters().single().name)
        assertTrue(pickerIntent!!.getBooleanExtra(Intent.EXTRA_LOCAL_ONLY, false))
    }

    @Test
    fun invalid_file_is_refused_and_changes_nothing() {
        runBlocking { repository.addCounter(PAGE, "Pompes", 0) }
        showScreen(folder.newFile().apply { writeText("pas une sauvegarde") })
        chooseOption("Plus d'options", "Importer une sauvegarde")
        node(hasText("Ce fichier n'est pas une sauvegarde valide"))
        assertEquals("Pompes", counters().single().name)
    }

    @Test
    fun closing_the_picker_does_nothing() {
        runBlocking { repository.addCounter(PAGE, "Pompes", 0) }
        showScreen(pickedFile = null)
        chooseOption("Plus d'options", "Importer une sauvegarde")
        compose.waitForIdle()
        assertEquals("Pompes", counters().single().name)
    }
}
