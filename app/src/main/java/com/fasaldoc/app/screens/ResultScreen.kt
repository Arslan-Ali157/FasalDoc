package com.fasaldoc.app.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.fasaldoc.app.navigation.Screen
import com.fasaldoc.app.ui.theme.PrimaryContainer
import com.fasaldoc.app.ui.theme.SeverityHigh
import com.fasaldoc.app.ui.theme.SeverityLow
import com.fasaldoc.app.ui.theme.SeverityMedium
import com.fasaldoc.app.ui.theme.SeverityNone
import com.fasaldoc.app.utils.FileStorageUtils
import com.fasaldoc.app.viewmodel.ScanViewModel
import kotlinx.coroutines.launch

@Composable
fun ResultScreen(navController: NavController, viewModel: ScanViewModel) {
    val context = LocalContext.current
    val result by viewModel.scanResult.collectAsStateWithLifecycle()
    val bitmap by viewModel.selectedImageBitmap.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var selectedTab by remember { mutableIntStateOf(0) }
    var expandedCause by remember { mutableStateOf(false) }

    Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { padding ->
        val currentResult = result
        if (currentResult == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text("No scan result available.")
                Button(onClick = { navController.navigate(Screen.Home.route) }) { Text("Scan Now") }
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            IconButton(onClick = { navController.popBackStack() }) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Back")
            }
            bitmap?.let {
                Image(
                    bitmap = it.asImageBitmap(),
                    contentDescription = "Scanned crop",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .clip(RoundedCornerShape(8.dp)),
                    contentScale = ContentScale.Crop
                )
            }
            StatusBadge(
                isHealthy = currentResult.isHealthy,
                isError = currentResult.cropName.contains("Error", ignoreCase = true) ||
                    currentResult.diseaseName.contains("Error", ignoreCase = true) ||
                    currentResult.diseaseName.contains("Quota", ignoreCase = true) ||
                    currentResult.diseaseName.contains("Model", ignoreCase = true)
            )
            InfoCard(title = "Crop Identified") {
                Text(currentResult.cropName, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Text(currentResult.cropNameUrdu, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f))
            }
            if (!currentResult.isHealthy) {
                InfoCard(title = "Disease Info") {
                    Text(currentResult.diseaseName, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text(currentResult.diseaseNameUrdu, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f))
                    Spacer(Modifier.height(8.dp))
                    FilterChip(
                        selected = true,
                        onClick = {},
                        label = { Text(currentResult.severity.uppercase()) },
                        leadingIcon = {
                            Spacer(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(severityColor(currentResult.severity))
                            )
                        }
                    )
                    Spacer(Modifier.height(8.dp))
                    val causeText = if (expandedCause || currentResult.cause.length <= 140) {
                        currentResult.cause
                    } else {
                        currentResult.cause.take(140) + "..."
                    }
                    Text(causeText)
                    if (currentResult.cause.length > 140) {
                        OutlinedButton(onClick = { expandedCause = !expandedCause }) {
                            Text(if (expandedCause) "Show Less" else "Read More")
                        }
                    }
                }
            }
            InfoCard(title = "Treatment") {
                TabRow(selectedTabIndex = selectedTab) {
                    Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("English") })
                    Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Urdu") })
                }
                Spacer(Modifier.height(12.dp))
                Text(if (selectedTab == 0) currentResult.treatmentEnglish else currentResult.treatmentUrdu)
            }
            Card(colors = CardDefaults.cardColors(containerColor = PrimaryContainer), shape = RoundedCornerShape(8.dp)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Prevention", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Spacer(Modifier.height(8.dp))
                    Text(currentResult.prevention)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    modifier = Modifier.weight(1f),
                    onClick = {
                        val currentBitmap = bitmap
                        if (currentBitmap == null) {
                            scope.launch { snackbarHostState.showSnackbar("Image is not available to save.") }
                        } else {
                            val path = FileStorageUtils.saveBitmapToInternalStorage(
                                context,
                                currentBitmap,
                                "scan_${System.currentTimeMillis()}.jpg"
                            )
                            viewModel.saveCurrentScan(path)
                            scope.launch { snackbarHostState.showSnackbar("Saved!") }
                        }
                    }
                ) {
                    Text("Save to History")
                }
                OutlinedButton(
                    modifier = Modifier.weight(1f),
                    onClick = {
                        viewModel.clearCurrentScan()
                        navController.navigate(Screen.Home.route) {
                            popUpTo(Screen.Home.route) { inclusive = false }
                            launchSingleTop = true
                        }
                    }
                ) {
                    Text("Scan Again")
                }
            }
        }
    }
}

@Composable
private fun StatusBadge(isHealthy: Boolean, isError: Boolean) {
    val color = if (isHealthy) SeverityNone else SeverityHigh
    val text = when {
        isError -> "Analysis Error"
        isHealthy -> "Healthy Crop"
        else -> "Disease Detected"
    }
    val icon = if (isHealthy) Icons.Default.CheckCircle else Icons.Default.Error
    Card(colors = CardDefaults.cardColors(containerColor = color), shape = RoundedCornerShape(8.dp)) {
        Row(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = Color.White)
            Spacer(Modifier.size(8.dp))
            Text(text, color = Color.White, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun InfoCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(8.dp)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(8.dp))
            content()
        }
    }
}

private fun severityColor(severity: String): Color {
    return when (severity.lowercase()) {
        "none" -> SeverityNone
        "low" -> SeverityLow
        "medium" -> SeverityMedium
        "high" -> SeverityHigh
        else -> SeverityMedium
    }
}
