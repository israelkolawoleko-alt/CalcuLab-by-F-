// Copyright (c) Fʟɪɴᴛㅤ⊘. All rights reserved.
package com.example.ui.calculator

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.AngleMode
import com.example.domain.CalcError
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily

enum class KeyStyle {
    NUMBER,
    OPERATOR,
    EQUALS,
    CLEAR,
    ACTION,
    SCIENTIFIC,
    SCIENTIFIC_ACTIVE,
}

@Composable
fun CalculatorTopBar(
    isScientific: Boolean,
    historyCount: Int,
    isHistoryActive: Boolean,
    isDarkTheme: Boolean,
    onSelectScientific: (Boolean) -> Unit,
    onHistoryClick: () -> Unit,
    onThemeToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        ModeSegmentedSwitch(
            isScientific = isScientific,
            onSelectScientific = onSelectScientific,
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            IconButton(
                onClick = onThemeToggle,
                modifier = Modifier.testTag("theme_toggle_button"),
            ) {
                Icon(
                    imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                    contentDescription = stringResource(R.string.toggle_theme_cd),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp),
                )
            }

            IconButton(
                onClick = onHistoryClick,
                modifier = Modifier.testTag("history_toggle_button"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = stringResource(R.string.history_open_cd),
                        tint = if (isHistoryActive) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        modifier = Modifier.size(24.dp),
                    )
                    if (historyCount > 0 && !isHistoryActive) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ModeSegmentedSwitch(
    isScientific: Boolean,
    onSelectScientific: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.heightIn(min = 48.dp),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
    ) {
        Row(
            modifier = Modifier.padding(4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            ModeSegmentTab(
                label = stringResource(R.string.mode_standard),
                icon = Icons.Rounded.Calculate,
                selected = !isScientific,
                onClick = { onSelectScientific(false) },
                testTag = "mode_standard_button",
            )
            ModeSegmentTab(
                label = stringResource(R.string.mode_scientific),
                icon = Icons.Rounded.Functions,
                selected = isScientific,
                onClick = { onSelectScientific(true) },
                testTag = "mode_scientific_button",
            )
        }
    }
}

@Composable
private fun ModeSegmentTab(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    val containerColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.surfaceContainerLowest else Color.Transparent,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "mode_tab_bg",
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "mode_tab_fg",
    )
    Surface(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 40.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Tab, onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        tonalElevation = if (selected) 2.dp else 0.dp,
        shadowElevation = if (selected) 1.dp else 0.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else contentColor,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                ),
                color = contentColor,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
fun DisplayPanel(
    uiState: CalculatorUiState,
    onAngleModeToggle: () -> Unit,
    onLastExpressionTap: () -> Unit,
    onCopyResult: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val exprScrollState = rememberScrollState()
    val displayExpr = uiState.displayExpression
    val operatorAccent = MaterialTheme.colorScheme.primary
    val funcAccent = MaterialTheme.colorScheme.secondary
    val baseInk = MaterialTheme.colorScheme.onSurface

    val styledExpression = remember(displayExpr, operatorAccent, funcAccent, baseInk) {
        highlightExpression(displayExpr, baseInk, operatorAccent, funcAccent)
    }

    LaunchedEffect(displayExpr) {
        exprScrollState.animateScrollTo(exprScrollState.maxValue)
    }

    val panelBrush = Brush.verticalGradient(
        colors = listOf(
            MaterialTheme.colorScheme.surfaceContainerLow,
            MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.88f),
        ),
    )

    val mainFontSize = remember(displayExpr.length) {
        when {
            displayExpr.length <= 9 -> 46.sp
            displayExpr.length <= 13 -> 38.sp
            displayExpr.length <= 18 -> 31.sp
            else -> 26.sp
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("calculator_display"),
        shape = RoundedCornerShape(24.dp),
        color = Color.Transparent,
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
        ),
    ) {
        Column(
            modifier = Modifier
                .background(panelBrush)
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top status strip: angle badge, 2nd indicator, unclosed paren hint, copy button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AnimatedVisibility(visible = uiState.isScientific) {
                        Surface(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(onClick = onAngleModeToggle)
                                .testTag("display_angle_badge"),
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                        ) {
                            Text(
                                text = if (uiState.angleMode == AngleMode.DEG) {
                                    stringResource(R.string.angle_deg)
                                } else {
                                    stringResource(R.string.angle_rad)
                                },
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                    }

                    AnimatedVisibility(visible = uiState.isScientific && uiState.isSecondFunction) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                        ) {
                            Text(
                                text = stringResource(R.string.second_fn),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            )
                        }
                    }

                    if (uiState.unclosedParenCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        ) {
                            Text(
                                text = ")×${uiState.unclosedParenCount}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            )
                        }
                    }
                }

                if (uiState.expression.isNotEmpty() || !uiState.previewResult.isNullOrBlank()) {
                    IconButton(
                        onClick = onCopyResult,
                        modifier = Modifier.testTag("copy_result_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = stringResource(R.string.copy_result_cd),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.height(48.dp))
                }
            }

            // Middle + bottom: previous equation, main expression, live preview / error
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (uiState.displayLastExpression != null) {
                    Text(
                        text = uiState.displayLastExpression ?: "",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontFeatureSettings = "tnum",
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onLastExpressionTap)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                            .testTag("last_expression_text"),
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(exprScrollState),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    val emptyCd = stringResource(R.string.display_empty_cd)
                    if (displayExpr.isEmpty()) {
                        Text(
                            text = "0",
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontSize = 46.sp,
                                lineHeight = 52.sp,
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                            maxLines = 1,
                            modifier = Modifier.semantics { contentDescription = emptyCd },
                        )
                    } else {
                        Text(
                            text = styledExpression,
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontSize = mainFontSize,
                                lineHeight = mainFontSize * 1.15f,
                                fontWeight = if (uiState.justEvaluated) FontWeight.Bold else FontWeight.Medium,
                            ),
                            textAlign = TextAlign.End,
                            maxLines = 1,
                            modifier = Modifier.testTag("expression_text"),
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 28.dp),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    val errorRes = uiState.error?.toStringRes()
                    AnimatedContent(
                        targetState = errorRes to uiState.previewResult,
                        transitionSpec = {
                            (fadeIn() + slideInVertically { it / 3 }) togetherWith
                                (fadeOut() + slideOutVertically { -it / 3 })
                        },
                        label = "preview_or_error",
                    ) { (err, preview) ->
                        when {
                            err != null -> {
                                Text(
                                    text = stringResource(err),
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = SpaceGroteskFontFamily,
                                    ),
                                    color = MaterialTheme.colorScheme.error,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.testTag("error_text"),
                                )
                            }
                            !preview.isNullOrBlank() -> {
                                Text(
                                    text = "= $preview",
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.Medium,
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.testTag("preview_result_text"),
                                )
                            }
                            else -> {
                                Spacer(modifier = Modifier.height(24.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ScientificKeypad(
    angleMode: AngleMode,
    isSecondFunction: Boolean,
    onToggleAngleMode: () -> Unit,
    onToggleSecond: () -> Unit,
    onOpenParen: () -> Unit,
    onCloseParen: () -> Unit,
    onOperator: (String) -> Unit,
    onFunction: (String) -> Unit,
    onConstant: (String) -> Unit,
    onPostfix: (String) -> Unit,
    onReciprocal: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val gap = 7.dp
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(gap),
    ) {
        // Row 1: Mode, 2nd, (, ), xʸ
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            horizontalArrangement = Arrangement.spacedBy(gap),
        ) {
            CalcKey(
                label = if (angleMode == AngleMode.DEG) "DEG" else "RAD",
                style = KeyStyle.SCIENTIFIC_ACTIVE,
                fontSize = 13.sp,
                onClick = onToggleAngleMode,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("key_angle_mode"),
            )
            CalcKey(
                label = "2nd",
                style = if (isSecondFunction) KeyStyle.SCIENTIFIC_ACTIVE else KeyStyle.SCIENTIFIC,
                fontSize = 13.sp,
                onClick = onToggleSecond,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("key_second"),
            )
            CalcKey(
                label = "(",
                style = KeyStyle.SCIENTIFIC,
                fontSize = 17.sp,
                onClick = onOpenParen,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("key_open_paren"),
            )
            CalcKey(
                label = ")",
                style = KeyStyle.SCIENTIFIC,
                fontSize = 17.sp,
                onClick = onCloseParen,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("key_close_paren"),
            )
            CalcKey(
                label = "xʸ",
                style = KeyStyle.SCIENTIFIC,
                fontSize = 16.sp,
                onClick = { onOperator("^") },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("key_power"),
            )
        }

        // Row 2: sin/sin⁻¹, cos/cos⁻¹, tan/tan⁻¹, ln/eˣ, log/10ˣ
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            horizontalArrangement = Arrangement.spacedBy(gap),
        ) {
            CalcKey(
                label = if (isSecondFunction) "sin⁻¹" else "sin",
                style = KeyStyle.SCIENTIFIC,
                fontSize = if (isSecondFunction) 13.sp else 15.sp,
                onClick = { onFunction(if (isSecondFunction) "sin⁻¹(" else "sin(") },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("key_sin"),
            )
            CalcKey(
                label = if (isSecondFunction) "cos⁻¹" else "cos",
                style = KeyStyle.SCIENTIFIC,
                fontSize = if (isSecondFunction) 13.sp else 15.sp,
                onClick = { onFunction(if (isSecondFunction) "cos⁻¹(" else "cos(") },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("key_cos"),
            )
            CalcKey(
                label = if (isSecondFunction) "tan⁻¹" else "tan",
                style = KeyStyle.SCIENTIFIC,
                fontSize = if (isSecondFunction) 13.sp else 15.sp,
                onClick = { onFunction(if (isSecondFunction) "tan⁻¹(" else "tan(") },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("key_tan"),
            )
            CalcKey(
                label = if (isSecondFunction) "eˣ" else "ln",
                style = KeyStyle.SCIENTIFIC,
                fontSize = 15.sp,
                onClick = { onFunction(if (isSecondFunction) "e^(" else "ln(") },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("key_ln"),
            )
            CalcKey(
                label = if (isSecondFunction) "10ˣ" else "log",
                style = KeyStyle.SCIENTIFIC,
                fontSize = 15.sp,
                onClick = { onFunction(if (isSecondFunction) "10^(" else "log(") },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("key_log"),
            )
        }

        // Row 3: √/³√, x²/x³, π/|x|, e/1/x, !
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            horizontalArrangement = Arrangement.spacedBy(gap),
        ) {
            CalcKey(
                label = if (isSecondFunction) "³√x" else "√x",
                style = KeyStyle.SCIENTIFIC,
                fontSize = 15.sp,
                onClick = { onFunction(if (isSecondFunction) "³√(" else "√(") },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("key_sqrt"),
            )
            CalcKey(
                label = if (isSecondFunction) "x³" else "x²",
                style = KeyStyle.SCIENTIFIC,
                fontSize = 16.sp,
                onClick = { onPostfix(if (isSecondFunction) "³" else "²") },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("key_square"),
            )
            CalcKey(
                label = if (isSecondFunction) "|x|" else "π",
                style = KeyStyle.SCIENTIFIC,
                fontSize = 16.sp,
                onClick = {
                    if (isSecondFunction) onFunction("abs(") else onConstant("π")
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("key_pi"),
            )
            CalcKey(
                label = if (isSecondFunction) "1/x" else "e",
                style = KeyStyle.SCIENTIFIC,
                fontSize = if (isSecondFunction) 14.sp else 16.sp,
                onClick = {
                    if (isSecondFunction) onReciprocal() else onConstant("e")
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("key_e"),
            )
            CalcKey(
                label = "n!",
                style = KeyStyle.SCIENTIFIC,
                fontSize = 15.sp,
                onClick = { onPostfix("!") },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("key_factorial"),
            )
        }
    }
}

@Composable
fun StandardKeypad(
    onDigit: (String) -> Unit,
    onDecimal: () -> Unit,
    onOperator: (String) -> Unit,
    onPercent: () -> Unit,
    onToggleSign: () -> Unit,
    onClear: () -> Unit,
    onBackspace: () -> Unit,
    onEquals: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val gap = 8.dp
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(gap),
    ) {
        // Row 1: AC, ⌫, %, ÷
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .heightIn(min = 52.dp),
            horizontalArrangement = Arrangement.spacedBy(gap),
        ) {
            CalcKey(
                label = "AC",
                style = KeyStyle.CLEAR,
                fontSize = 20.sp,
                contentDesc = stringResource(R.string.clear_cd),
                onClick = onClear,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("key_clear"),
            )
            CalcIconKey(
                icon = Icons.AutoMirrored.Rounded.Backspace,
                style = KeyStyle.ACTION,
                contentDesc = stringResource(R.string.backspace_cd),
                onClick = onBackspace,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("key_backspace"),
            )
            CalcKey(
                label = "%",
                style = KeyStyle.ACTION,
                fontSize = 22.sp,
                onClick = onPercent,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("key_percent"),
            )
            CalcKey(
                label = "÷",
                style = KeyStyle.OPERATOR,
                fontSize = 28.sp,
                onClick = { onOperator("÷") },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("key_divide"),
            )
        }

        // Row 2: 7, 8, 9, ×
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .heightIn(min = 52.dp),
            horizontalArrangement = Arrangement.spacedBy(gap),
        ) {
            listOf("7", "8", "9").forEach { d ->
                CalcKey(
                    label = d,
                    style = KeyStyle.NUMBER,
                    onClick = { onDigit(d) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag("key_$d"),
                )
            }
            CalcKey(
                label = "×",
                style = KeyStyle.OPERATOR,
                fontSize = 28.sp,
                onClick = { onOperator("×") },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("key_multiply"),
            )
        }

        // Row 3: 4, 5, 6, −
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .heightIn(min = 52.dp),
            horizontalArrangement = Arrangement.spacedBy(gap),
        ) {
            listOf("4", "5", "6").forEach { d ->
                CalcKey(
                    label = d,
                    style = KeyStyle.NUMBER,
                    onClick = { onDigit(d) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag("key_$d"),
                )
            }
            CalcKey(
                label = "−",
                style = KeyStyle.OPERATOR,
                fontSize = 28.sp,
                onClick = { onOperator("−") },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("key_subtract"),
            )
        }

        // Row 4: 1, 2, 3, +
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .heightIn(min = 52.dp),
            horizontalArrangement = Arrangement.spacedBy(gap),
        ) {
            listOf("1", "2", "3").forEach { d ->
                CalcKey(
                    label = d,
                    style = KeyStyle.NUMBER,
                    onClick = { onDigit(d) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag("key_$d"),
                )
            }
            CalcKey(
                label = "+",
                style = KeyStyle.OPERATOR,
                fontSize = 28.sp,
                onClick = { onOperator("+") },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("key_add"),
            )
        }

        // Row 5: +/-, 0, ., =
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .heightIn(min = 52.dp),
            horizontalArrangement = Arrangement.spacedBy(gap),
        ) {
            CalcKey(
                label = "+/−",
                style = KeyStyle.NUMBER,
                fontSize = 20.sp,
                onClick = onToggleSign,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("key_negate"),
            )
            CalcKey(
                label = "0",
                style = KeyStyle.NUMBER,
                onClick = { onDigit("0") },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("key_0"),
            )
            CalcKey(
                label = ".",
                style = KeyStyle.NUMBER,
                fontSize = 28.sp,
                onClick = onDecimal,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("key_decimal"),
            )
            CalcKey(
                label = "=",
                style = KeyStyle.EQUALS,
                fontSize = 30.sp,
                contentDesc = stringResource(R.string.equals_cd),
                onClick = onEquals,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("key_equals"),
            )
        }
    }
}

@Composable
private fun CalcKey(
    label: String,
    style: KeyStyle,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 24.sp,
    contentDesc: String? = null,
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessHigh,
        ),
        label = "key_scale",
    )

    val (bgColor, fgColor, borderColor) = keyColors(style)
    val shape = RoundedCornerShape(if (style == KeyStyle.SCIENTIFIC || style == KeyStyle.SCIENTIFIC_ACTIVE) 14.dp else 20.dp)

    Surface(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true),
                role = Role.Button,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
            )
            .then(
                if (contentDesc != null) Modifier.semantics { contentDescription = contentDesc } else Modifier
            ),
        shape = shape,
        color = bgColor,
        border = borderColor?.let { BorderStroke(1.dp, it) },
        tonalElevation = when (style) {
            KeyStyle.NUMBER -> 1.dp
            KeyStyle.EQUALS -> 3.dp
            else -> 0.dp
        },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                fontFamily = if (style == KeyStyle.NUMBER || style == KeyStyle.OPERATOR || style == KeyStyle.EQUALS) {
                    SpaceGroteskFontFamily
                } else {
                    JetBrainsMonoFontFamily
                },
                fontSize = fontSize,
                fontWeight = when (style) {
                    KeyStyle.EQUALS, KeyStyle.OPERATOR, KeyStyle.CLEAR, KeyStyle.SCIENTIFIC_ACTIVE -> FontWeight.SemiBold
                    KeyStyle.SCIENTIFIC -> FontWeight.Medium
                    else -> FontWeight.Medium
                },
                color = fgColor,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
private fun CalcIconKey(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    style: KeyStyle,
    contentDesc: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessHigh,
        ),
        label = "icon_key_scale",
    )

    val (bgColor, fgColor, borderColor) = keyColors(style)
    val shape = RoundedCornerShape(20.dp)

    Surface(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true),
                role = Role.Button,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
            ),
        shape = shape,
        color = bgColor,
        border = borderColor?.let { BorderStroke(1.dp, it) },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDesc,
                tint = fgColor,
                modifier = Modifier.size(23.dp),
            )
        }
    }
}

