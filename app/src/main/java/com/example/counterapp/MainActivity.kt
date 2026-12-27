package com.example.counterapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.counterapp.data.backup.BackupFiles
import com.example.counterapp.ui.counters.CountersScreen
import com.example.counterapp.ui.counters.CountersViewModel
import com.example.counterapp.ui.theme.CounterAppTheme

class MainActivity : ComponentActivity() {
    private val viewModel: CountersViewModel by viewModels {
        CountersViewModel.factory(
            (application as CounterApplication).repository,
            BackupFiles(contentResolver, getString(R.string.default_page_name)),
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CounterAppTheme {
                CountersScreen(viewModel)
            }
        }
    }
}
