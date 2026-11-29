package com.axion.precisioncalc.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.axion.precisioncalc.R
import com.axion.precisioncalc.domain.ScientificEngine
import com.axion.precisioncalc.domain.UnitCategoryId
import com.axion.precisioncalc.domain.UnitConverterEngine
import com.axion.precisioncalc.domain.UnitDef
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
fun UnitConverterScreen(
    state: CalculatorUiState,
    viewModel: CalculatorViewModel,
    isSplitPane: Boolean,
    hingeWidthDp: Dp,
    modifier: Modifier = Modifier
) {
    val palette = LocalAxionPalette.current
    val clipboard = LocalClipboardManager.current
    val triggerHaptic = rememberAxionHapticTrigger(state.hapticsEnabled)
    val units = UnitConverterEngine.unitsByCategory[state.unitCategory].orEmpty()
    val baseUnit = units.find { it.id == state.unitFromId } ?: units.firstOrNull()
    val allConvertedRows = remember(state.unitInput, state.unitCategory, state.unitFromId) {
        UnitConverterEngine.convertAll(
            valueStr = state.unitInput,
            category = state.unitCategory,
            baseUnitId = baseUnit?.id ?: ""
        )
    }

    var showBasePicker by remember { mutableStateOf(false) }
    var copiedUnitId by remember { mutableStateOf<String?>(null) }
    val categoryListState = rememberLazyListState()

    LaunchedEffect(copiedUnitId) {
        if (copiedUnitId != null) {
            delay(1500)
            copiedUnitId = null
        }
    }

    val appendDigit: (String) -> Unit = { d ->
        val curr = state.unitInput
        val next = when {
            d == "." && curr.contains(".") -> curr
            curr == "0" && d != "." -> d
            else -> curr + d
        }
        viewModel.updateUnitInput(next)
    }

    val backspaceDigit: () -> Unit = {
        val next = state.unitInput.dropLast(1).ifEmpty { "0" }
        viewModel.updateUnitInput(next)
    }

    val converterContent: @Composable (Modifier) -> Unit = { mod ->
        val cardHorizontalPadding = if (isSplitPane) 0.dp else 12.dp
        Column(
            modifier = mod,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Category selector chips
            LazyRow(
                state = categoryListState,
                contentPadding = PaddingValues(horizontal = if (isSplitPane) 4.dp else 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(UnitCategoryId.entries, key = { it.name }) { cat ->
                    val selected = cat == state.unitCategory
                    Surface(
                        onClick = {
                            triggerHaptic()
                            viewModel.selectUnitCategory(cat)
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) palette.accentCyan.copy(alpha = 0.16f) else palette.keyDigitSurface,
                        border = BorderStroke(1.dp, if (selected) palette.accentCyan else palette.keyBorder)
                    ) {
                        Text(
                            text = cat.label,
                            color = if (selected) palette.accentCyan else palette.textSecondary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            // Base Unit + Value Input Card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = palette.surfacePanel,
                border = BorderStroke(1.dp, palette.accentCyan.copy(alpha = 0.4f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = cardHorizontalPadding)
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                triggerHaptic()
                                showBasePicker = true
                            },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "BASE UNIT",
                                color = palette.textMuted,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.7.sp
                            )
                            Text(
                                text = "${baseUnit?.name ?: ""} (${baseUnit?.symbol ?: ""})",
                                color = palette.textSecondary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Icon(Icons.Default.ExpandMore, contentDescription = "Pick base unit", tint = palette.accentCyan)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Text(
                            text = ScientificEngine.formatNumberForDisplay(state.unitInput),
                            style = TabularPreviewStyle.copy(fontSize = 26.sp, color = palette.textPrimary),
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = baseUnit?.symbol ?: "",
                            color = palette.accentCyan,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // All Converted Units Live List
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = cardHorizontalPadding),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(allConvertedRows, key = { it.unit.id }) { row ->
                    val isCopied = copiedUnitId == row.unit.id
                    Surface(
                        onClick = {
                            triggerHaptic()
                            viewModel.setUnitFrom(row.unit.id)
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = if (row.isBaseUnit) palette.keyOperatorSurface else palette.surfacePanel,
                        border = BorderStroke(
                            1.dp,
                            if (row.isBaseUnit) palette.accentCyan.copy(alpha = 0.6f) else palette.keyBorder
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "${row.unit.name} (${row.unit.symbol})",
                                        color = palette.textMuted,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                    if (row.isBaseUnit) {
                                        Text(
                                            text = "BASE",
                                            color = palette.accentCyan,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = row.formattedValue,
                                    style = TabularPreviewStyle.copy(
                                        fontSize = 18.sp,
                                        color = if (row.isBaseUnit) palette.accentCyan else palette.textPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }

                            Surface(
                                onClick = {
                                    triggerHaptic()
                                    clipboard.setText(AnnotatedString(row.formattedValue))
                                    copiedUnitId = row.unit.id
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = palette.keyDigitSurface,
                                border = BorderStroke(1.dp, palette.keyBorder)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isCopied) Icons.Default.Check else Icons.Default.ContentCopy,
                                        contentDescription = "Copy ${row.unit.name}",
                                        tint = palette.accentCyan,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = if (isCopied) stringResource(R.string.copied_feedback) else "Copy",
                                        color = palette.textSecondary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Full-width, edge-to-edge 4-column numeric keypad matching CalculatorScreen
    val keypadContent: @Composable (Modifier) -> Unit = { mod ->
        val haptics = state.hapticsEnabled
        Column(
            modifier = mod,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PrecisionKey("7", { appendDigit("7") }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.DIGIT, haptics, fontSize = 20.sp)
                PrecisionKey("8", { appendDigit("8") }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.DIGIT, haptics, fontSize = 20.sp)
                PrecisionKey("9", { appendDigit("9") }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.DIGIT, haptics, fontSize = 20.sp)
                PrecisionKey("⌫", backspaceDigit, Modifier.weight(1f).fillMaxHeight(), KeyVariant.OPERATOR, haptics, "Backspace", 20.sp)
            }
            Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PrecisionKey("4", { appendDigit("4") }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.DIGIT, haptics, fontSize = 20.sp)
                PrecisionKey("5", { appendDigit("5") }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.DIGIT, haptics, fontSize = 20.sp)
                PrecisionKey("6", { appendDigit("6") }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.DIGIT, haptics, fontSize = 20.sp)
                PrecisionKey("AC", { viewModel.updateUnitInput("0") }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.UTILITY, haptics, "Clear", 18.sp)
            }
            Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PrecisionKey("1", { appendDigit("1") }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.DIGIT, haptics, fontSize = 20.sp)
                PrecisionKey("2", { appendDigit("2") }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.DIGIT, haptics, fontSize = 20.sp)
                PrecisionKey("3", { appendDigit("3") }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.DIGIT, haptics, fontSize = 20.sp)
                if (state.unitCategory == UnitCategoryId.TEMPERATURE) {
                    PrecisionKey("±", {
                        val curr = state.unitInput
                        viewModel.updateUnitInput(if (curr.startsWith("-")) curr.drop(1) else "-$curr")
                    }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.SCIENTIFIC, haptics, "Negate", 20.sp)
                } else {
                    PrecisionKey("00", { appendDigit("00") }, Modifier.weight(1f).fillMaxHeight(), KeyVariant.DIGIT, haptics, fontSize = 18.sp)
                }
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
            .padding(vertical = 8.dp)
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown) {
                    when (event.key) {
                        Key.Zero -> { appendDigit("0"); true }
                        Key.One -> { appendDigit("1"); true }
                        Key.Two -> { appendDigit("2"); true }
                        Key.Three -> { appendDigit("3"); true }
                        Key.Four -> { appendDigit("4"); true }
                        Key.Five -> { appendDigit("5"); true }
                        Key.Six -> { appendDigit("6"); true }
                        Key.Seven -> { appendDigit("7"); true }
                        Key.Eight -> { appendDigit("8"); true }
                        Key.Nine -> { appendDigit("9"); true }
                        Key.Period -> { appendDigit("."); true }
                        Key.Backspace -> { backspaceDigit(); true }
                        else -> false
                    }
                } else false
            }
    ) {
        if (isSplitPane) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    converterContent(
                        Modifier
                            .weight(0.48f)
                            .fillMaxHeight()
                    )
                    Spacer(modifier = Modifier.width(maxOf(hingeWidthDp, 14.dp)))
                    keypadContent(Modifier.weight(0.52f).fillMaxHeight())
                }
                StartIoBanner(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp))
            }
        } else {
            val keypadHeight = (maxHeight * 0.36f).coerceIn(196.dp, 240.dp)
            Column(modifier = Modifier.fillMaxSize()) {
                converterContent(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                keypadContent(
                    Modifier
                        .height(keypadHeight)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                )
                StartIoBanner(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 2.dp))
            }
        }
    }

    if (showBasePicker) {
        SearchableUnitDialog(
            units = units,
            onDismiss = { showBasePicker = false },
            onSelect = { selected ->
                viewModel.setUnitFrom(selected.id)
                showBasePicker = false
            }
        )
    }
}

@Composable
private fun SearchableUnitDialog(
    units: List<UnitDef>,
    onDismiss: () -> Unit,
    onSelect: (UnitDef) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(query, units) {
        if (query.isBlank()) units
        else units.filter {
            it.name.contains(query, ignoreCase = true) ||
                it.symbol.contains(query, ignoreCase = true)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Select Base Unit") },
        text = {
            Column {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(stringResource(R.string.search_units_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                LazyColumn(modifier = Modifier.height(260.dp)) {
                    items(filtered, key = { it.id }) { unit ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(unit) }
                                .padding(vertical = 12.dp, horizontal = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(unit.name, fontWeight = FontWeight.Medium)
                            Text(unit.symbol, fontWeight = FontWeight.SemiBold)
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
