package com.example.counterapp.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.example.counterapp.data.CounterSound
import kotlinx.coroutines.flow.Flow

@Dao
interface PageDao {
    @Query("SELECT * FROM pages ORDER BY position, id")
    fun observeAll(): Flow<List<PageEntity>>

    @Query("SELECT * FROM pages ORDER BY position, id")
    suspend fun findAll(): List<PageEntity>

    @Query("SELECT COALESCE(MAX(position) + 1, 0) FROM pages")
    suspend fun nextPosition(): Int

    @Insert
    suspend fun insert(page: PageEntity): Long

    @Update
    suspend fun updateAll(pages: List<PageEntity>)

    @Query("UPDATE pages SET name = :name WHERE id = :id")
    suspend fun rename(id: Long, name: String)

    @Query("UPDATE pages SET sound = :sound WHERE id = :id")
    suspend fun setSound(id: Long, sound: CounterSound)

    /** Also deletes the groups and counters of the page. */
    @Query("DELETE FROM pages WHERE id = :id")
    suspend fun delete(id: Long)

    /** Also deletes every group and counter. */
    @Query("DELETE FROM pages")
    suspend fun deleteAll()
}
