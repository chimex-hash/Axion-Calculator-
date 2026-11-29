package com.axion.precisioncalc.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.axion.precisioncalc.R
import com.axion.precisioncalc.domain.ScientificEngine
import com.axion.precisioncalc.ui.theme.LocalAxionPalette
import com.axion.precisioncalc.ui.theme.TabularExpressionStyle
import com.axion.precisioncalc.ui.theme.TabularPreviewStyle
import kotlinx.coroutines.delay

import androidx.compose.foundation.layout.Box
import androidx.compose.ui.text.font.FontWeight
@Composable
fun OverheadStackedDisplay(
    expression: String,
    cursorPosition: Int,
    onCursorChange: (Int) -> Unit,
    onMoveCursorLeft: () -> Unit,
    onMoveCursorRight: () -> Unit,
    livePreview: String?,
    errorMessage: String?,
    previousExpression: String?,
    justEvaluated: Boolean,
    hapticsEnabled: Boolean = true,
    onUseInBillTax: ((String) -> Unit)? = null,
    onUseInExpenseScratchpad: ((String) -> Unit)? = null,
    onUseInCurrency: ((String) -> Unit)? = null,
    onUseInUnit: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val palette = LocalAxionPalette.current
    val scrollState = rememberScrollState()
    val clipboard = LocalClipboardManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val triggerHaptic = rememberAxionHapticTrigger(hapticsEnabled)
    var showCopied by remember { mutableStateOf(false) }
    var showUseInMenu by remember { mutableStateOf(false) }
    var textLayoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }

    val clearFadeAlpha = remember { Animatable(1f) }
    var hadNonEmptyExpression by remember { mutableStateOf(false) }
    LaunchedEffect(expression, previousExpression) {
        if (expression.isEmpty() && previousExpression == null && hadNonEmptyExpression) {
            clearFadeAlpha.snapTo(0.25f)
            clearFadeAlpha.animateTo(1f, animationSpec = tween(durationMillis = 140))
        }
        hadNonEmptyExpression = expression.isNotEmpty()
    }

    val cursorTransition = rememberInfiniteTransition(label = "axion_cursor_blink")
    val cursorAlpha by cursorTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 1060
                1f at 0
                1f at 480
                0.08f at 580
                0.08f at 960
                1f at 1060
            },
            repeatMode = RepeatMode.Restart
        ),
        label = "cursor_alpha"
    )

    val mapping = remember(expression) {
        ScientificEngine.formatExpressionWithMapping(expression)
    }
    val clampedRawCursor = cursorPosition.coerceIn(0, expression.length)
    val displayCursorOffset = if (expression.isEmpty()) {
        1 // Place cursor right after idle "0"
    } else {
        mapping.rawToDisplay[clampedRawCursor].coerceIn(0, mapping.formatted.length)
    }

    LaunchedEffect(expression) {
        if (clampedRawCursor >= expression.length) {
            scrollState.animateScrollTo(scrollState.maxValue)
        }
    }

    LaunchedEffect(showCopied) {
        if (showCopied) {
            delay(1500)
            showCopied = false
        }
    }

    val copyableValue: String? = when {
        !livePreview.isNullOrBlank() -> livePreview
        justEvaluated && expression.isNotBlank() -> expression
        else -> null
    }

    val transferableResult = remember(expression, livePreview, errorMessage, justEvaluated) {
        ScientificEngine.resolveTransferableNumericResult(
            expression = expression,
            livePreview = livePreview,
            errorMessage = errorMessage,
            justEvaluated = justEvaluated
        )
    }

    val hasTransferTargets = onUseInBillTax != null &&
        onUseInExpenseScratchpad != null &&
        onUseInCurrency != null &&
        onUseInUnit != null

    val triggerCopy = {
        if (!copyableValue.isNullOrBlank()) {
            triggerHaptic()
            clipboard.setText(AnnotatedString(copyableValue))
            showCopied = true
        }
    }

    val formattedPrevious = remember(previousExpression) {
        previousExpression?.let { prev ->
            if (prev.endsWith(" =")) {
                "${ScientificEngine.formatExpressionForDisplay(prev.dropLast(2))} ="
            } else {
                ScientificEngine.formatExpressionForDisplay(prev)
            }
        }
    }

    val formattedCopyable = remember(copyableValue) {
        copyableValue?.let { ScientificEngine.formatNumberForDisplay(it) }
    }

    val displayText = if (expression.isEmpty()) "0" else mapping.formatted

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.Bottom,
        horizontalAlignment = Alignment.End
    ) {
        AnimatedContent(
            targetState = formattedPrevious,
            transitionSpec = {
                (slideInVertically(tween(180)) { it / 2 } + fadeIn(tween(180))) togetherWith
                    (slideOutVertically(tween(140)) { -it / 2 } + fadeOut(tween(140)))
            },
            label = "previousExpressionSlide"
        ) { prevText ->
            if (!prevText.isNullOrBlank()) {
                Text(
                    text = prevText,
                    color = palette.textMuted,
                    fontSize = 14.sp,
                    textAlign = TextAlign.End,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp)
                )
            }
        }

        // Read-only, non-IME scrollable expression surface: tapping adjusts cursor without opening system soft keyboard.
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f, fill = true)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = maxHeight)
                    .verticalScroll(scrollState)
                    .pointerInput(expression) {
                        detectTapGestures {
                            keyboardController?.hide()
                            onCursorChange(0)
                        }
                    },
                verticalArrangement = Arrangement.Bottom,
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = displayText,
                    style = TabularExpressionStyle.copy(
                        color = if (expression.isEmpty()) palette.textMuted else palette.textPrimary,
                        textAlign = TextAlign.End
                    ),
                    softWrap = true,
                    maxLines = Int.MAX_VALUE,
                    onTextLayout = { textLayoutResult = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer { alpha = clearFadeAlpha.value }
                        .drawWithContent {
                            drawContent()
                            val layout = textLayoutResult ?: return@drawWithContent
                            val safeOffset = displayCursorOffset.coerceIn(0, displayText.length)
                            val cursorRect = layout.getCursorRect(safeOffset)
                            val strokePx = 2.5.dp.toPx()
                            val verticalPad = (cursorRect.height * 0.10f)
                            val top = (cursorRect.top + verticalPad).coerceAtLeast(0f)
                            val bottom = (cursorRect.bottom - verticalPad).coerceAtMost(size.height)
                            val x = cursorRect.left.coerceIn(0f, (size.width - strokePx).coerceAtLeast(0f))
                            drawRoundRect(
                                color = palette.accentCyan.copy(alpha = cursorAlpha),
                                topLeft = Offset(x, top),
                                size = Size(strokePx, (bottom - top).coerceAtLeast(strokePx)),
                                cornerRadius = CornerRadius(strokePx / 2f, strokePx / 2f)
                            )
                        }
                        .padding(end = 5.dp)
                        .pointerInput(expression, mapping) {
                            detectTapGestures { tapOffset ->
                                keyboardController?.hide()
                                if (expression.isEmpty()) {
                                    onCursorChange(0)
                                    return@detectTapGestures
                                }
                                val layout = textLayoutResult ?: return@detectTapGestures
                                val displayIdx = layout
                                    .getOffsetForPosition(tapOffset)
                                    .coerceIn(0, mapping.formatted.length)
                                val rawPos = mapping.displayToRaw[displayIdx]
                                onCursorChange(rawPos)
                            }
                        }
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        HorizontalDivider(color = palette.keyBorder.copy(alpha = 0.6f), thickness = 1.dp)
        Spacer(modifier = Modifier.height(10.dp))

        when {
            !errorMessage.isNullOrBlank() -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CursorNudgeControls(
                        canMoveLeft = clampedRawCursor > 0,
                        canMoveRight = clampedRawCursor < expression.length,
                        onMoveLeft = {
                            triggerHaptic()
                            onMoveCursorLeft()
                        },
                        onMoveRight = {
                            triggerHaptic()
                            onMoveCursorRight()
                        }
                    )
                    Text(
                        text = errorMessage,
                        color = palette.errorText,
                        fontSize = 15.sp,
                        textAlign = TextAlign.End,
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 8.dp)
                    )
                }
            }
            copyableValue != null || (transferableResult != null && hasTransferTargets) -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CursorNudgeControls(
                            canMoveLeft = clampedRawCursor > 0,
                            canMoveRight = clampedRawCursor < expression.length,
                            onMoveLeft = {
                                triggerHaptic()
                                onMoveCursorLeft()
                            },
                            onMoveRight = {
                                triggerHaptic()
                                onMoveCursorRight()
                            }
                        )
                        if (copyableValue != null) {
                            Surface(
                                onClick = triggerCopy,
                                shape = RoundedCornerShape(10.dp),
                                color = palette.keyDigitSurface
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (showCopied) Icons.Default.Check else Icons.Default.ContentCopy,
                                        contentDescription = stringResource(R.string.cd_copy_result),
                                        tint = palette.accentCyan,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (showCopied) stringResource(R.string.copied_feedback) else "Copy",
                                        color = palette.textSecondary,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                        if (transferableResult != null && hasTransferTargets) {
                            Box {
                                Surface(
                                    onClick = {
                                        triggerHaptic()
                                        showUseInMenu = true
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    color = palette.keyOperatorSurface,
                                    border = BorderStroke(1.dp, palette.accentCyan.copy(alpha = 0.45f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.CallMade,
                                            contentDescription = null,
                                            tint = palette.accentCyan,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = stringResource(R.string.use_in_chip),
                                            color = palette.accentCyan,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }

                                DropdownMenu(
                                    expanded = showUseInMenu,
                                    onDismissRequest = { showUseInMenu = false },
                                    containerColor = palette.surfacePanel
                                ) {
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = stringResource(R.string.use_in_bill_tax),
                                                color = palette.textPrimary,
                                                fontSize = 13.sp
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Default.AccountBalanceWallet,
                                                contentDescription = null,
                                                tint = palette.accentCyan,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        },
                                        onClick = {
                                            triggerHaptic()
                                            showUseInMenu = false
                                            onUseInBillTax?.invoke(transferableResult)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = stringResource(R.string.use_in_scratchpad),
                                                color = palette.textPrimary,
                                                fontSize = 13.sp
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Default.ReceiptLong,
                                                contentDescription = null,
                                                tint = palette.accentCyan,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        },
                                        onClick = {
                                            triggerHaptic()
                                            showUseInMenu = false
                                            onUseInExpenseScratchpad?.invoke(transferableResult)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = stringResource(R.string.use_in_currency),
                                                color = palette.textPrimary,
                                                fontSize = 13.sp
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Default.CurrencyExchange,
                                                contentDescription = null,
                                                tint = palette.accentCyan,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        },
                                        onClick = {
                                            triggerHaptic()
                                            showUseInMenu = false
                                            onUseInCurrency?.invoke(transferableResult)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = stringResource(R.string.use_in_unit),
                                                color = palette.textPrimary,
                                                fontSize = 13.sp
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Default.Straighten,
                                                contentDescription = null,
                                                tint = palette.accentCyan,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        },
                                        onClick = {
                                            triggerHaptic()
                                            showUseInMenu = false
                                            onUseInUnit?.invoke(transferableResult)
                                        }
                                    )
                                }
                            }
                        }
                    }

                    if (formattedCopyable != null) {
                        Text(
                            text = "= $formattedCopyable",
                            style = TabularPreviewStyle.copy(
                                color = palette.accentCyan,
                                textAlign = TextAlign.End
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = 6.dp)
                                .clickable { triggerCopy() }
                        )
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
            else -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CursorNudgeControls(
                        canMoveLeft = clampedRawCursor > 0,
                        canMoveRight = clampedRawCursor < expression.length,
                        onMoveLeft = {
                            triggerHaptic()
                            onMoveCursorLeft()
                        },
                        onMoveRight = {
                            triggerHaptic()
                            onMoveCursorRight()
                        }
                    )
                    Text(
                        text = "Ready",
                        color = palette.textMuted,
                        fontSize = 12.sp,
                        textAlign = TextAlign.End
                    )
                }
            }
        }
    }
}

