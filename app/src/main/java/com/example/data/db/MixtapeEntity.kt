package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "mixtapes")
data class MixtapeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val notes: String, // retro handwriting tape label
    val tapeColorHex: String = "#FF2D78", // retro neon default
    val trackIdsCsv: String = "", // comma-separated track IDs of the mixtape
    val createdAtTimestamp: Long = System.currentTimeMillis()
)
