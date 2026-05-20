package com.example.data.db

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface DjLogDao {
    @Query("SELECT * FROM dj_logs ORDER BY timestamp ASC")
    fun getAllLogs(): Flow<List<DjLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: DjLogEntity)

    @Query("DELETE FROM dj_logs")
    suspend fun deleteAll()
}
