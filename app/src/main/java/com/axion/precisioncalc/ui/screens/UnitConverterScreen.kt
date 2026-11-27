package com.axion.precisioncalc.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.SwapVert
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
    val units = UnitConverterEngine.unitsByCategory[state.unitCategory].orEmpty()
    val fromUnit = units.find { it.id == state.unitFromId } ?: units.firstOrNull()
    val toUnit = units.find { it.id == state.unitToId } ?: units.lastOrNull()

    var pickerTarget by remember { mutableStateOf<String?>(null) }
    var showCopied by remember { mutableStateOf(false) }
    val categoryListState = rememberLazyListState()

    LaunchedEffect(showCopied) {
        if (showCopied) {
            delay(1500)
            showCopied = false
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
            // Category LazyRow with 16.dp start/end padding so Length is never clipped
            LazyRow(
                state = categoryListState,
                contentPadding = PaddingValues(horizontal = if (isSplitPane) 4.dp else 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(UnitCategoryId.entries, key = { it.name }) { cat ->
                    val selected = cat == state.unitCategory
                    Surface(
                        onClick = { viewModel.selectUnitCategory(cat) },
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

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = cardHorizontalPadding),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = palette.surfacePanel,
                    border = BorderStroke(1.dp, palette.keyBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { pickerTarget = "FROM" },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${fromUnit?.name ?: ""} (${fromUnit?.symbol ?: ""})",
                                color = palette.textSecondary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Icon(Icons.Default.ExpandMore, contentDescription = null, tint = palette.accentCyan)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = ScientificEngine.formatNumberForDisplay(state.unitInput),
                            style = TabularPreviewStyle.copy(fontSize = 26.sp, color = palette.textPrimary)
                        )
                    }
                }

                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Surface(
                        onClick = { viewModel.swapUnits() },
                        shape = RoundedCornerShape(14.dp),
                        color = palette.keyOperatorSurface,
                        border = BorderStroke(1.dp, palette.keyOperatorBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Default.SwapVert,
                                contentDescription = stringResource(R.string.cd_swap_units),
                                tint = palette.accentCyan,
                                modifier = Modifier.size(16.dp)
                            )
                            Text("Swap", color = palette.accentCyan, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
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
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { pickerTarget = "TO" },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${toUnit?.name ?: ""} (${toUnit?.symbol ?: ""})",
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
                                text = ScientificEngine.formatNumberForDisplay(state.unitOutput),
                                style = TabularPreviewStyle.copy(fontSize = 26.sp, color = palette.accentCyan),
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                onClick = {
                                    clipboard.setText(AnnotatedString(state.unitOutput))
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
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp)
            ) {
                converterContent(
                    Modifier
                        .weight(0.46f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                )
                Spacer(modifier = Modifier.width(maxOf(hingeWidthDp, 14.dp)))
                keypadContent(Modifier.weight(0.54f).fillMaxHeight())
            }
        } else {
            val maxTopHeight = maxHeight * 0.54f
            Column(modifier = Modifier.fillMaxSize()) {
                converterContent(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(max = maxTopHeight)
                        .verticalScroll(rememberScrollState())
                )
                Spacer(modifier = Modifier.height(10.dp))
                keypadContent(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                )
            }
        }
    }

    if (pickerTarget != null) {
        SearchableUnitDialog(
            units = units,
            onDismiss = { pickerTarget = null },
            onSelect = { selected ->
                if (pickerTarget == "FROM") viewModel.setUnitFrom(selected.id)
                else viewModel.setUnitTo(selected.id)
                pickerTarget = null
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
        title = { Text("Select Unit") },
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
