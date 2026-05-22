package com.fasaldoc.app.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.fasaldoc.app.data.model.ScanHistory
import kotlinx.coroutines.flow.Flow

@Dao
interface ScanHistoryDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(scan: ScanHistory)

    @Query("SELECT * FROM scan_history ORDER BY id DESC")
    fun getAllScans(): Flow<List<ScanHistory>>

    @Query("DELETE FROM scan_history WHERE id = :id")
    suspend fun deleteById(id: Int)

    @Query("DELETE FROM scan_history")
    suspend fun deleteAll()

    @Query("SELECT * FROM scan_history ORDER BY id DESC LIMIT 3")
    fun getLastThreeScans(): Flow<List<ScanHistory>>
}
