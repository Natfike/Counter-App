package com.example.counterapp

import android.media.AudioManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.lifecycle.lifecycleScope
import com.example.counterapp.data.SoundFiles
import com.example.counterapp.data.backup.BackupFiles
import com.example.counterapp.ui.counters.CountersScreen
import com.example.counterapp.ui.counters.CountersViewModel
import com.example.counterapp.ui.theme.CounterAppTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val app get() = application as CounterApplication

    private val viewModel: CountersViewModel by viewModels {
        CountersViewModel.factory(
            app.repository,
            BackupFiles(contentResolver, getString(R.string.default_page_name)),
            SoundFiles(contentResolver),
            app.soundPlayer,
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // The volume buttons change the volume of the counter sounds even when none is playing.
        volumeControlStream = AudioManager.STREAM_MUSIC
        lifecycleScope.launch { app.soundPlayer.keepCustomSoundsLoaded() }
        // Not limited to when the screen is visible: a last change may be saved just after leaving it.
        lifecycleScope.launch { app.widgets.keepUpdated() }
        setContent {
            CounterAppTheme {
                CountersScreen(viewModel)
            }
        }
    }
}
