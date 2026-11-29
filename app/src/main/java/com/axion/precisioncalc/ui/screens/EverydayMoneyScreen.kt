package com.axion.precisioncalc.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.axion.precisioncalc.domain.EverydayMoneyEngine
import com.axion.precisioncalc.domain.ExpenseItem
import com.axion.precisioncalc.ui.CalculatorUiState
import com.axion.precisioncalc.ui.CalculatorViewModel
import com.axion.precisioncalc.ui.EverydayMoneyTab
import com.axion.precisioncalc.ui.components.StartIoBanner
import com.axion.precisioncalc.ui.components.rememberAxionHapticTrigger
import com.axion.precisioncalc.ui.theme.LocalAxionPalette
import com.axion.precisioncalc.ui.theme.TabularPreviewStyle
import kotlinx.coroutines.delay

@Composable
fun EverydayMoneyScreen(
    state: CalculatorUiState,
    viewModel: CalculatorViewModel,
    isSplitPane: Boolean,
    hingeWidthDp: Dp,
    modifier: Modifier = Modifier
) {
    val palette = LocalAxionPalette.current
    val triggerHaptic = rememberAxionHapticTrigger(state.hapticsEnabled)
    val activeTab = state.everydayMoneyTab

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
            .padding(horizontal = if (isSplitPane) 16.dp else 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Top Tab Switcher: Bill, Discount & Tax vs Expense Scratchpad
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = palette.surfacePanel,
            border = BorderStroke(1.dp, palette.keyBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MoneyTabButton(
                    label = "Bill, Discount & Tax",
                    selected = activeTab == EverydayMoneyTab.BILL_TAX,
                    onClick = {
                        triggerHaptic()
                        viewModel.setEverydayMoneyTab(EverydayMoneyTab.BILL_TAX)
                    },
                    icon = {
                        Icon(
                            Icons.Default.Sell,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    modifier = Modifier.weight(1f)
                )
                MoneyTabButton(
                    label = "Expense Scratchpad",
                    selected = activeTab == EverydayMoneyTab.SCRATCHPAD,
                    onClick = {
                        triggerHaptic()
                        viewModel.setEverydayMoneyTab(EverydayMoneyTab.SCRATCHPAD)
                    },
                    icon = {
                        Icon(
                            Icons.Default.ReceiptLong,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            AnimatedContent(
                targetState = activeTab,
                transitionSpec = {
                    (fadeIn(tween(180)) + slideInHorizontally(tween(180)) { it / 24 }) togetherWith
                        (fadeOut(tween(150)) + slideOutHorizontally(tween(150)) { -it / 24 })
                },
                label = "everydayMoneyTabTransition"
            ) { targetTab ->
                when (targetTab) {
                    EverydayMoneyTab.BILL_TAX -> BillDiscountTaxSection(
                        state = state,
                        viewModel = viewModel,
                        isSplitPane = isSplitPane,
                        hingeWidthDp = hingeWidthDp
                    )
                    EverydayMoneyTab.SCRATCHPAD -> ExpenseScratchpadSection(
                        state = state,
                        viewModel = viewModel,
                        isSplitPane = isSplitPane,
                        hingeWidthDp = hingeWidthDp
                    )
                }
            }
        }

        StartIoBanner(modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun MoneyTabButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAxionPalette.current
    val containerColor by animateColorAsState(
        targetValue = if (selected) palette.keyOperatorSurface else palette.surfacePanel,
        animationSpec = tween(durationMillis = 180),
        label = "moneyTabContainer"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) palette.accentCyan else palette.textSecondary,
        animationSpec = tween(durationMillis = 180),
        label = "moneyTabContent"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) palette.accentCyan else palette.surfacePanel,
        animationSpec = tween(durationMillis = 180),
        label = "moneyTabBorder"
    )

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        contentColor = contentColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.padding(end = 6.dp)) { icon() }
            Text(
                text = label,
                color = contentColor,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun BillDiscountTaxSection(
    state: CalculatorUiState,
    viewModel: CalculatorViewModel,
    isSplitPane: Boolean,
    hingeWidthDp: Dp
) {
    val palette = LocalAxionPalette.current
    val triggerHaptic = rememberAxionHapticTrigger(state.hapticsEnabled)
    val baseInput = state.billBaseInput
    val discountInput = state.billDiscountInput
    val taxInput = state.billTaxInput
    val splitInput = state.billSplitInput

    val breakdown = remember(baseInput, discountInput, taxInput, splitInput) {
        EverydayMoneyEngine.calculateBill(baseInput, discountInput, taxInput, splitInput)
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = palette.accentCyan,
        unfocusedBorderColor = palette.keyBorder,
        focusedTextColor = palette.textPrimary,
        unfocusedTextColor = palette.textPrimary,
        focusedLabelColor = palette.accentCyan,
        unfocusedLabelColor = palette.textMuted,
        cursorColor = palette.accentCyan
    )

    val inputPanel: @Composable (Modifier) -> Unit = { mod ->
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = palette.surfacePanel,
            border = BorderStroke(1.dp, palette.keyBorder),
            modifier = mod
        ) {
            Column(
                modifier = Modifier
                    .padding(14.dp)
                    .let { if (isSplitPane) it.verticalScroll(rememberScrollState()) else it },
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = baseInput,
                    onValueChange = { viewModel.updateBillBaseInput(it) },
                    label = { Text("Base Amount") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = fieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = discountInput,
                        onValueChange = { viewModel.updateBillDiscountInput(it) },
                        label = { Text("Discount %") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = fieldColors,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = taxInput,
                        onValueChange = { viewModel.updateBillTaxInput(it) },
                        label = { Text("Tax / VAT %") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = fieldColors,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "DISCOUNT PRESETS",
                        color = palette.textMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        for (preset in EverydayMoneyEngine.discountPresets) {
                            val selected = discountInput.trim() == preset
                            PresetChip(
                                label = "$preset%",
                                selected = selected,
                                onClick = {
                                    triggerHaptic()
                                    viewModel.updateBillDiscountInput(preset)
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "TAX / VAT PRESETS",
                        color = palette.textMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        for (preset in EverydayMoneyEngine.taxPresets) {
                            val selected = taxInput.trim() == preset
                            PresetChip(
                                label = "$preset%",
                                selected = selected,
                                onClick = {
                                    triggerHaptic()
                                    viewModel.updateBillTaxInput(preset)
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = splitInput,
                    onValueChange = { viewModel.updateBillSplitInput(it) },
                    label = { Text("Split Between (People)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = fieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    val breakdownPanel: @Composable (Modifier) -> Unit = { mod ->
        Column(
            modifier = mod.let { if (isSplitPane) it.verticalScroll(rememberScrollState()) else it },
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = palette.surfacePanel,
                border = BorderStroke(1.dp, palette.keyBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "FINAL TOTAL",
                        color = palette.textMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.8.sp
                    )
                    Text(
                        text = breakdown.formattedFinalTotal,
                        style = TabularPreviewStyle.copy(
                            fontSize = 34.sp,
                            color = palette.accentCyan,
                            fontWeight = FontWeight.Bold
                        )
                    )

                    HorizontalDivider(color = palette.keyBorder)

                    BreakdownLineRow("Original Price", breakdown.formattedOriginalPrice, palette.textPrimary)
                    BreakdownLineRow("Discount Saved", "-${breakdown.formattedDiscountSaved}", palette.accentCyan)
                    BreakdownLineRow("Tax Added", "+${breakdown.formattedTaxAdded}", palette.textSecondary)

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = palette.keyDigitSurface,
                        border = BorderStroke(1.dp, palette.accentCyan.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Per-Person Share",
                                    color = palette.textPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = if (breakdown.splitCount == 1) "1 person" else "${breakdown.splitCount} people",
                                    color = palette.textMuted,
                                    fontSize = 11.sp
                                )
                            }
                            Text(
                                text = breakdown.formattedPerPersonShare,
                                style = TabularPreviewStyle.copy(
                                    fontSize = 20.sp,
                                    color = palette.accentCyan,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    if (isSplitPane) {
        Row(modifier = Modifier.fillMaxSize()) {
            inputPanel(
                Modifier
                    .weight(0.48f)
                    .fillMaxHeight()
            )
            Spacer(modifier = Modifier.width(maxOf(hingeWidthDp, 14.dp)))
            breakdownPanel(
                Modifier
                    .weight(0.52f)
                    .fillMaxHeight()
            )
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            inputPanel(Modifier.fillMaxWidth())
            breakdownPanel(Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun PresetChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAxionPalette.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (selected) palette.accentCyan.copy(alpha = 0.16f) else palette.keyDigitSurface,
        border = BorderStroke(1.dp, if (selected) palette.accentCyan else palette.keyBorder),
        modifier = modifier
    ) {
        Text(
            text = label,
            color = if (selected) palette.accentCyan else palette.textSecondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(vertical = 8.dp)
        )
    }
}

@Composable
private fun BreakdownLineRow(
    label: String,
    value: String,
    valueColor: Color
) {
    val palette = LocalAxionPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, color = palette.textSecondary, fontSize = 14.sp)
        Text(
            text = value,
            style = TabularPreviewStyle.copy(
                fontSize = 16.sp,
                color = valueColor,
                fontWeight = FontWeight.SemiBold
            )
        )
    }
}

@Composable
private fun ExpenseScratchpadSection(
    state: CalculatorUiState,
    viewModel: CalculatorViewModel,
    isSplitPane: Boolean,
    hingeWidthDp: Dp
) {
    val palette = LocalAxionPalette.current
    val clipboard = LocalClipboardManager.current
    val triggerHaptic = rememberAxionHapticTrigger(state.hapticsEnabled)
    var copiedFeedback by remember { mutableStateOf(false) }

    LaunchedEffect(copiedFeedback) {
        if (copiedFeedback) {
            delay(1800)
            copiedFeedback = false
        }
    }

    val summaryPanel: @Composable (Modifier) -> Unit = { mod ->
        Column(modifier = mod, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = palette.surfacePanel,
                border = BorderStroke(1.dp, palette.keyBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "GRAND TOTAL",
                            color = palette.textMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.8.sp
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = palette.keyDigitSurface,
                            border = BorderStroke(1.dp, palette.keyBorder)
                        ) {
                            val count = state.expenseSummary.itemCount
                            Text(
                                text = if (count == 1) "1 item" else "$count items",
                                color = palette.textSecondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = state.expenseSummary.formattedGrandTotal,
                        style = TabularPreviewStyle.copy(
                            fontSize = 34.sp,
                            color = palette.accentCyan,
                            fontWeight = FontWeight.Bold
                        )
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Surface(
                        onClick = {
                            triggerHaptic()
                            val text = EverydayMoneyEngine.formatExpenseSummary(state.expenseItems)
                            clipboard.setText(AnnotatedString(text))
                            copiedFeedback = true
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = palette.keyDigitSurface,
                        border = BorderStroke(1.dp, palette.accentCyan.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 12.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                if (copiedFeedback) Icons.Default.Check else Icons.Default.ContentCopy,
                                contentDescription = "Copy expense summary",
                                tint = palette.accentCyan,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (copiedFeedback) "Copied Summary" else "Copy Summary",
                                color = palette.accentCyan,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = {
                        triggerHaptic()
                        viewModel.addExpenseItem()
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = palette.keyOperatorSurface,
                    border = BorderStroke(1.dp, palette.accentCyan),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 11.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = "Add item",
                            tint = palette.accentCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Add Item",
                            color = palette.accentCyan,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                if (state.expenseItems.isNotEmpty()) {
                    Surface(
                        onClick = {
                            triggerHaptic()
                            viewModel.clearExpenseItems()
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = palette.keyDigitSurface,
                        border = BorderStroke(1.dp, palette.keyBorder)
                    ) {
                        Text(
                            text = "Clear",
                            color = palette.errorText,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp)
                        )
                    }
                }
            }
        }
    }

    val listPanel: @Composable (Modifier) -> Unit = { mod ->
        LazyColumn(
            modifier = mod,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 12.dp)
        ) {
            if (state.expenseItems.isEmpty()) {
                item(key = "empty_expenses") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = palette.surfacePanel,
                        border = BorderStroke(1.dp, palette.keyBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem()
                    ) {
                        Text(
                            text = "No expense items yet. Tap \"Add Item\" to start tracking.",
                            color = palette.textMuted,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(24.dp)
                        )
                    }
                }
            } else {
                items(state.expenseItems, key = { it.id }) { item ->
                    ExpenseRowCard(
                        item = item,
                        onUpdate = { label, amount ->
                            viewModel.updateExpenseItem(item.id, label, amount)
                        },
                        onDelete = { viewModel.deleteExpenseItem(item.id) },
                        modifier = Modifier.animateItem()
                    )
                }
            }
        }
    }

    if (isSplitPane) {
        Row(modifier = Modifier.fillMaxSize()) {
            summaryPanel(
                Modifier
                    .weight(0.42f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState())
            )
            Spacer(modifier = Modifier.width(maxOf(hingeWidthDp, 14.dp)))
            listPanel(
                Modifier
                    .weight(0.58f)
                    .fillMaxHeight()
            )
        }
    } else {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            summaryPanel(Modifier.fillMaxWidth())
            listPanel(Modifier.weight(1f).fillMaxWidth())
        }
    }
}

@Composable
private fun ExpenseRowCard(
    item: ExpenseItem,
    onUpdate: (String, String) -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAxionPalette.current
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = palette.accentCyan,
        unfocusedBorderColor = palette.keyBorder,
        focusedTextColor = palette.textPrimary,
        unfocusedTextColor = palette.textPrimary,
        focusedLabelColor = palette.accentCyan,
        unfocusedLabelColor = palette.textMuted,
        cursorColor = palette.accentCyan
    )

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = palette.surfacePanel,
        border = BorderStroke(1.dp, palette.keyBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = item.label,
                onValueChange = { onUpdate(it, item.amount) },
                label = { Text("Item", fontSize = 11.sp) },
                singleLine = true,
                colors = fieldColors,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1.35f)
            )
            OutlinedTextField(
                value = item.amount,
                onValueChange = { onUpdate(item.label, it) },
                label = { Text("Amount", fontSize = 11.sp) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                colors = fieldColors,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(0.95f)
            )
            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(38.dp)
            ) {
                Icon(
                    Icons.Default.DeleteOutline,
                    contentDescription = "Delete expense item",
                    tint = palette.errorText
                )
            }
        }
    }
}
