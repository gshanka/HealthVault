package com.gshanka.healthvault.ui

import android.app.Activity
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.gshanka.healthvault.ingestion.DocumentIngestionViewModel
import com.gshanka.healthvault.ingestion.DocumentScannerScreen
import com.gshanka.healthvault.ui.home.HomeScreen
import com.gshanka.healthvault.ui.home.HomeViewModel

@Composable
fun HealthVaultNavHost(
    activity: Activity,
    modifier: Modifier = Modifier,
) {
    val navController = rememberNavController()
    NavHost(
        navController = navController,
        startDestination = HOME_ROUTE,
        modifier = modifier,
    ) {
        composable(HOME_ROUTE) {
            val viewModel: HomeViewModel = hiltViewModel()
            HomeScreen(
                viewModel = viewModel,
                onScanDocuments = { navController.navigate(SCANNER_ROUTE) },
            )
        }
        composable(SCANNER_ROUTE) {
            val viewModel: DocumentIngestionViewModel = hiltViewModel()
            DocumentScannerScreen(
                activity = activity,
                viewModel = viewModel,
                onFinished = { navController.popBackStack() },
            )
        }
    }
}

private const val HOME_ROUTE = "home"
private const val SCANNER_ROUTE = "scanner"
