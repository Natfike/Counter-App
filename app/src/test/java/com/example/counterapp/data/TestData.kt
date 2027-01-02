package com.example.counterapp.data

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.example.counterapp.data.local.CounterDatabase
import java.io.File

/** The page that exists in every new database. */
const val PAGE = 1L

fun inMemoryDatabase(): CounterDatabase =
    CounterDatabase.createInMemory(ApplicationProvider.getApplicationContext<Context>())

/** Like Uri.fromFile, which keeps the backslashes of Windows paths. */
fun File.toUri(): Uri = Uri.parse("file:///" + invariantSeparatorsPath.trimStart('/'))
