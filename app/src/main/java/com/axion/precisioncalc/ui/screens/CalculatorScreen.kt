package com.axion.precisioncalc.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import com.axion.precisioncalc.domain.ScientificEngine
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.axion.precisioncalc.R
import com.axion.precisioncalc.ui.CalculatorUiState
import com.axion.precisioncalc.ui.CalculatorViewModel
import com.axion.precisioncalc.ui.components.KeyVariant
import com.axion.precisioncalc.ui.components.OverheadStackedDisplay
import com.axion.precisioncalc.ui.components.PrecisionKey
import com.axion.precisioncalc.ui.components.rememberAxionHapticTrigger
import com.axion.precisioncalc.ui.theme.LocalAxionPalette

@Composable
fun CalculatorScreen(
    state: CalculatorUiState,
    viewModel: CalculatorViewModel,
    isSplitPane: Boolean,
    hingeWidthDp: Dp,
    modifier: Modifier = Modifier
) {
    val palette = LocalAxionPalette.current
    val triggerHaptic = rememberAxionHapticTrigger(state.hapticsEnabled)
    var isScientificExpanded by rememberSaveable { mutableStateOf(false) }

    val keyHandlerModifier = modifier.onPreviewKeyEvent { keyEvent ->
        if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
        when (keyEvent.key) {
            Key.DirectionLeft -> {
                viewModel.moveCursorLeft()
                true
            }
            Key.DirectionRight -> {
                viewModel.moveCursorRight()
                true
            }
            Key.Backspace -> {
                viewModel.backspace()
                true
            }
            Key.Enter, Key.NumPadEnter -> {
                viewModel.evaluate()
                true
            }
            else -> false
        }
    }

    if (isSplitPane) {
        // Landscape & Unfolded / Wide Screen:
        // Overhead Display on Left | Scientific Panel + Standard Keypad Side-by-Side on Right
        Row(
            modifier = keyHandlerModifier
                .fillMaxSize()
                .background(palette.background)
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Surface(
                modifier = Modifier
                    .weight(0.36f)
                    .fillMaxHeight(),
                shape = RoundedCornerShape(20.dp),
                color = palette.surfacePanel,
                border = BorderStroke(1.dp, palette.keyBorder)
            ) {
                OverheadStackedDisplay(
                    expression = state.expression,
                    cursorPosition = state.cursorPosition,
                    onCursorChange = viewModel::setCursorPosition,
                    onMoveCursorLeft = viewModel::moveCursorLeft,
                    onMoveCursorRight = viewModel::moveCursorRight,
                    livePreview = state.livePreview,
                    errorMessage = state.errorMessage,
                    previousExpression = state.previousExpression,
                    justEvaluated = state.justEvaluated,
                    hapticsEnabled = state.hapticsEnabled,
                    onUseInBillTax = viewModel::useResultInBillTax,
                    onUseInExpenseScratchpad = viewModel::useResultInExpenseScratchpad,
                    onUseInCurrency = viewModel::useResultInCurrencyConverter,
                    onUseInUnit = viewModel::useResultInUnitConverter
                )
            }

            Spacer(modifier = Modifier.width(maxOf(hingeWidthDp, 14.dp)))

            Row(
                modifier = Modifier
                    .weight(0.64f)
                    .fillMaxHeight(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ScientificPanel(
                    state = state,
                    viewModel = viewModel,
                    columns = 4,
                    modifier = Modifier
                        .weight(0.48f)
                        .fillMaxHeight()
                )
                StandardKeypad(
                    state = state,
                    viewModel = viewModel,
                    modifier = Modifier
                        .weight(0.52f)
                        .fillMaxHeight()
                )
            }
        }
    } else {
        // Compact Portrait:
        // Overhead Display on top + SCI / ƒ(x) toggle + expandable Scientific Drawer + Spacious Standard Keypad
        Column(
            modifier = keyHandlerModifier
                .fillMaxSize()
                .background(palette.background)
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .animateContentSize(animationSpec = spring(stiffness = 500f))
        ) {
            Surface(
                modifier = Modifier
                    .weight(if (isScientificExpanded) 0.25f else 0.37f)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = palette.surfacePanel,
                border = BorderStroke(1.dp, palette.keyBorder)
            ) {
                OverheadStackedDisplay(
                    expression = state.expression,
                    cursorPosition = state.cursorPosition,
                    onCursorChange = viewModel::setCursorPosition,
                    onMoveCursorLeft = viewModel::moveCursorLeft,
                    onMoveCursorRight = viewModel::moveCursorRight,
                    livePreview = state.livePreview,
                    errorMessage = state.errorMessage,
                    previousExpression = state.previousExpression,
                    justEvaluated = state.justEvaluated,
                    hapticsEnabled = state.hapticsEnabled,
                    onUseInBillTax = viewModel::useResultInBillTax,
                    onUseInExpenseScratchpad = viewModel::useResultInExpenseScratchpad,
                    onUseInCurrency = viewModel::useResultInCurrencyConverter,
                    onUseInUnit = viewModel::useResultInUnitConverter
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // SCI / ƒ(x) Slide-Out Handle Pill & Result Action Chips Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = {
                        triggerHaptic()
                        isScientificExpanded = !isScientificExpanded
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = if (isScientificExpanded) palette.keyOperatorSurface else palette.keySciSurface,
                    border = BorderStroke(
                        1.dp,
                        if (isScientificExpanded) palette.accentCyan else palette.keyBorder
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "ƒ(x) · ${stringResource(R.string.toggle_scientific)}",
                            color = if (isScientificExpanded) palette.accentCyan else palette.textSecondary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Icon(
                            imageVector = if (isScientificExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                            contentDescription = stringResource(R.string.cd_toggle_scientific),
                            tint = if (isScientificExpanded) palette.accentCyan else palette.textSecondary
                        )
                    }
                }

                val copyableValue = if (!state.livePreview.isNullOrBlank()) state.livePreview else if (state.justEvaluated && state.expression.isNotBlank()) state.expression else null
                val transferableResult = ScientificEngine.resolveTransferableNumericResult(
                    expression = state.expression,
                    livePreview = state.livePreview,
                    errorMessage = state.errorMessage,
                    justEvaluated = state.justEvaluated
                )

                if (copyableValue != null || transferableResult != null) {
                    val clipboard = LocalClipboardManager.current
                    var showCopied by remember { mutableStateOf(false) }
                    var showUseInMenu by remember { mutableStateOf(false) }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (copyableValue != null) {
                            Surface(
                                onClick = {
                                    triggerHaptic()
                                    clipboard.setText(AnnotatedString(copyableValue))
                                    showCopied = true
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = palette.keyDigitSurface,
                                border = BorderStroke(1.dp, palette.keyBorder)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (showCopied) Icons.Default.Check else Icons.Default.ContentCopy,
                                        contentDescription = "Copy result",
                                        tint = palette.accentCyan,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (showCopied) "Copied" else "Copy",
                                        color = palette.textSecondary,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }

                        if (transferableResult != null) {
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
                                            text = "Use in…",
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
                                        text = { Text("Bill, Discount & Tax", color = palette.textPrimary, fontSize = 13.sp) },
                                        leadingIcon = { Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, tint = palette.accentCyan, modifier = Modifier.size(18.dp)) },
                                        onClick = {
                                            triggerHaptic()
                                            showUseInMenu = false
                                            viewModel.useResultInBillTax(transferableResult)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Expense Scratchpad", color = palette.textPrimary, fontSize = 13.sp) },
                                        leadingIcon = { Icon(Icons.Default.ReceiptLong, contentDescription = null, tint = palette.accentCyan, modifier = Modifier.size(18.dp)) },
                                        onClick = {
                                            triggerHaptic()
                                            showUseInMenu = false
                                            viewModel.useResultInExpenseScratchpad(transferableResult)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Currency Converter", color = palette.textPrimary, fontSize = 13.sp) },
                                        leadingIcon = { Icon(Icons.Default.CurrencyExchange, contentDescription = null, tint = palette.accentCyan, modifier = Modifier.size(18.dp)) },
                                        onClick = {
                                            triggerHaptic()
                                            showUseInMenu = false
                                            viewModel.useResultInCurrencyConverter(transferableResult)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Unit Converter", color = palette.textPrimary, fontSize = 13.sp) },
                                        leadingIcon = { Icon(Icons.Default.Straighten, contentDescription = null, tint = palette.accentCyan, modifier = Modifier.size(18.dp)) },
                                        onClick = {
                                            triggerHaptic()
                                            showUseInMenu = false
                                            viewModel.useResultInUnitConverter(transferableResult)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = isScientificExpanded,
                enter = expandVertically(animationSpec = spring(stiffness = 500f)) + fadeIn(tween(180)),
                exit = shrinkVertically(animationSpec = spring(stiffness = 500f)) + fadeOut(tween(140)),
                modifier = Modifier
                    .weight(0.28f, fill = false)
                    .fillMaxWidth()
            ) {
                ScientificPanel(
                    state = state,
                    viewModel = viewModel,
                    columns = 5,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            StandardKeypad(
                state = state,
                viewModel = viewModel,
                modifier = Modifier
                    .weight(if (isScientificExpanded) 0.45f else 0.63f)
                    .fillMaxWidth()
            )
        }
    }
}

@Composable
private fun ScientificPanel(
    state: CalculatorUiState,
    viewModel: CalculatorViewModel,
    columns: Int,
    modifier: Modifier = Modifier
) {
    val shift = state.isSecondShift
    val haptics = state.hapticsEnabled
    val gap = 6.dp

    if (columns == 4) {
        // 4 columns x 6 rows for comfortable side-by-side landscape/foldable density
        Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(gap)) {
            Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                PrecisionKey("MC", { viewModel.memoryClear() }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.SCIENTIFIC, haptics, "Memory Clear", 13.sp)
                PrecisionKey("MR", { viewModel.memoryRecall() }, Modifier.weight(1f).fillMaxHeight(), if (state.hasMemory) KeyVariant.OPERATOR else KeyVariant.SCIENTIFIC, haptics, "Memory Recall", 13.sp)
                PrecisionKey("M+", { viewModel.memoryAdd(false) }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.SCIENTIFIC, haptics, "Memory Add", 13.sp)
                PrecisionKey("M-", { viewModel.memoryAdd(true) }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.SCIENTIFIC, haptics, "Memory Subtract", 13.sp)
            }
            Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                PrecisionKey("2nd", { viewModel.toggleSecondShift() }, Modifier.weight(1f).fillMaxHeight(), if (shift) KeyVariant.ACTIVE_TOGGLE else KeyVariant.SCIENTIFIC, haptics, "Second Functions", 14.sp)
                PrecisionKey(if (shift) "asin" else "sin", { viewModel.appendToken(if (shift) "asin(" else "sin(") }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.SCIENTIFIC, haptics, fontSize = 14.sp)
                PrecisionKey(if (shift) "acos" else "cos", { viewModel.appendToken(if (shift) "acos(" else "cos(") }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.SCIENTIFIC, haptics, fontSize = 14.sp)
                PrecisionKey(if (shift) "atan" else "tan", { viewModel.appendToken(if (shift) "atan(" else "tan(") }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.SCIENTIFIC, haptics, fontSize = 14.sp)
            }
            Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                PrecisionKey(if (shift) "x³" else "x²", { viewModel.appendToken(if (shift) "^3" else "^2") }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.SCIENTIFIC, haptics, fontSize = 14.sp)
                PrecisionKey(if (shift) "ⁿ√x" else "√", { viewModel.appendToken(if (shift) "ⁿ√" else "√(") }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.SCIENTIFIC, haptics, fontSize = 15.sp)
                PrecisionKey(if (shift) "10ˣ" else "log", { viewModel.appendToken(if (shift) "10^" else "log(") }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.SCIENTIFIC, haptics, fontSize = 14.sp)
                PrecisionKey(if (shift) "eˣ" else "ln", { viewModel.appendToken(if (shift) "e^" else "ln(") }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.SCIENTIFIC, haptics, fontSize = 14.sp)
            }
            Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                PrecisionKey("xʸ", { viewModel.appendToken("^") }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.SCIENTIFIC, haptics, "Power", 14.sp)
                PrecisionKey("n!", { viewModel.appendToken("!") }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.SCIENTIFIC, haptics, "Factorial", 14.sp)
                PrecisionKey("nPr", { viewModel.appendToken("nPr") }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.SCIENTIFIC, haptics, "Permutation", 13.sp)
                PrecisionKey("nCr", { viewModel.appendToken("nCr") }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.SCIENTIFIC, haptics, "Combination", 13.sp)
            }
            Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                PrecisionKey(if (shift) "|x|" else "1/x", { if (shift) viewModel.appendToken("abs(") else viewModel.applyReciprocal() }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.SCIENTIFIC, haptics, fontSize = 14.sp)
                PrecisionKey("π", { viewModel.appendToken("π") }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.SCIENTIFIC, haptics, "Pi", 15.sp)
                PrecisionKey("e", { viewModel.appendToken("e") }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.SCIENTIFIC, haptics, "Euler's constant", 15.sp)
                PrecisionKey("ANS", { viewModel.appendToken("ANS") }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.SCIENTIFIC, haptics, "Previous Answer", 13.sp)
            }
            Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                PrecisionKey("(", { viewModel.appendToken("(") }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.SCIENTIFIC, haptics, "Open parenthesis", 16.sp)
                PrecisionKey(")", { viewModel.appendToken(")") }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.SCIENTIFIC, haptics, "Close parenthesis", 16.sp)
                PrecisionKey(state.angleMode.name, { viewModel.toggleAngleMode() }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.OPERATOR, haptics, "Toggle DEG RAD", 13.sp)
                PrecisionKey("|x|", { viewModel.appendToken("abs(") }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.SCIENTIFIC, haptics, "Absolute value", 14.sp)
            }
        }
    } else {
        // 5 columns x 4 rows for compact portrait slide-out scientific drawer
        Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(gap)) {
            Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                PrecisionKey("MC", { viewModel.memoryClear() }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.SCIENTIFIC, haptics, "Memory Clear", 13.sp)
                PrecisionKey("MR", { viewModel.memoryRecall() }, Modifier.weight(1f).fillMaxHeight(), if (state.hasMemory) KeyVariant.OPERATOR else KeyVariant.SCIENTIFIC, haptics, "Memory Recall", 13.sp)
                PrecisionKey("M+", { viewModel.memoryAdd(false) }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.SCIENTIFIC, haptics, "Memory Add", 13.sp)
                PrecisionKey("M-", { viewModel.memoryAdd(true) }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.SCIENTIFIC, haptics, "Memory Subtract", 13.sp)
                PrecisionKey("ANS", { viewModel.appendToken("ANS") }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.SCIENTIFIC, haptics, "Previous Answer", 13.sp)
            }
            Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                PrecisionKey("2nd", { viewModel.toggleSecondShift() }, Modifier.weight(1f).fillMaxHeight(), if (shift) KeyVariant.ACTIVE_TOGGLE else KeyVariant.SCIENTIFIC, haptics, "Second Functions", 13.sp)
                PrecisionKey(if (shift) "asin" else "sin", { viewModel.appendToken(if (shift) "asin(" else "sin(") }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.SCIENTIFIC, haptics, fontSize = 13.sp)
                PrecisionKey(if (shift) "acos" else "cos", { viewModel.appendToken(if (shift) "acos(" else "cos(") }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.SCIENTIFIC, haptics, fontSize = 13.sp)
                PrecisionKey(if (shift) "atan" else "tan", { viewModel.appendToken(if (shift) "atan(" else "tan(") }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.SCIENTIFIC, haptics, fontSize = 13.sp)
                PrecisionKey(if (shift) "nPr" else "n!", { viewModel.appendToken(if (shift) "nPr" else "!") }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.SCIENTIFIC, haptics, fontSize = 13.sp)
            }
            Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                PrecisionKey(if (shift) "x³" else "x²", { viewModel.appendToken(if (shift) "^3" else "^2") }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.SCIENTIFIC, haptics, fontSize = 13.sp)
                PrecisionKey(if (shift) "ⁿ√x" else "√", { viewModel.appendToken(if (shift) "ⁿ√" else "√(") }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.SCIENTIFIC, haptics, fontSize = 14.sp)
                PrecisionKey(if (shift) "10ˣ" else "log", { viewModel.appendToken(if (shift) "10^" else "log(") }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.SCIENTIFIC, haptics, fontSize = 13.sp)
                PrecisionKey(if (shift) "eˣ" else "ln", { viewModel.appendToken(if (shift) "e^" else "ln(") }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.SCIENTIFIC, haptics, fontSize = 13.sp)
                PrecisionKey(if (shift) "nCr" else "xʸ", { viewModel.appendToken(if (shift) "nCr" else "^") }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.SCIENTIFIC, haptics, fontSize = 13.sp)
            }
            Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                PrecisionKey(if (shift) "|x|" else "1/x", { if (shift) viewModel.appendToken("abs(") else viewModel.applyReciprocal() }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.SCIENTIFIC, haptics, fontSize = 13.sp)
                PrecisionKey("π", { viewModel.appendToken("π") }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.SCIENTIFIC, haptics, "Pi", 15.sp)
                PrecisionKey("e", { viewModel.appendToken("e") }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.SCIENTIFIC, haptics, "Euler's constant", 15.sp)
                PrecisionKey("(", { viewModel.appendToken("(") }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.SCIENTIFIC, haptics, "Open parenthesis", 15.sp)
                PrecisionKey(")", { viewModel.appendToken(")") }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.SCIENTIFIC, haptics, "Close parenthesis", 15.sp)
            }
        }
    }
}

