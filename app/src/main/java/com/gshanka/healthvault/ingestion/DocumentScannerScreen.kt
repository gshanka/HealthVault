package com.gshanka.healthvault.ingestion

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts.StartIntentSenderForResult
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

@Composable
fun DocumentScannerScreen(
    activity: Activity,
    viewModel: DocumentIngestionViewModel,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val coroutineScope = rememberCoroutineScope()
    var scanError by remember { mutableStateOf<String?>(null) }
    var isLaunchingScanner by remember { mutableStateOf(false) }

    val scannerLauncher = rememberLauncherForActivityResult(StartIntentSenderForResult()) { result ->
        isLaunchingScanner = false
        if (result.resultCode == Activity.RESULT_OK) {
            val data = result.data
            val scanResult = data?.let {
                runCatching { GmsDocumentScanningResult.fromActivityResultIntent(it) }
                    .getOrNull()
            }
            val uris = scanResult?.pdf?.uri?.let(::listOf)
                ?: scanResult?.pages?.map { it.imageUri }.orEmpty()
            if (uris.isNotEmpty()) {
                viewModel.onUrisReceived(uris)
            }
        }
    }

    LaunchedEffect(state.saveSucceeded) {
        if (state.saveSucceeded) onFinished()
    }

    Column(
        modifier = modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Button(
            onClick = {
                scanError = null
                isLaunchingScanner = true
                coroutineScope.launch {
                    try {
                        val options = GmsDocumentScannerOptions.Builder()
                            .setGalleryImportAllowed(true)
                            .setPageLimit(10)
                            .setResultFormats(
                                GmsDocumentScannerOptions.RESULT_FORMAT_JPEG,
                                GmsDocumentScannerOptions.RESULT_FORMAT_PDF,
                            )
                            .setScannerMode(GmsDocumentScannerOptions.SCANNER_MODE_FULL)
                            .build()
                        val intentSender = GmsDocumentScanning.getClient(options)
                            .getStartScanIntent(activity)
                            .await()
                        scannerLauncher.launch(
                            IntentSenderRequest.Builder(intentSender).build()
                        )
                    } catch (error: Exception) {
                        scanError = error.message ?: "Document scanner unavailable"
                        isLaunchingScanner = false
                    }
                }
            },
            enabled = !isLaunchingScanner && !state.isPreparing,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(if (isLaunchingScanner) "Opening scanner…" else "Scan prescription")
        }

        TextButton(
            onClick = {
                viewModel.onDismissed()
                onFinished()
            },
            enabled = !state.isSaving && !isLaunchingScanner,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Cancel")
        }

        scanError?.let { error ->
            Text(text = error, color = MaterialTheme.colorScheme.error)
        }

        DocumentIngestionForm(
            state = state,
            onSelectMember = viewModel::selectMember,
            onSelectCategory = viewModel::selectCategory,
            onSelectDate = viewModel::selectRecordDate,
            onSave = viewModel::save,
        )
    }
}
