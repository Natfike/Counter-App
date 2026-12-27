package com.example.counterapp.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/** A tab holding its own groups and counters. There is always at least one. */
@Entity(tableName = "pages")
data class PageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val position: Int,
)
