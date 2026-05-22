package com.fasaldoc.app.data.repository

import com.fasaldoc.app.data.database.ScanHistoryDao
import com.fasaldoc.app.data.model.ScanHistory
import kotlinx.coroutines.flow.Flow

class ScanHistoryRepository(private val dao: ScanHistoryDao) {
    val allScans: Flow<List<ScanHistory>> = dao.getAllScans()
    val lastThreeScans: Flow<List<ScanHistory>> = dao.getLastThreeScans()

    suspend fun insert(scan: ScanHistory) = dao.insert(scan)
    suspend fun deleteById(id: Int) = dao.deleteById(id)
    suspend fun deleteAll() = dao.deleteAll()
}
