package com.example.counterapp.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface GroupDao {
    @Query("SELECT * FROM groups ORDER BY position, id")
    fun observeAll(): Flow<List<GroupEntity>>

    @Query("SELECT * FROM groups ORDER BY position, id")
    suspend fun findAll(): List<GroupEntity>

    @Query("SELECT COALESCE(MAX(position) + 1, 0) FROM groups")
    suspend fun nextPosition(): Int

    @Query("DELETE FROM groups")
    suspend fun deleteAll()

    @Insert
    suspend fun insert(group: GroupEntity): Long

    @Update
    suspend fun updateAll(groups: List<GroupEntity>)

    @Query("UPDATE groups SET name = :name WHERE id = :id")
    suspend fun rename(id: Long, name: String)

    @Query("UPDATE groups SET collapsed = :collapsed WHERE id = :id")
    suspend fun setCollapsed(id: Long, collapsed: Boolean)

    @Query("DELETE FROM groups WHERE id = :id")
    suspend fun delete(id: Long)
}
