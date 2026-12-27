package com.example.counterapp.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CounterDao {
    @Query("SELECT * FROM counters ORDER BY position, id")
    fun observeAll(): Flow<List<CounterEntity>>

    @Query("SELECT * FROM counters WHERE id = :id")
    suspend fun find(id: Long): CounterEntity?

    // "IS" rather than "=" so that a null groupId matches ungrouped counters.
    @Query("SELECT * FROM counters WHERE pageId = :pageId AND groupId IS :groupId ORDER BY position, id")
    suspend fun findSiblings(pageId: Long, groupId: Long?): List<CounterEntity>

    @Query("SELECT COALESCE(MAX(position) + 1, 0) FROM counters WHERE pageId = :pageId AND groupId IS :groupId")
    suspend fun nextPosition(pageId: Long, groupId: Long?): Int

    @Query("SELECT * FROM counters ORDER BY position, id")
    suspend fun findAll(): List<CounterEntity>

    @Query("UPDATE counters SET pageId = :pageId WHERE groupId = :groupId")
    suspend fun moveGroupToPage(groupId: Long, pageId: Long)

    @Insert
    suspend fun insert(counter: CounterEntity): Long

    @Update
    suspend fun update(counter: CounterEntity)

    @Update
    suspend fun updateAll(counters: List<CounterEntity>)

    @Query("UPDATE counters SET value = :value WHERE id = :id")
    suspend fun setValue(id: Long, value: Long)

    @Query("DELETE FROM counters WHERE id = :id")
    suspend fun delete(id: Long)
}
