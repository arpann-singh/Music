package com.example.data.db

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface MixtapeDao {
    @Query("SELECT * FROM mixtapes ORDER BY createdAtTimestamp DESC")
    fun getAllMixtapes(): Flow<List<MixtapeEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMixtape(mixtape: MixtapeEntity)

    @Update
    suspend fun updateMixtape(mixtape: MixtapeEntity)

    @Delete
    suspend fun deleteMixtape(mixtape: MixtapeEntity)

    @Query("DELETE FROM mixtapes")
    suspend fun deleteAll()
}
