package com.example.ui

import android.content.ClipData
import androidx.compose.ui.platform.testTag
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material3.TextButton
import androidx.compose.material3.Icon
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.ui.components.ActionButtonsRow
import com.example.ui.components.AddressSearchBar
import com.example.ui.components.CoincheckTopHeader
import com.example.ui.components.DisclaimerBanner
import com.example.ui.components.HowItWorks
import com.example.ui.components.ErrorCard
import com.example.ui.components.LoadingCard
import com.example.ui.components.ShareableReportCard
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.White
import com.example.utils.CardImageSaver
import kotlinx.coroutines.launch

@Composable
fun CoincheckScreen(
    viewModel: CoincheckViewModel = viewModel()
) {
    val screenState by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val cardGraphicsLayer = rememberGraphicsLayer()

    BackHandler(enabled = screenState.uiState !is CoincheckUiState.Idle) {
        viewModel.clearAddress()
    }

    var pendingBitmapToSave by remember { mutableStateOf<Bitmap?>(null) }
    var isSavingCard by remember { mutableStateOf(false) }

    val createDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/png")
    ) { uri ->
        val bitmap = pendingBitmapToSave
        pendingBitmapToSave = null
        if (uri != null && bitmap != null) {
            coroutineScope.launch {
                val result = CardImageSaver.saveBitmapToUri(context, bitmap, uri)
                val msg = if (result.isSuccess) {
                    context.getString(R.string.card_saved)
                } else {
                    context.getString(R.string.card_save_failed)
                }
                snackbarHostState.showSnackbar(msg)
            }
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = White,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(White)
        ) {
            CoincheckTopHeader()

            val scrollState = rememberScrollState()
            LaunchedEffect(screenState.uiState) { scrollState.scrollTo(0) }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 620.dp)
                        .padding(horizontal = 20.dp, vertical = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    val showResults = screenState.uiState is CoincheckUiState.Success
                    if (showResults) {
                        TextButton(
                            onClick = viewModel::clearAddress,
                            modifier = Modifier.testTag("back_to_search_button")
                        ) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = null, tint = InkPrimary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.back_to_search), color = InkPrimary)
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = stringResource(R.string.hero_title),
                                style = MaterialTheme.typography.headlineMedium,
                                color = InkPrimary
                            )
                            Text(
                                text = stringResource(R.string.hero_subtitle),
                                style = MaterialTheme.typography.bodyMedium,
                                color = InkSecondary
                            )
                        }

                        AddressSearchBar(
                            address = screenState.addressInput,
                            isLoading = screenState.uiState is CoincheckUiState.Loading,
                            onAddressChange = viewModel::onAddressChange,
                            onPasteClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                val pastedText = clipboard?.primaryClip?.getItemAt(0)?.text?.toString()?.trim()
                                if (!pastedText.isNullOrEmpty()) {
                                    viewModel.onAddressChange(pastedText)
                                } else {
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar("Clipboard is empty")
                                    }
                                }
                            },
                            onClearClick = viewModel::clearAddress,
                            onCheckClick = {
                                focusManager.clearFocus()
                                viewModel.checkToken()
                            }
                        )
                    }

                    Crossfade(
                        targetState = screenState.uiState,
                        label = "coincheck_state_crossfade"
                    ) { state ->
                        when (state) {
                            CoincheckUiState.Idle -> {
                                HowItWorks()
                            }

                            CoincheckUiState.Loading -> {
                                LoadingCard()
                            }

                            is CoincheckUiState.Error -> {
                                ErrorCard(
                                    message = state.message,
                                    isMissingApiKey = state.isMissingApiKey,
                                    onRetry = { viewModel.checkToken() }
                                )
                            }

                            is CoincheckUiState.Success -> {
                                val report = state.report
                                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                    ShareableReportCard(
                                        report = report,
                                        graphicsLayer = cardGraphicsLayer,
                                        onCopyAddress = {
                                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                            clipboard?.setPrimaryClip(
                                                ClipData.newPlainText("Token address", report.metrics.address)
                                            )
                                            coroutineScope.launch {
                                                snackbarHostState.showSnackbar(
                                                    context.getString(R.string.address_copied)
                                                )
                                            }
                                        }
                                    )

                                    ActionButtonsRow(
                                        isSavingCard = isSavingCard,
                                        onCopyReport = {
                                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                            clipboard?.setPrimaryClip(
                                                ClipData.newPlainText("Coincheck Safety Report", report.summaryText)
                                            )
                                            coroutineScope.launch {
                                                snackbarHostState.showSnackbar(
                                                    context.getString(R.string.report_copied)
                                                )
                                            }
                                        },
                                        onDownloadCard = {
                                            if (isSavingCard) return@ActionButtonsRow
                                            coroutineScope.launch {
                                                isSavingCard = true
                                                try {
                                                    val bitmap = cardGraphicsLayer.toImageBitmap().asAndroidBitmap()
                                                    val fileName = CardImageSaver.buildFileName(report.metrics.symbol)
                                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                                        val saveResult = CardImageSaver.saveBitmapToPictures(
                                                            context = context,
                                                            bitmap = bitmap,
                                                            fileName = fileName
                                                        )
                                                        val msg = if (saveResult.isSuccess) {
                                                            context.getString(R.string.card_saved)
                                                        } else {
                                                            context.getString(R.string.card_save_failed)
                                                        }
                                                        snackbarHostState.showSnackbar(msg)
                                                    } else {
                                                        pendingBitmapToSave = bitmap
                                                        createDocumentLauncher.launch(fileName)
                                                    }
                                                } catch (_: Exception) {
                                                    snackbarHostState.showSnackbar(
                                                        context.getString(R.string.card_save_failed)
                                                    )
                                                } finally {
                                                    isSavingCard = false
                                                }
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }

                    if (showResults) DisclaimerBanner()
                }
            }
        }
    }
}
