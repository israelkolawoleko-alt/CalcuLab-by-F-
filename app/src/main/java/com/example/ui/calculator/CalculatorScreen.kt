// Copyright (c) Fʟɪɴᴛㅤ⊘. All rights reserved.
package com.example.ui.calculator

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R

@Composable
fun CalculatorScreen(
    viewModel: CalculatorViewModel,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()
    val isDarkTheme = uiState.darkThemeOverride ?: systemDark

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is CalculatorUiEvent.ResultInserted -> {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(
                        message = context.getString(R.string.history_reused_snackbar, event.displayValue),
                        duration = SnackbarDuration.Short,
                    )
                }
                CalculatorUiEvent.EquationLoaded -> {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(
                        message = context.getString(R.string.history_loaded_snackbar),
                        duration = SnackbarDuration.Short,
                    )
                }
                is CalculatorUiEvent.CopyToClipboard -> {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    clipboard?.setPrimaryClip(ClipData.newPlainText("CalcuLab", event.text))
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(
                        message = context.getString(R.string.copied_snackbar),
                        duration = SnackbarDuration.Short,
                    )
                }
                CalculatorUiEvent.SaveError -> {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(
                        message = context.getString(R.string.history_save_error),
                        duration = SnackbarDuration.Short,
                    )
                }
            }
        }
    }

    if (uiState.showClearHistoryDialog) {
        ClearHistoryConfirmDialog(
            onConfirm = viewModel::confirmClearHistory,
            onDismiss = viewModel::dismissClearHistoryDialog,
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            val containerMaxWidth = maxWidth
            val isWideLayout = containerMaxWidth >= 600.dp

            // Close overlay side panel on system back press when on compact screens
            BackHandler(enabled = !isWideLayout && uiState.isHistoryDrawerOpen) {
                viewModel.setHistoryDrawerOpen(false)
            }

            if (isWideLayout) {
                Row(modifier = Modifier.fillMaxSize()) {
                    CalculatorMainPane(
                        uiState = uiState,
                        isDarkTheme = isDarkTheme,
                        isHistoryActive = uiState.isWideHistoryVisible,
                        onHistoryClick = viewModel::toggleWideHistoryPanel,
                        onThemeToggle = { viewModel.toggleTheme(isDarkTheme) },
                        viewModel = viewModel,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )

                    AnimatedVisibility(
                        visible = uiState.isWideHistoryVisible,
                        enter = slideInHorizontally(
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            initialOffsetX = { it },
                        ) + fadeIn(),
                        exit = slideOutHorizontally(
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            targetOffsetX = { it },
                        ) + fadeOut(),
                    ) {
                        Row(modifier = Modifier.fillMaxHeight()) {
                            VerticalDivider(
                                thickness = 1.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                            )
                            HistorySidePanel(
                                history = uiState.history,
                                showCloseButton = false,
                                onReuseResult = viewModel::reuseHistoryResult,
                                onLoadEquation = viewModel::loadHistoryEquation,
                                onDeleteEntry = viewModel::deleteHistoryEntry,
                                onClearAllClick = viewModel::requestClearHistory,
                                onCloseClick = viewModel::toggleWideHistoryPanel,
                                modifier = Modifier.width(320.dp),
                            )
                        }
                    }
                }
            } else {
                // Compact layout: calculator full width + slide-over right-edge History side panel
                Box(modifier = Modifier.fillMaxSize()) {
                    CalculatorMainPane(
                        uiState = uiState,
                        isDarkTheme = isDarkTheme,
                        isHistoryActive = uiState.isHistoryDrawerOpen,
                        onHistoryClick = { viewModel.setHistoryDrawerOpen(true) },
                        onThemeToggle = { viewModel.toggleTheme(isDarkTheme) },
                        viewModel = viewModel,
                        modifier = Modifier.fillMaxSize(),
                    )

                    // Scrim
                    AnimatedVisibility(
                        visible = uiState.isHistoryDrawerOpen,
                        enter = fadeIn(),
                        exit = fadeOut(),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.42f))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = { viewModel.setHistoryDrawerOpen(false) },
                                ),
                        )
                    }

                    // Slide-over right-side panel
                    AnimatedVisibility(
                        visible = uiState.isHistoryDrawerOpen,
                        enter = slideInHorizontally(
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMediumLow,
                            ),
                            initialOffsetX = { it },
                        ),
                        exit = slideOutHorizontally(
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMediumLow,
                            ),
                            targetOffsetX = { it },
                        ),
                        modifier = Modifier.align(Alignment.CenterEnd),
                    ) {
                        HistorySidePanel(
                            history = uiState.history,
                            showCloseButton = true,
                            onReuseResult = viewModel::reuseHistoryResult,
                            onLoadEquation = viewModel::loadHistoryEquation,
                            onDeleteEntry = viewModel::deleteHistoryEntry,
                            onClearAllClick = viewModel::requestClearHistory,
                            onCloseClick = { viewModel.setHistoryDrawerOpen(false) },
                            modifier = Modifier
                                .fillMaxHeight()
                                .width((containerMaxWidth * 0.84f).coerceAtMost(360.dp))
                                .windowInsetsPadding(WindowInsets(0, 0, 0, 0)),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CalculatorMainPane(
    uiState: CalculatorUiState,
    isDarkTheme: Boolean,
    isHistoryActive: Boolean,
    onHistoryClick: () -> Unit,
    onThemeToggle: () -> Unit,
    viewModel: CalculatorViewModel,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        CalculatorTopBar(
            isScientific = uiState.isScientific,
            historyCount = uiState.history.size,
            isHistoryActive = isHistoryActive,
            isDarkTheme = isDarkTheme,
            onSelectScientific = viewModel::setScientificMode,
            onHistoryClick = onHistoryClick,
            onThemeToggle = onThemeToggle,
        )

        DisplayPanel(
            uiState = uiState,
            onAngleModeToggle = viewModel::toggleAngleMode,
            onLastExpressionTap = viewModel::onLastExpressionTap,
            onCopyResult = viewModel::onCopyCurrentResult,
            modifier = Modifier
                .fillMaxWidth()
                .weight(if (uiState.isScientific) 0.95f else 1.15f),
        )

        AnimatedVisibility(
            visible = uiState.isScientific,
            enter = expandVertically(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            ) + fadeIn(),
            exit = shrinkVertically(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            ) + fadeOut(),
        ) {
            ScientificKeypad(
                angleMode = uiState.angleMode,
                isSecondFunction = uiState.isSecondFunction,
                onToggleAngleMode = viewModel::toggleAngleMode,
                onToggleSecond = viewModel::toggleSecondFunction,
                onOpenParen = viewModel::onOpenParen,
                onCloseParen = viewModel::onCloseParen,
                onOperator = viewModel::onOperator,
                onFunction = viewModel::onFunction,
                onConstant = viewModel::onConstant,
                onPostfix = viewModel::onPostfix,
                onReciprocal = viewModel::onReciprocal,
            )
        }

        StandardKeypad(
            onDigit = viewModel::onDigit,
            onDecimal = viewModel::onDecimalPoint,
            onOperator = viewModel::onOperator,
            onPercent = { viewModel.onPostfix("%") },
            onToggleSign = viewModel::onToggleSign,
            onClear = viewModel::onClear,
            onBackspace = viewModel::onBackspace,
            onEquals = viewModel::onEquals,
            modifier = Modifier
                .fillMaxWidth()
                .weight(if (uiState.isScientific) 1.55f else 1.85f),
        )

        Spacer(modifier = Modifier.height(2.dp))
    }
}
