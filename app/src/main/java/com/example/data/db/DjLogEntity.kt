package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "dj_logs")
data class DjLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sender: String, // "DJ_VIPER" or "USER"
    val message: String,
    val timestamp: Long = System.currentTimeMillis()
)