@Composable
private fun keyColors(style: KeyStyle): Triple<Color, Color, Color?> {
    val cs = MaterialTheme.colorScheme
    return when (style) {
        KeyStyle.NUMBER -> Triple(
            cs.surfaceContainerLowest,
            cs.onSurface,
            cs.outlineVariant.copy(alpha = 0.45f),
        )
        KeyStyle.OPERATOR -> Triple(
            cs.secondaryContainer,
            cs.onSecondaryContainer,
            cs.secondary.copy(alpha = 0.16f),
        )
        KeyStyle.EQUALS -> Triple(
            cs.primary,
            cs.onPrimary,
            null,
        )
        KeyStyle.CLEAR -> Triple(
            cs.primaryContainer,
            cs.onPrimaryContainer,
            cs.primary.copy(alpha = 0.2f),
        )
        KeyStyle.ACTION -> Triple(
            cs.surfaceContainerHigh,
            cs.onSurface,
            cs.outlineVariant.copy(alpha = 0.35f),
        )
        KeyStyle.SCIENTIFIC -> Triple(
            cs.surfaceContainer,
            cs.onSurface,
            cs.outlineVariant.copy(alpha = 0.45f),
        )
        KeyStyle.SCIENTIFIC_ACTIVE -> Triple(
            cs.tertiaryContainer,
            cs.onTertiaryContainer,
            cs.tertiary.copy(alpha = 0.35f),
        )
    }
}

