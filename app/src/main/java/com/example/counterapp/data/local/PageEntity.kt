package com.example.counterapp.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.counterapp.data.CounterSound

/** A tab holding its own groups and counters. There is always at least one. */
@Entity(tableName = "pages")
data class PageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val position: Int,
    /** Used by the groups and counters of the page that do not choose their own. */
    @ColumnInfo(defaultValue = "NONE") val sound: CounterSound = CounterSound.NONE,
)
