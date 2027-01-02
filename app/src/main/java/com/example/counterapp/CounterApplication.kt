package com.example.counterapp

import android.app.Application
import com.example.counterapp.data.CounterRepository
import com.example.counterapp.data.local.CounterDatabase
import com.example.counterapp.ui.sound.SoundPoolPlayer
import com.example.counterapp.widget.CounterWidgets

/** Holds the objects that must exist only once for the whole app. */
class CounterApplication : Application() {
    val repository by lazy { CounterRepository(CounterDatabase.create(this)) }
    val soundPlayer by lazy { SoundPoolPlayer(this, repository) }
    val widgets by lazy { CounterWidgets(this, repository) }
}
