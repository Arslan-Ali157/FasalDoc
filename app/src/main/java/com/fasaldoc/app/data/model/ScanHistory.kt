package com.fasaldoc.app.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "scan_history")
data class ScanHistory(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val cropName: String,
    val cropNameUrdu: String,
    val isHealthy: Boolean,
    val diseaseName: String,
    val diseaseNameUrdu: String,
    val severity: String,
    val cause: String,
    val treatmentEnglish: String,
    val treatmentUrdu: String,
    val prevention: String,
    val imagePath: String,
    val scanDate: String
)