@Composable
private fun CursorNudgeControls(
    canMoveLeft: Boolean,
    canMoveRight: Boolean,
    onMoveLeft: () -> Unit,
    onMoveRight: () -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        CursorNudgeButton(
            icon = Icons.Default.ChevronLeft,
            contentDescription = stringResource(R.string.cd_cursor_left),
            enabled = canMoveLeft,
            onClick = onMoveLeft
        )
        CursorNudgeButton(
            icon = Icons.Default.ChevronRight,
            contentDescription = stringResource(R.string.cd_cursor_right),
            enabled = canMoveRight,
            onClick = onMoveRight
        )
    }
}

@Composable
private fun CursorNudgeButton(
    icon: ImageVector,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalAxionPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 700f),
        label = "nudgeScale"
    )
    val pressGlow by animateFloatAsState(
        targetValue = if (isPressed && enabled) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 700f),
        label = "nudgeGlow"
    )

    Surface(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(8.dp),
        color = palette.keyDigitSurface.copy(alpha = if (enabled) 1f else 0.45f),
        border = BorderStroke(
            1.dp,
            lerp(palette.keyBorder, palette.accentCyan, pressGlow * 0.8f)
        ),
        modifier = Modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (enabled) palette.accentCyan else palette.textMuted,
            modifier = Modifier
                .padding(horizontal = 6.dp, vertical = 4.dp)
                .size(16.dp)
        )
    }
}

