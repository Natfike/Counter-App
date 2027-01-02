package com.example.counterapp.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/** One change of the value of a counter; [time] is in milliseconds since 1970. */
@Entity(
    tableName = "changes",
    foreignKeys = [
        ForeignKey(
            entity = CounterEntity::class,
            parentColumns = ["id"],
            childColumns = ["counterId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("counterId")],
)
data class ChangeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val counterId: Long,
    val time: Long,
    val oldValue: Long,
    val newValue: Long,
    /** A reset is not counted in the totals of a day or week. */
    val isReset: Boolean = false,
)

@Dao
interface ChangeDao {
    // Ordered by id rather than time, since the clock of the phone can be moved back.
    @Query("SELECT * FROM changes WHERE counterId = :counterId ORDER BY id DESC")
    fun observe(counterId: Long): Flow<List<ChangeEntity>>

    @Query("SELECT * FROM changes WHERE counterId = :counterId ORDER BY id DESC LIMIT 1")
    suspend fun findLast(counterId: Long): ChangeEntity?

    @Query("SELECT * FROM changes ORDER BY id")
    suspend fun findAll(): List<ChangeEntity>

    @Insert
    suspend fun insert(change: ChangeEntity)

    @Insert
    suspend fun insertAll(changes: List<ChangeEntity>)

    @Query("DELETE FROM changes WHERE id = :id")
    suspend fun delete(id: Long)
}
