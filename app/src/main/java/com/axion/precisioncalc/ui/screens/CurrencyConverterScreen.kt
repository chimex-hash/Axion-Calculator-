package com.axion.precisioncalc.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.axion.precisioncalc.R
import com.axion.precisioncalc.domain.CurrencyEngine
import com.axion.precisioncalc.domain.CurrencyInfo
import com.axion.precisioncalc.domain.ScientificEngine
import com.axion.precisioncalc.ui.CalculatorUiState
import com.axion.precisioncalc.ui.CalculatorViewModel
import com.axion.precisioncalc.ui.components.KeyVariant
import com.axion.precisioncalc.ui.components.PrecisionKey
import com.axion.precisioncalc.ui.components.StartIoBanner
import com.axion.precisioncalc.ui.components.rememberAxionHapticTrigger
import com.axion.precisioncalc.ui.theme.LocalAxionPalette
import com.axion.precisioncalc.ui.theme.TabularPreviewStyle
import kotlinx.coroutines.delay

@Composable
fun CurrencyConverterScreen(
    state: CalculatorUiState,
    viewModel: CalculatorViewModel,
    isSplitPane: Boolean,
    hingeWidthDp: Dp,
    modifier: Modifier = Modifier
) {
    val palette = LocalAxionPalette.current
    val clipboard = LocalClipboardManager.current
    val triggerHaptic = rememberAxionHapticTrigger(state.hapticsEnabled)
    val fromInfo = CurrencyEngine.currencies.find { it.code == state.currencyFrom }
    val toInfo = CurrencyEngine.currencies.find { it.code == state.currencyTo }
    var pickerTarget by remember { mutableStateOf<String?>(null) }
    var showCopied by remember { mutableStateOf(false) }

    LaunchedEffect(showCopied) {
        if (showCopied) {
            delay(1500)
            showCopied = false
        }
    }

    val appendDigit: (String) -> Unit = { d ->
        val curr = state.currencyInput
        val next = when {
            d == "." && curr.contains(".") -> curr
            curr == "0" && d != "." -> d
            else -> curr + d
        }
        viewModel.updateCurrencyInput(next)
    }

    val leftColumn: @Composable (Modifier) -> Unit = { mod ->
        Column(modifier = mod, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.currency_last_updated, state.ratesUpdatedAt),
                        color = palette.textMuted,
                        fontSize = 12.sp
                    )
                    Text(
                        text = if (state.currencyRefreshError != null) {
                            state.currencyRefreshError
                        } else if (state.isLiveRates) {
                            "Live rates cached offline"
                        } else {
                            stringResource(R.string.currency_offline_badge)
                        },
                        color = if (state.currencyRefreshError != null) palette.errorText else palette.textMuted,
                        fontSize = 11.sp
                    )
                }
                Surface(
                    onClick = {
                        triggerHaptic()
                        if (!state.isRefreshingRates) viewModel.refreshCurrencyRates()
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = palette.keyDigitSurface,
                    border = BorderStroke(1.dp, palette.keyBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (state.isRefreshingRates) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = palette.accentCyan,
                                modifier = Modifier.size(14.dp)
                            )
                        } else {
                            Icon(
                                Icons.Default.Refresh,
                                contentDescription = stringResource(R.string.cd_refresh_rates),
                                tint = palette.accentCyan,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        Text(
                            text = "Refresh Rates",
                            color = palette.accentCyan,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = palette.surfacePanel,
                border = BorderStroke(1.dp, palette.keyBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { pickerTarget = "FROM" },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${fromInfo?.code ?: state.currencyFrom} · ${fromInfo?.name ?: ""}",
                            color = palette.textSecondary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Icon(Icons.Default.ExpandMore, contentDescription = null, tint = palette.accentCyan)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${fromInfo?.symbol ?: ""} ${ScientificEngine.formatNumberForDisplay(state.currencyInput)}",
                        style = TabularPreviewStyle.copy(fontSize = 25.sp, color = palette.textPrimary)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "1 ${state.currencyFrom} = ${ScientificEngine.formatNumberForDisplay(state.currencyEffectiveRate)} ${state.currencyTo}",
                    color = palette.textMuted,
                    fontSize = 12.sp
                )
                Surface(
                    onClick = {
                        triggerHaptic()
                        viewModel.swapCurrencies()
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = palette.keyOperatorSurface,
                    border = BorderStroke(1.dp, palette.keyOperatorBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.SwapVert,
                            contentDescription = "Swap currencies",
                            tint = palette.accentCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Swap", color = palette.accentCyan, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = palette.surfacePanel,
                border = BorderStroke(1.dp, palette.keyBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { pickerTarget = "TO" },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${toInfo?.code ?: state.currencyTo} · ${toInfo?.name ?: ""}",
                            color = palette.textSecondary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Icon(Icons.Default.ExpandMore, contentDescription = null, tint = palette.accentCyan)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${toInfo?.symbol ?: ""} ${ScientificEngine.formatNumberForDisplay(state.currencyOutput)}",
                            style = TabularPreviewStyle.copy(fontSize = 25.sp, color = palette.accentCyan),
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            onClick = {
                                triggerHaptic()
                                clipboard.setText(AnnotatedString(state.currencyOutput))
                                showCopied = true
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = palette.keyDigitSurface,
                            border = BorderStroke(1.dp, palette.keyBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (showCopied) Icons.Default.Check else Icons.Default.ContentCopy,
                                    contentDescription = stringResource(R.string.cd_copy_result),
                                    tint = palette.accentCyan,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = if (showCopied) stringResource(R.string.copied_feedback) else "Copy",
                                    color = palette.textSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = palette.keyDigitSurface,
                border = BorderStroke(1.dp, palette.keyBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            stringResource(R.string.currency_custom_rate),
                            color = palette.textPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Switch(
                            checked = state.customRateEnabled,
                            onCheckedChange = { viewModel.toggleCustomRate(it) }
                        )
                    }
                    if (state.customRateEnabled) {
                        OutlinedTextField(
                            value = state.customRateInput,
                            onValueChange = { viewModel.updateCustomRateInput(it) },
                            label = { Text("1 ${state.currencyFrom} in ${state.currencyTo}") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }

    // Full-width, edge-to-edge 4-column numeric keypad matching CalculatorScreen
    val rightKeypad: @Composable (Modifier) -> Unit = { mod ->
        val haptics = state.hapticsEnabled
        Column(
            modifier = mod,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PrecisionKey("7", { appendDigit("7") }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.DIGIT, haptics, fontSize = 20.sp)
                PrecisionKey("8", { appendDigit("8") }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.DIGIT, haptics, fontSize = 20.sp)
                PrecisionKey("9", { appendDigit("9") }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.DIGIT, haptics, fontSize = 20.sp)
                PrecisionKey("⌫", {
                    val next = state.currencyInput.dropLast(1).ifEmpty { "0" }
                    viewModel.updateCurrencyInput(next)
                }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.OPERATOR, haptics, "Backspace", 20.sp)
            }
            Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PrecisionKey("4", { appendDigit("4") }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.DIGIT, haptics, fontSize = 20.sp)
                PrecisionKey("5", { appendDigit("5") }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.DIGIT, haptics, fontSize = 20.sp)
                PrecisionKey("6", { appendDigit("6") }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.DIGIT, haptics, fontSize = 20.sp)
                PrecisionKey("AC", { viewModel.updateCurrencyInput("0") }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.UTILITY, haptics, "Clear", 18.sp)
            }
            Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PrecisionKey("1", { appendDigit("1") }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.DIGIT, haptics, fontSize = 20.sp)
                PrecisionKey("2", { appendDigit("2") }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.DIGIT, haptics, fontSize = 20.sp)
                PrecisionKey("3", { appendDigit("3") }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.DIGIT, haptics, fontSize = 20.sp)
                PrecisionKey("00", { appendDigit("00") }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.DIGIT, haptics, fontSize = 18.sp)
            }
            Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PrecisionKey("0", { appendDigit("0") }, Modifier.weight(2f).fillMaxHeight(), KeyVariant.DIGIT, haptics, fontSize = 20.sp)
                PrecisionKey(".", { appendDigit(".") }, Modifier.weight(2f).fillMaxHeight(), KeyVariant.DIGIT, haptics, "Decimal", 20.sp)
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
            .padding(
                horizontal = if (isSplitPane) 16.dp else 12.dp,
                vertical = 8.dp
            )
    ) {
        if (isSplitPane) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    leftColumn(
                        Modifier
                            .weight(0.46f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                    )
                    Spacer(modifier = Modifier.width(maxOf(hingeWidthDp, 14.dp)))
                    rightKeypad(Modifier.weight(0.54f).fillMaxHeight())
                }
                StartIoBanner(modifier = Modifier.fillMaxWidth().padding(top = 4.dp))
            }
        } else {
            val maxTopHeight = maxHeight * 0.56f
            Column(modifier = Modifier.fillMaxSize()) {
                leftColumn(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(max = maxTopHeight)
                        .verticalScroll(rememberScrollState())
                )
                Spacer(modifier = Modifier.height(10.dp))
                rightKeypad(Modifier.weight(1f).fillMaxWidth())
                StartIoBanner(modifier = Modifier.fillMaxWidth().padding(top = 4.dp))
            }
        }
    }

    if (pickerTarget != null) {
        SearchableCurrencyDialog(
            currencies = CurrencyEngine.currencies,
            onDismiss = { pickerTarget = null },
            onSelect = { info ->
                if (pickerTarget == "FROM") viewModel.setCurrencyFrom(info.code)
                else viewModel.setCurrencyTo(info.code)
                pickerTarget = null
            }
        )
    }
}

@Composable
private fun SearchableCurrencyDialog(
    currencies: List<CurrencyInfo>,
    onDismiss: () -> Unit,
    onSelect: (CurrencyInfo) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(query, currencies) {
        if (query.isBlank()) currencies
        else currencies.filter {
            it.code.contains(query, ignoreCase = true) ||
                it.name.contains(query, ignoreCase = true) ||
                it.symbol.contains(query, ignoreCase = true)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Select Currency") },
        text = {
            Column {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(stringResource(R.string.search_currency_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                LazyColumn(modifier = Modifier.height(260.dp)) {
                    items(filtered, key = { it.code }) { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(item) }
                                .padding(vertical = 12.dp, horizontal = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("${item.code} — ${item.name}", fontWeight = FontWeight.Medium)
                            Text(item.symbol, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
