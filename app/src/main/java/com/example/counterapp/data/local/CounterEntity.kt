package com.example.counterapp.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** A counter. [groupId] is null when it belongs to no group; [position] is relative to its group. */
@Entity(
    tableName = "counters",
    foreignKeys = [
        ForeignKey(
            entity = GroupEntity::class,
            parentColumns = ["id"],
            childColumns = ["groupId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index("groupId")],
)
data class CounterEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    /** ARGB color. */
    val color: Int,
    val value: Long = 0,
    val step: Long = 1,
    val position: Int,
    val groupId: Long? = null,
)
