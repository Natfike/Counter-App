package com.example.counterapp.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.counterapp.data.local.CounterDatabase

/** The page that exists in every new database. */
const val PAGE = 1L

fun inMemoryDatabase(): CounterDatabase =
    CounterDatabase.createInMemory(ApplicationProvider.getApplicationContext<Context>())
