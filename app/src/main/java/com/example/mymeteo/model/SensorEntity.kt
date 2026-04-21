package com.example.mymeteo.model

import androidx.room.Entity
import androidx.room.PrimaryKey
@Entity(tableName = "sensor_history")
data class SensorEntity(
    @PrimaryKey
    val timestamp: Long, // Room не даст вставить две записи с одинаковым врем
    val temp1: Double,
    val temp2: Double,
    val pressure: Int,
    val battery: Double,
    val humidity: Double,
)
