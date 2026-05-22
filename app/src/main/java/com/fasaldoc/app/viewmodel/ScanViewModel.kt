package com.fasaldoc.app.viewmodel

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.fasaldoc.app.data.database.ScanHistoryDatabase
import com.fasaldoc.app.data.model.ScanHistory
import com.fasaldoc.app.data.model.ScanResult
import com.fasaldoc.app.data.preferences.PreferencesManager
import com.fasaldoc.app.data.repository.ScanHistoryRepository
import com.fasaldoc.app.utils.FileStorageUtils
import com.fasaldoc.app.utils.GeminiService
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ScanViewModel(application: Application) : AndroidViewModel(application) {
    private val database = ScanHistoryDatabase.getDatabase(application)
    private val repository = ScanHistoryRepository(database.scanHistoryDao())
    private val geminiService = GeminiService()
    val preferencesManager = PreferencesManager(application)

    val selectedImageBitmap = MutableStateFlow<Bitmap?>(null)
    val scanResult = MutableStateFlow<ScanResult?>(null)
    val isLoading = MutableStateFlow(false)
    val errorMessage = MutableStateFlow<String?>(null)

    private val _farmerName = MutableStateFlow(preferencesManager.getFarmerName())
    val farmerName: StateFlow<String> = _farmerName
    private val _language = MutableStateFlow(preferencesManager.getLanguage())
    val language: StateFlow<String> = _language
    private val _notificationsEnabled = MutableStateFlow(preferencesManager.isNotificationsEnabled())
    val notificationsEnabled: StateFlow<Boolean> = _notificationsEnabled

    val scanHistory: StateFlow<List<ScanHistory>> = repository.allScans.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList()
    )

    val lastThreeScans: StateFlow<List<ScanHistory>> = repository.lastThreeScans.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList()
    )

    fun setSelectedImage(bitmap: Bitmap) {
        selectedImageBitmap.value = bitmap
        scanResult.value = null
        errorMessage.value = null
    }

    suspend fun analyzeImage() {
        if (isLoading.value) return
        if (scanResult.value != null) return

        val bitmap = selectedImageBitmap.value
        if (bitmap == null) {
            errorMessage.value = "Please choose a crop photo first."
            return
        }
        isLoading.value = true
        errorMessage.value = null
        try {
            val result = geminiService.analyzeCropImage(bitmap)
            scanResult.value = result
            if (result.diseaseName == "Error") {
                errorMessage.value = result.cause
            }
        } catch (exception: Exception) {
            errorMessage.value = exception.localizedMessage ?: "Unable to analyze this image."
        } finally {
            isLoading.value = false
        }
    }

    fun saveCurrentScan(imagePath: String) {
        val result = scanResult.value ?: return
        viewModelScope.launch {
            val date = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date())
            repository.insert(
                ScanHistory(
                    cropName = result.cropName,
                    cropNameUrdu = result.cropNameUrdu,
                    isHealthy = result.isHealthy,
                    diseaseName = result.diseaseName,
                    diseaseNameUrdu = result.diseaseNameUrdu,
                    severity = result.severity,
                    cause = result.cause,
                    treatmentEnglish = result.treatmentEnglish,
                    treatmentUrdu = result.treatmentUrdu,
                    prevention = result.prevention,
                    imagePath = imagePath,
                    scanDate = date
                )
            )
        }
    }

    fun deleteScan(id: Int) {
        val scan = scanHistory.value.firstOrNull { it.id == id }
        viewModelScope.launch {
            scan?.let { FileStorageUtils.deleteImageFile(it.imagePath) }
            repository.deleteById(id)
        }
    }

    fun deleteAllScans() {
        val scans = scanHistory.value
        viewModelScope.launch {
            scans.forEach { FileStorageUtils.deleteImageFile(it.imagePath) }
            repository.deleteAll()
        }
    }

    fun clearCurrentScan() {
        selectedImageBitmap.value = null
        scanResult.value = null
        errorMessage.value = null
        isLoading.value = false
    }

    fun showHistoryScan(scan: ScanHistory) {
        scanResult.value = ScanResult(
            cropName = scan.cropName,
            cropNameUrdu = scan.cropNameUrdu,
            isHealthy = scan.isHealthy,
            diseaseName = scan.diseaseName,
            diseaseNameUrdu = scan.diseaseNameUrdu,
            severity = scan.severity,
            cause = scan.cause,
            treatmentEnglish = scan.treatmentEnglish,
            treatmentUrdu = scan.treatmentUrdu,
            prevention = scan.prevention
        )
        selectedImageBitmap.value = FileStorageUtils.loadBitmapFromPath(scan.imagePath)
        errorMessage.value = null
    }

    fun updateFarmerName(name: String) {
        preferencesManager.setFarmerName(name)
        _farmerName.value = preferencesManager.getFarmerName()
    }

    fun updateLanguage(lang: String) {
        preferencesManager.setLanguage(lang)
        _language.value = lang
    }

    fun updateNotifications(enabled: Boolean) {
        preferencesManager.setNotificationsEnabled(enabled)
        _notificationsEnabled.value = enabled
    }
}