@Composable
private fun StandardKeypad(
    state: CalculatorUiState,
    viewModel: CalculatorViewModel,
    modifier: Modifier = Modifier
) {
    val gap = 8.dp
    val haptics = state.hapticsEnabled

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(gap)
    ) {
        Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            PrecisionKey("AC", { viewModel.clearAll() }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.UTILITY, haptics, "All Clear", 18.sp)
            PrecisionKey("⌫", { viewModel.backspace() }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.SCIENTIFIC, haptics, "Backspace", 20.sp)
            PrecisionKey("%", { viewModel.appendToken("%") }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.OPERATOR, haptics, "Percent", 20.sp)
            PrecisionKey("÷", { viewModel.appendToken("÷") }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.OPERATOR, haptics, "Divide", 22.sp)
        }
        Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            PrecisionKey("7", { viewModel.appendToken("7") }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.DIGIT, haptics, fontSize = 21.sp)
            PrecisionKey("8", { viewModel.appendToken("8") }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.DIGIT, haptics, fontSize = 21.sp)
            PrecisionKey("9", { viewModel.appendToken("9") }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.DIGIT, haptics, fontSize = 21.sp)
            PrecisionKey("×", { viewModel.appendToken("×") }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.OPERATOR, haptics, "Multiply", 22.sp)
        }
        Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            PrecisionKey("4", { viewModel.appendToken("4") }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.DIGIT, haptics, fontSize = 21.sp)
            PrecisionKey("5", { viewModel.appendToken("5") }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.DIGIT, haptics, fontSize = 21.sp)
            PrecisionKey("6", { viewModel.appendToken("6") }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.DIGIT, haptics, fontSize = 21.sp)
            PrecisionKey("−", { viewModel.appendToken("-") }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.OPERATOR, haptics, "Subtract", 22.sp)
        }
        Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            PrecisionKey("1", { viewModel.appendToken("1") }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.DIGIT, haptics, fontSize = 21.sp)
            PrecisionKey("2", { viewModel.appendToken("2") }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.DIGIT, haptics, fontSize = 21.sp)
            PrecisionKey("3", { viewModel.appendToken("3") }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.DIGIT, haptics, fontSize = 21.sp)
            PrecisionKey("+", { viewModel.appendToken("+") }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.OPERATOR, haptics, "Add", 22.sp)
        }
        Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            PrecisionKey("00", { viewModel.appendToken("00") }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.DIGIT, haptics, fontSize = 18.sp)
            PrecisionKey("0", { viewModel.appendToken("0") }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.DIGIT, haptics, fontSize = 21.sp)
            PrecisionKey(".", { viewModel.appendToken(".") }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.DIGIT, haptics, "Decimal point", 22.sp)
            PrecisionKey("=", { viewModel.evaluate() }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.PRIMARY_EQUALS, haptics, "Equals", 22.sp)
        }
    }
}
