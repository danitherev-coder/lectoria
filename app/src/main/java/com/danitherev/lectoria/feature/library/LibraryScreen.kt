package com.danitherev.lectoria.feature.library

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.danitherev.lectoria.R
import com.danitherev.lectoria.data.repository.ImportResult
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Library destination: shows the books exposed by the ViewModel, or the
 * neutral-Spanish empty state when there are none. The top-bar settings
 * icon navigates to the Settings destination. The FAB launches the SAF
 * document picker for importing books.
 *
 * Unidirectional data flow: the screen only collects state and reports
 * events (navigation) upward; it never mutates state directly.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    onNavigateToSettings: () -> Unit,
    viewModel: LibraryViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val importResult by viewModel.importResult.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    // Pre-fetch string resources for use in LaunchedEffect (non-composable context)
    val duplicateNotice = stringResource(R.string.library_duplicate_notice)
    val importErrorFormat = stringResource(R.string.library_import_error)

    // SAF document picker launcher with supported MIME types
    val openDocumentLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        // Launch coroutine to call suspend function
        coroutineScope.launch {
            viewModel.handlePickerResult(uri)
        }
    }

    // Show Snackbar for import results using standard SnackbarHost
    LaunchedEffect(importResult) {
        val result = importResult
        when (result) {
            is ImportResult.Success -> {
                coroutineScope.launch {
                    snackbarHostState.showSnackbar(
                        message = "Libro importado: ${result.book.title}",
                        actionLabel = "OK",
                    )
                }
            }
            is ImportResult.Duplicate -> {
                coroutineScope.launch {
                    snackbarHostState.showSnackbar(
                        message = duplicateNotice,
                        actionLabel = "OK",
                    )
                }
            }
            is ImportResult.Error -> {
                coroutineScope.launch {
                    snackbarHostState.showSnackbar(
                        message = importErrorFormat.format(result.reason),
                        actionLabel = "OK",
                    )
                }
            }
            null -> { /* No result to show */ }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(R.string.library_title)) },
                actions = {
                    IconButton(
                        onClick = onNavigateToSettings,
                        content = {
                            Icon(
                                imageVector = Icons.Filled.Settings,
                                contentDescription = stringResource(R.string.settings_title),
                            )
                        },
                    )
                },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { openDocumentLauncher.launch(arrayOf(
                    "application/pdf",
                    "application/epub+zip",
                    "text/plain"
                )) },
                icon = { Icon(Icons.Filled.Add, contentDescription = "") },
                text = { Text(text = stringResource(R.string.add_book_label)) },
            )
        },
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            if (uiState.books.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.library_empty),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = innerPadding,
                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)
                ) {
                    items(uiState.books) { book ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                            )
                        ) {
                            androidx.compose.foundation.layout.Column(
                                modifier = Modifier.fillMaxWidth().padding(16.dp)
                            ) {
                                Text(
                                    text = book.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(top = 4.dp))
                                Text(
                                    text = buildSecondaryLine(book),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun buildSecondaryLine(book: com.danitherev.lectoria.core.model.Book): String {
    val formatName = book.format.name
    val shortDate = SimpleDateFormat.getDateInstance(SimpleDateFormat.SHORT, Locale.getDefault())
        .format(Date(book.addedAt))
    return "$formatName · $shortDate"
}