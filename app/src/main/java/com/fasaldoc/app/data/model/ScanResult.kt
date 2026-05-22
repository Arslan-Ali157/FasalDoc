package com.fasaldoc.app.data.model

data class ScanResult(
    val cropName: String,
    val cropNameUrdu: String,
    val isHealthy: Boolean,
    val diseaseName: String,
    val diseaseNameUrdu: String,
    val severity: String,
    val cause: String,
    val treatmentEnglish: String,
    val treatmentUrdu: String,
    val prevention: String
)
