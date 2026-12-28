package com.gshanka.healthvault.ingestion

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class ShareReceiverActivity : ComponentActivity() {
    private val viewModel: DocumentIngestionViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleIncomingIntent(intent)
        setContent {
            MaterialTheme {
                ShareReceiverSheet(
                    viewModel = viewModel,
                    onFinished = { finish() },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent) {
        val uris = when (intent.action) {
            Intent.ACTION_SEND -> listOfNotNull(intent.extractSingleStreamUri())
            Intent.ACTION_SEND_MULTIPLE -> intent.extractMultipleStreamUris()
            else -> emptyList()
        }
        if (uris.isNotEmpty()) {
            viewModel.onUrisReceived(uris)
        }
    }
}

private fun Intent.extractSingleStreamUri(): Uri? =
    if (android.os.Build.VERSION.SDK_INT >= 33) {
        getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
    } else {
        @Suppress("DEPRECATION")
        getParcelableExtra(Intent.EXTRA_STREAM)
    }

private fun Intent.extractMultipleStreamUris(): List<Uri> =
    if (android.os.Build.VERSION.SDK_INT >= 33) {
        getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java).orEmpty()
    } else {
        @Suppress("DEPRECATION")
        getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM).orEmpty()
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ShareReceiverSheet(
    viewModel: DocumentIngestionViewModel,
    onFinished: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    LaunchedEffect(state.saveSucceeded) {
        if (state.saveSucceeded) onFinished()
    }

    ModalBottomSheet(
        onDismissRequest = {
            viewModel.onDismissed()
            onFinished()
        },
        sheetState = sheetState,
    ) {
        DocumentIngestionForm(
            state = state,
            onSelectMember = viewModel::selectMember,
            onSelectCategory = viewModel::selectCategory,
            onSelectDate = viewModel::selectRecordDate,
            onSave = viewModel::save,
        )
    }
}
