package com.example.mymeteo.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.mymeteo.model.SensorEntity
import kotlinx.coroutines.flow.Flow

data class OperationResult(
    val deletedCount: Int,
    val insertedRowId: Long
)

@Dao
interface SensorDao {
    // Возвращаем Long (ID вставленной строки)
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(sensor: SensorEntity): Long

    // Возвращаем Int (количество удаленных строк)
    @Query("DELETE FROM sensor_history WHERE timestamp = :timestamp")
    suspend fun deleteByTimestamp(timestamp: Long): Int

    /**
     * Атомарное обновление истории:
     * Сначала чистим хвосты, затем добавляем свежак.
     */
    @Transaction
    suspend fun cleanAndInsert(sensor: SensorEntity, expiryLimit: Long): OperationResult {
        // 1. Удаляем старые и получаем количество
        val deleted = deleteOldRecords(expiryLimit)

        // 2. Вставляем новую и получаем ID (или -1, если OnConflictStrategy.IGNORE сработал)
        val insertedId = insert(sensor)

        // 3. Возвращаем общую структуру
        return OperationResult(deleted, insertedId)
    }

    @Query("SELECT * FROM sensor_history ORDER BY timestamp DESC")
    fun getAllHistory(): Flow<List<SensorEntity>>

    // Получаем только одну самую свежую запись
    @Query("SELECT * FROM sensor_history ORDER BY timestamp DESC LIMIT 1")
    fun getLastSensorData(): Flow<SensorEntity?> // Знак вопроса обязателен

    // Возвращаем Int (количество удаленных строк)
    @Query("DELETE FROM sensor_history WHERE timestamp < :limit")
    suspend fun deleteOldRecords(limit: Long): Int


}
