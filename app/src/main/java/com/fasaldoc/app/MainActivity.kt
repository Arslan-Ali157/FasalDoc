package com.fasaldoc.app

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import com.fasaldoc.app.data.preferences.PreferencesManager
import com.fasaldoc.app.navigation.AppNavigation
import com.fasaldoc.app.ui.theme.FasalDocTheme
import com.fasaldoc.app.viewmodel.ScanViewModel
import com.fasaldoc.app.worker.CropReminderWorker

class MainActivity : ComponentActivity() {
    private val scanViewModel: ScanViewModel by viewModels()
    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val preferencesManager = PreferencesManager(this)
        if (preferencesManager.isNotificationsEnabled()) {
            CropReminderWorker.schedule(this)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        setContent {
            FasalDocTheme {
                AppNavigation(sharedViewModel = scanViewModel)
            }
        }
    }
}
