package com.example.counterapp

import android.app.Application
import com.example.counterapp.data.CounterRepository
import com.example.counterapp.data.local.CounterDatabase

/** Holds the objects that must exist only once for the whole app. */
class CounterApplication : Application() {
    val repository by lazy { CounterRepository(CounterDatabase.create(this)) }
}
