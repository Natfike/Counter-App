package com.example.counterapp.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.counterapp.data.CounterSound

/**
 * A counter. [groupId] is null when it belongs to no group; [position] is relative to its group,
 * or to the ungrouped counters of its page.
 */
@Entity(
    tableName = "counters",
    foreignKeys = [
        ForeignKey(
            entity = PageEntity::class,
            parentColumns = ["id"],
            childColumns = ["pageId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = GroupEntity::class,
            parentColumns = ["id"],
            childColumns = ["groupId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index("pageId"), Index("groupId")],
)
data class CounterEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    /** ARGB color. */
    val color: Int,
    val value: Long = 0,
    val step: Long = 1,
    val position: Int,
    val pageId: Long,
    /** When set, a group of the same page. */
    val groupId: Long? = null,
    /** Null to use the sound of the group or, without a group, of the page. */
    val sound: CounterSound? = null,
)
