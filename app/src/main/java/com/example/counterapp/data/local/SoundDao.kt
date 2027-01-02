package com.example.counterapp.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.TypeConverter
import com.example.counterapp.data.CounterSound
import kotlinx.coroutines.flow.Flow

/** A sound added by the user; [data] is the content of the audio file. */
@Entity(tableName = "sounds")
class SoundEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val data: ByteArray,
)

/** A sound added by the user, without its heavy content. */
data class SoundInfo(val id: Long, val name: String)

class SoundConverter {
    @TypeConverter
    fun toKey(sound: CounterSound): String = sound.key

    @TypeConverter
    fun fromKey(key: String) = CounterSound(key)
}

@Dao
interface SoundDao {
    @Query("SELECT id, name FROM sounds ORDER BY id")
    fun observeAll(): Flow<List<SoundInfo>>

    @Query("SELECT id, name FROM sounds ORDER BY id")
    suspend fun findAll(): List<SoundInfo>

    @Query("SELECT data FROM sounds WHERE id = :id")
    suspend fun findData(id: Long): ByteArray?

    @Query("SELECT COALESCE(SUM(LENGTH(data)), 0) FROM sounds")
    suspend fun totalSize(): Long

    @Insert
    suspend fun insert(sound: SoundEntity): Long

    @Query("UPDATE sounds SET name = :name WHERE id = :id")
    suspend fun rename(id: Long, name: String)

    @Query("DELETE FROM sounds WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM sounds")
    suspend fun deleteAll()

    @Query("UPDATE pages SET sound = 'NONE' WHERE sound = :sound")
    suspend fun silencePagesUsing(sound: CounterSound)

    @Query("UPDATE groups SET sound = NULL WHERE sound = :sound")
    suspend fun clearFromGroups(sound: CounterSound)

    @Query("UPDATE counters SET sound = NULL WHERE sound = :sound")
    suspend fun clearFromCounters(sound: CounterSound)
}