private fun highlightExpression(
    expression: String,
    baseColor: Color,
    operatorColor: Color,
    functionColor: Color,
): AnnotatedString = buildAnnotatedString {
    append(expression)
    var i = 0
    while (i < expression.length) {
        val ch = expression[i]
        when {
            ch in charArrayOf('+', '−', '-', '×', '÷', '^', '%') -> {
                addStyle(SpanStyle(color = operatorColor), i, i + 1)
                i++
            }
            ch in charArrayOf('(', ')', 'π', 'e', '√', '!', '²', '³') -> {
                addStyle(SpanStyle(color = functionColor), i, i + 1)
                i++
            }
            ch.isLetter() -> {
                val start = i
                while (i < expression.length && (expression[i].isLetter() || expression[i] == '⁻' || expression[i] == '¹')) {
                    i++
                }
                addStyle(SpanStyle(color = functionColor), start, i)
            }
            else -> {
                addStyle(SpanStyle(color = baseColor), i, i + 1)
                i++
            }
        }
    }
}

private fun CalcError.toStringRes(): Int = when (this) {
    CalcError.DIVIDE_BY_ZERO -> R.string.error_divide_by_zero
    CalcError.DOMAIN -> R.string.error_domain
    CalcError.SYNTAX -> R.string.error_syntax
    CalcError.OVERFLOW -> R.string.error_overflow
    CalcError.UNDEFINED -> R.string.error_undefined
}
