package com.axion.precisioncalc.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.axion.precisioncalc.data.CurrencyRepository
import com.axion.precisioncalc.data.HistoryEntry
import com.axion.precisioncalc.data.PreferencesRepository
import com.axion.precisioncalc.domain.AngleMode
import com.axion.precisioncalc.domain.CourseEntry
import com.axion.precisioncalc.domain.CurrencyEngine
import com.axion.precisioncalc.domain.EvalResult
import com.axion.precisioncalc.domain.EverydayMoneyEngine
import com.axion.precisioncalc.domain.ExpenseItem
import com.axion.precisioncalc.domain.ExpenseSummary
import com.axion.precisioncalc.domain.GpaScale
import com.axion.precisioncalc.domain.GpaSummary
import com.axion.precisioncalc.domain.ScientificEngine
import com.axion.precisioncalc.domain.StudentHubEngine
import com.axion.precisioncalc.domain.UnitCategoryId
import com.axion.precisioncalc.domain.UnitConverterEngine
import com.axion.precisioncalc.widget.AxionQuickWidgetProvider
import com.axion.precisioncalc.widget.WidgetPromptHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.util.UUID

enum class AppMode {
    CALCULATOR, STUDENT_HUB, EVERYDAY_MONEY, UNIT_CONVERTER, CURRENCY_CONVERTER
}

enum class EverydayMoneyTab {
    BILL_TAX, SCRATCHPAD
}

data class CalculatorUiState(
    val mode: AppMode = AppMode.CALCULATOR,
    val hasHydratedPreferences: Boolean = false,
    val onboardingCompleted: Boolean = false,
    val isDarkTheme: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val defaultAngleMode: AngleMode = AngleMode.DEG,
    val angleMode: AngleMode = AngleMode.DEG,
    val isSecondShift: Boolean = false,
    val expression: String = "",
    val cursorPosition: Int = 0,
    val previousExpression: String? = null,
    val livePreview: String? = null,
    val errorMessage: String? = null,
    val ansValue: String = "0",
    val memoryValue: String = "0",
    val hasMemory: Boolean = false,
    val justEvaluated: Boolean = false,
    val history: List<HistoryEntry> = emptyList(),
    // Unit Converter
    val unitCategory: UnitCategoryId = UnitCategoryId.LENGTH,
    val unitFromId: String = "km",
    val unitToId: String = "mi",
    val unitInput: String = "1",
    val unitOutput: String = "0.621371192237",
    // Currency Converter
    val currencyFrom: String = "USD",
    val currencyTo: String = "NGN",
    val currencyInput: String = "100",
    val currencyOutput: String = "162050",
    val currencyEffectiveRate: String = "1620.5",
    val cachedRates: Map<String, Double> = emptyMap(),
    val ratesUpdatedAt: String = "Offline baseline",
    val isLiveRates: Boolean = false,
    val isRefreshingRates: Boolean = false,
    val currencyRefreshError: String? = null,
    val customRateEnabled: Boolean = false,
    val customRateInput: String = "1650",
    // Student Hub (CGPA)
    val gpaScale: GpaScale = GpaScale.FIVE_POINT,
    val gpaCourses: List<CourseEntry> = StudentHubEngine.defaultStarterCourses(),
    val gpaSummary: GpaSummary = StudentHubEngine.calculateGpa(
        StudentHubEngine.defaultStarterCourses(),
        GpaScale.FIVE_POINT
    ),
    // Everyday Money
    val everydayMoneyTab: EverydayMoneyTab = EverydayMoneyTab.BILL_TAX,
    val billBaseInput: String = "10000",
    val billDiscountInput: String = "15",
    val billTaxInput: String = "7.5",
    val billSplitInput: String = "1",
    val expenseItems: List<ExpenseItem> = EverydayMoneyEngine.defaultStarterExpenses(),
    val expenseSummary: ExpenseSummary = EverydayMoneyEngine.summarizeExpenses(
        EverydayMoneyEngine.defaultStarterExpenses()
    )
)

class CalculatorViewModel(application: Application) : AndroidViewModel(application) {
    private val prefsRepo by lazy(LazyThreadSafetyMode.NONE) { PreferencesRepository(application) }
    private val currencyRepo by lazy(LazyThreadSafetyMode.NONE) { CurrencyRepository(prefsRepo) }

    private val _uiState = MutableStateFlow(CalculatorUiState())
    val uiState: StateFlow<CalculatorUiState> = _uiState.asStateFlow()

    private var hydrationStarted = false
    private var initializedFromPrefs = false
    private var currencyRefreshTriggered = false

    fun startAsyncHydration() {
        if (hydrationStarted) return
        hydrationStarted = true
        viewModelScope.launch {
            prefsRepo.preferencesFlow.collect { prefs ->
                _uiState.update { curr ->
                    val firstLoad = !initializedFromPrefs
                    val activeAngle = if (firstLoad) prefs.defaultAngleMode else curr.angleMode
                    val activeFrom = if (firstLoad) prefs.currencyFrom else curr.currencyFrom
                    val activeTo = if (firstLoad) prefs.currencyTo else curr.currencyTo
                    val activeExpr = if (firstLoad) prefs.activeExpression else curr.expression
                    val activeCursor = if (firstLoad) prefs.activeCursor else curr.cursorPosition
                    initializedFromPrefs = true
                    curr.copy(
                        hasHydratedPreferences = true,
                        onboardingCompleted = prefs.onboardingCompleted,
                        isDarkTheme = prefs.isDarkTheme,
                        hapticsEnabled = prefs.hapticsEnabled,
                        defaultAngleMode = prefs.defaultAngleMode,
                        angleMode = activeAngle,
                        memoryValue = prefs.memoryValue,
                        hasMemory = prefs.hasMemory,
                        history = prefs.history,
                        currencyFrom = activeFrom,
                        currencyTo = activeTo,
                        cachedRates = prefs.cachedRates,
                        ratesUpdatedAt = prefs.ratesUpdatedAt,
                        isLiveRates = prefs.isLiveRateSource,
                        gpaScale = prefs.gpaScale,
                        gpaCourses = prefs.gpaCourses,
                        gpaSummary = StudentHubEngine.calculateGpa(prefs.gpaCourses, prefs.gpaScale),
                        expenseItems = prefs.expenseItems,
                        expenseSummary = EverydayMoneyEngine.summarizeExpenses(prefs.expenseItems),
                        expression = activeExpr,
                        cursorPosition = activeCursor,
                        livePreview = ScientificEngine.evaluateLivePreview(activeExpr, activeAngle, curr.ansValue)
                    )
                }
                if (_uiState.value.mode == AppMode.CURRENCY_CONVERTER) {
                    recomputeCurrency()
                }
            }
        }
    }

    fun applyLaunchDeepLink(target: String) {
        when (target) {
            "currency" -> setMode(AppMode.CURRENCY_CONVERTER)
            "expense_scratchpad" -> {
                _uiState.update {
                    it.copy(
                        mode = AppMode.EVERYDAY_MONEY,
                        everydayMoneyTab = EverydayMoneyTab.SCRATCHPAD
                    )
                }
            }
            "calculator" -> setMode(AppMode.CALCULATOR)
        }
    }

    private fun persistExpressionState(expr: String, cursor: Int) {
        viewModelScope.launch {
            prefsRepo.saveActiveCalculatorState(expr, cursor)
        }
    }

    fun completeOnboarding() {
        _uiState.update { it.copy(onboardingCompleted = true) }
        viewModelScope.launch {
            prefsRepo.setOnboardingCompleted(true)
            WidgetPromptHelper.maybeShowWidgetPrompt(getApplication<Application>())
        }
    }

    fun setMode(mode: AppMode) {
        _uiState.update { it.copy(mode = mode) }
        if (mode == AppMode.CURRENCY_CONVERTER) {
            recomputeCurrency()
            if (!currencyRefreshTriggered) {
                currencyRefreshTriggered = true
                refreshCurrencyRates()
            }
        }
    }

    fun setDarkTheme(dark: Boolean) {
        viewModelScope.launch { prefsRepo.setDarkTheme(dark) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setHapticsEnabled(enabled) }
    }

    fun setDefaultAngleMode(mode: AngleMode) {
        viewModelScope.launch { prefsRepo.setDefaultAngleMode(mode) }
        _uiState.update { state ->
            state.copy(
                angleMode = mode,
                livePreview = ScientificEngine.evaluateLivePreview(state.expression, mode, state.ansValue)
            )
        }
    }

    fun toggleAngleMode() {
        _uiState.update { state ->
            val next = if (state.angleMode == AngleMode.DEG) AngleMode.RAD else AngleMode.DEG
            state.copy(
                angleMode = next,
                livePreview = ScientificEngine.evaluateLivePreview(state.expression, next, state.ansValue)
            )
        }
    }

    fun toggleSecondShift() {
        _uiState.update { it.copy(isSecondShift = !it.isSecondShift) }
    }

    fun setCursorPosition(position: Int) {
        _uiState.update { state ->
            val snapped = ScientificEngine.snapCursorToTokenBoundary(state.expression, position)
            persistExpressionState(state.expression, snapped)
            state.copy(
                cursorPosition = snapped,
                justEvaluated = false
            )
        }
    }

    fun moveCursorLeft() {
        _uiState.update { state ->
            val nextPos = ScientificEngine.moveCursorLeft(state.expression, state.cursorPosition)
            persistExpressionState(state.expression, nextPos)
            state.copy(
                cursorPosition = nextPos,
                justEvaluated = false
            )
        }
    }

    fun moveCursorRight() {
        _uiState.update { state ->
            val nextPos = ScientificEngine.moveCursorRight(state.expression, state.cursorPosition)
            persistExpressionState(state.expression, nextPos)
            state.copy(
                cursorPosition = nextPos,
                justEvaluated = false
            )
        }
    }

    fun appendToken(token: String) {
        _uiState.update { state ->
            val isOperatorStart = token in listOf("+", "-", "×", "÷", "^", "ⁿ√", "nPr", "nCr", "!", "%")
            val (nextExpr, nextCursor) = ScientificEngine.insertAtCursor(
                raw = state.expression,
                cursor = state.cursorPosition,
                token = token,
                justEvaluated = state.justEvaluated,
                isOperatorStart = isOperatorStart
            )
            persistExpressionState(nextExpr, nextCursor)
            state.copy(
                expression = nextExpr,
                cursorPosition = nextCursor,
                errorMessage = null,
                justEvaluated = false,
                livePreview = ScientificEngine.evaluateLivePreview(nextExpr, state.angleMode, state.ansValue)
            )
        }
    }

    fun applyReciprocal() {
        _uiState.update { state ->
            val expr = state.expression
            val nextExpr = if (expr.isBlank()) "1÷(" else "1÷($expr)"
            persistExpressionState(nextExpr, nextExpr.length)
            state.copy(
                expression = nextExpr,
                cursorPosition = nextExpr.length,
                errorMessage = null,
                justEvaluated = false,
                livePreview = ScientificEngine.evaluateLivePreview(nextExpr, state.angleMode, state.ansValue)
            )
        }
    }

    fun clearAll() {
        _uiState.update {
            it.copy(
                expression = "",
                cursorPosition = 0,
                previousExpression = null,
                livePreview = null,
                errorMessage = null,
                justEvaluated = false
            )
        }
        viewModelScope.launch {
            prefsRepo.clearActiveCalculatorState()
        }
    }

    fun backspace() {
        _uiState.update { state ->
            val (nextExpr, nextCursor) = ScientificEngine.backspaceAtCursor(state.expression, state.cursorPosition)
            persistExpressionState(nextExpr, nextCursor)
            state.copy(
                expression = nextExpr,
                cursorPosition = nextCursor,
                errorMessage = null,
                justEvaluated = false,
                livePreview = ScientificEngine.evaluateLivePreview(nextExpr, state.angleMode, state.ansValue)
            )
        }
    }

    fun evaluate() {
        val state = _uiState.value
        if (state.expression.isBlank()) return
        when (val res = ScientificEngine.evaluate(state.expression, state.angleMode, state.ansValue)) {
            is EvalResult.Success -> {
                val entry = HistoryEntry(
                    id = UUID.randomUUID().toString(),
                    expression = state.expression,
                    result = res.formatted,
                    angleMode = state.angleMode,
                    timestampMillis = System.currentTimeMillis()
                )
                val updatedHistory = (listOf(entry) + state.history).take(100)
                _uiState.update {
                    it.copy(
                        previousExpression = "${state.expression} =",
                        expression = res.formatted,
                        cursorPosition = res.formatted.length,
                        livePreview = null,
                        errorMessage = null,
                        ansValue = res.formatted,
                        justEvaluated = true,
                        history = updatedHistory
                    )
                }
                viewModelScope.launch {
                    prefsRepo.saveHistory(updatedHistory)
                    prefsRepo.saveActiveCalculatorState(res.formatted, res.formatted.length)
                    WidgetPromptHelper.maybeShowWidgetPrompt(getApplication<Application>())
                }
            }
            is EvalResult.Error -> {
                _uiState.update { it.copy(errorMessage = res.message) }
            }
        }
    }

    fun loadHistoryEntry(entry: HistoryEntry) {
        persistExpressionState(entry.expression, entry.expression.length)
        _uiState.update {
            it.copy(
                mode = AppMode.CALCULATOR,
                expression = entry.expression,
                cursorPosition = entry.expression.length,
                angleMode = entry.angleMode,
                errorMessage = null,
                justEvaluated = false,
                livePreview = ScientificEngine.evaluateLivePreview(entry.expression, entry.angleMode, it.ansValue)
            )
        }
    }

    fun deleteHistoryEntry(id: String) {
        val updated = _uiState.value.history.filterNot { it.id == id }
        _uiState.update { it.copy(history = updated) }
        viewModelScope.launch { prefsRepo.saveHistory(updated) }
    }

    fun clearHistory() {
        _uiState.update { it.copy(history = emptyList()) }
        viewModelScope.launch { prefsRepo.saveHistory(emptyList()) }
    }

    fun useResultInBillTax(rawResult: String) {
        val sanitized = ScientificEngine.sanitizeNumericForTargetInput(rawResult, allowNegative = false)
        _uiState.update {
            it.copy(
                mode = AppMode.EVERYDAY_MONEY,
                everydayMoneyTab = EverydayMoneyTab.BILL_TAX,
                billBaseInput = sanitized
            )
        }
    }

    fun useResultInExpenseScratchpad(rawResult: String) {
        val sanitized = ScientificEngine.sanitizeNumericForTargetInput(rawResult, allowNegative = false)
        val current = _uiState.value
        val newItem = ExpenseItem(
            id = UUID.randomUUID().toString(),
            label = "Calc Result",
            amount = sanitized
        )
        val updated = listOf(newItem) + current.expenseItems
        val summary = EverydayMoneyEngine.summarizeExpenses(updated)
        _uiState.update {
            it.copy(
                mode = AppMode.EVERYDAY_MONEY,
                everydayMoneyTab = EverydayMoneyTab.SCRATCHPAD,
                expenseItems = updated,
                expenseSummary = summary
            )
        }
        viewModelScope.launch { prefsRepo.saveExpenseItems(updated) }
    }

    fun useResultInCurrencyConverter(rawResult: String) {
        val sanitized = ScientificEngine.sanitizeNumericForTargetInput(rawResult, allowNegative = false)
        _uiState.update {
            it.copy(
                mode = AppMode.CURRENCY_CONVERTER,
                currencyInput = sanitized
            )
        }
        recomputeCurrency()
        if (!currencyRefreshTriggered) {
            currencyRefreshTriggered = true
            refreshCurrencyRates()
        }
    }

    fun useResultInUnitConverter(rawResult: String) {
        val current = _uiState.value
        val allowNeg = current.unitCategory == UnitCategoryId.TEMPERATURE
        val sanitized = ScientificEngine.sanitizeNumericForTargetInput(rawResult, allowNegative = allowNeg)
        _uiState.update { state ->
            state.copy(
                mode = AppMode.UNIT_CONVERTER,
                unitInput = sanitized,
                unitOutput = UnitConverterEngine.convert(sanitized, state.unitCategory, state.unitFromId, state.unitToId)
            )
        }
    }

    fun memoryClear() {
        _uiState.update { it.copy(memoryValue = "0", hasMemory = false) }
        viewModelScope.launch { prefsRepo.saveMemory("0", false) }
    }

    fun memoryRecall() {
        val state = _uiState.value
        if (!state.hasMemory) return
        appendToken(state.memoryValue)
    }

    fun memoryAdd(subtract: Boolean = false) {
        val state = _uiState.value
        val currentVal = when (val res = ScientificEngine.evaluate(state.expression.ifBlank { state.ansValue }, state.angleMode, state.ansValue)) {
            is EvalResult.Success -> res.value
            is EvalResult.Error -> return
        }
        val mem = state.memoryValue.toBigDecimalOrNull() ?: BigDecimal.ZERO
        val updated = if (subtract) mem.subtract(currentVal) else mem.add(currentVal)
        val formatted = ScientificEngine.formatResult(updated)
        _uiState.update { it.copy(memoryValue = formatted, hasMemory = true) }
        viewModelScope.launch { prefsRepo.saveMemory(formatted, true) }
    }

    // Unit Converter
    fun selectUnitCategory(category: UnitCategoryId) {
        val units = UnitConverterEngine.unitsByCategory[category] ?: return
        val preferredId = when (category) {
            UnitCategoryId.STORAGE -> "gb"
            UnitCategoryId.LENGTH -> "km"
            UnitCategoryId.MASS -> "kg"
            else -> units.first().id
        }
        val fromId = if (units.any { it.id == preferredId }) preferredId else units.first().id
        val toId = units.firstOrNull { it.id != fromId }?.id ?: fromId
        _uiState.update {
            it.copy(
                unitCategory = category,
                unitFromId = fromId,
                unitToId = toId,
                unitOutput = UnitConverterEngine.convert(it.unitInput, category, fromId, toId)
            )
        }
    }

    fun setUnitFrom(id: String) {
        _uiState.update {
            it.copy(
                unitFromId = id,
                unitOutput = UnitConverterEngine.convert(it.unitInput, it.unitCategory, id, it.unitToId)
            )
        }
    }

    fun setUnitTo(id: String) {
        _uiState.update {
            it.copy(
                unitToId = id,
                unitOutput = UnitConverterEngine.convert(it.unitInput, it.unitCategory, it.unitFromId, id)
            )
        }
    }

    fun swapUnits() {
        _uiState.update {
            val nextFrom = it.unitToId
            val nextTo = it.unitFromId
            it.copy(
                unitFromId = nextFrom,
                unitToId = nextTo,
                unitOutput = UnitConverterEngine.convert(it.unitInput, it.unitCategory, nextFrom, nextTo)
            )
        }
    }

    fun updateUnitInput(input: String) {
        _uiState.update {
            it.copy(
                unitInput = input,
                unitOutput = UnitConverterEngine.convert(input, it.unitCategory, it.unitFromId, it.unitToId)
            )
        }
    }

    // Currency Converter
    fun updateCurrencyInput(input: String) {
        _uiState.update { it.copy(currencyInput = input) }
        recomputeCurrency()
    }

    fun setCurrencyFrom(code: String) {
        _uiState.update { it.copy(currencyFrom = code) }
        recomputeCurrency()
        val toCode = _uiState.value.currencyTo
        viewModelScope.launch {
            prefsRepo.saveCurrencyPair(code, toCode)
            AxionQuickWidgetProvider.requestUpdate(getApplication())
        }
    }

    fun setCurrencyTo(code: String) {
        _uiState.update { it.copy(currencyTo = code) }
        recomputeCurrency()
        val fromCode = _uiState.value.currencyFrom
        viewModelScope.launch {
            prefsRepo.saveCurrencyPair(fromCode, code)
            AxionQuickWidgetProvider.requestUpdate(getApplication())
        }
    }

    fun swapCurrencies() {
        _uiState.update { it.copy(currencyFrom = it.currencyTo, currencyTo = it.currencyFrom) }
        recomputeCurrency()
        val current = _uiState.value
        viewModelScope.launch {
            prefsRepo.saveCurrencyPair(current.currencyFrom, current.currencyTo)
            AxionQuickWidgetProvider.requestUpdate(getApplication())
        }
    }

    fun toggleCustomRate(enabled: Boolean) {
        _uiState.update { it.copy(customRateEnabled = enabled) }
        recomputeCurrency()
    }

    fun updateCustomRateInput(rate: String) {
        _uiState.update { it.copy(customRateInput = rate) }
        recomputeCurrency()
    }

    fun refreshCurrencyRates() {
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshingRates = true, currencyRefreshError = null) }
            val result = currencyRepo.refreshRates()
            result.onSuccess { (rates, timestamp) ->
                _uiState.update {
                    it.copy(
                        cachedRates = rates,
                        ratesUpdatedAt = timestamp,
                        isLiveRates = true,
                        isRefreshingRates = false
                    )
                }
                recomputeCurrency()
                AxionQuickWidgetProvider.requestUpdate(getApplication())
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isRefreshingRates = false,
                        currencyRefreshError = err.message
                    )
                }
            }
        }
    }

    private fun recomputeCurrency() {
        _uiState.update { state ->
            val (out, eff) = CurrencyEngine.convert(
                amountStr = state.currencyInput,
                fromCode = state.currencyFrom,
                toCode = state.currencyTo,
                ratesVsUsd = state.cachedRates,
                customRateEnabled = state.customRateEnabled,
                customRateStr = state.customRateInput
            )
            state.copy(currencyOutput = out, currencyEffectiveRate = eff)
        }
    }

    // Student Hub — CGPA Calculator
    fun setGpaScale(scale: GpaScale) {
        val current = _uiState.value
        val normalized = current.gpaCourses.map { c ->
            c.copy(grade = StudentHubEngine.normalizeGradeForScale(c.grade, scale))
        }
        val summary = StudentHubEngine.calculateGpa(normalized, scale)
        _uiState.update {
            it.copy(gpaScale = scale, gpaCourses = normalized, gpaSummary = summary)
        }
        viewModelScope.launch {
            prefsRepo.saveGpaScale(scale)
            if (normalized != current.gpaCourses) {
                prefsRepo.saveGpaCourses(normalized)
            }
        }
    }

    fun addCourse() {
        val current = _uiState.value
        val newEntry = CourseEntry(
            id = UUID.randomUUID().toString(),
            code = "CRS ${current.gpaCourses.size + 1}",
            units = "3",
            grade = "A"
        )
        val updated = current.gpaCourses + newEntry
        val summary = StudentHubEngine.calculateGpa(updated, current.gpaScale)
        _uiState.update { it.copy(gpaCourses = updated, gpaSummary = summary) }
        viewModelScope.launch { prefsRepo.saveGpaCourses(updated) }
    }

    fun updateCourse(id: String, code: String, units: String, grade: String) {
        val current = _uiState.value
        val sanitizedUnits = units.filter { it in '0'..'9' || it == '.' }
        val normalizedGrade = StudentHubEngine.normalizeGradeForScale(grade, current.gpaScale)
        val updated = current.gpaCourses.map { c ->
            if (c.id == id) c.copy(code = code, units = sanitizedUnits, grade = normalizedGrade) else c
        }
        val summary = StudentHubEngine.calculateGpa(updated, current.gpaScale)
        _uiState.update { it.copy(gpaCourses = updated, gpaSummary = summary) }
        viewModelScope.launch { prefsRepo.saveGpaCourses(updated) }
    }

    fun deleteCourse(id: String) {
        val current = _uiState.value
        val updated = current.gpaCourses.filterNot { it.id == id }
        val summary = StudentHubEngine.calculateGpa(updated, current.gpaScale)
        _uiState.update { it.copy(gpaCourses = updated, gpaSummary = summary) }
        viewModelScope.launch { prefsRepo.saveGpaCourses(updated) }
    }

    fun clearCourses() {
        val current = _uiState.value
        val summary = StudentHubEngine.calculateGpa(emptyList(), current.gpaScale)
        _uiState.update { it.copy(gpaCourses = emptyList(), gpaSummary = summary) }
        viewModelScope.launch { prefsRepo.saveGpaCourses(emptyList()) }
    }

    // Everyday Money — Tab, Bill/Tax & Smart Expense Scratchpad
    fun setEverydayMoneyTab(tab: EverydayMoneyTab) {
        _uiState.update { it.copy(everydayMoneyTab = tab) }
    }

    fun updateBillBaseInput(raw: String) {
        val sanitized = raw.filter { it in '0'..'9' || it == '.' || it == ',' }
        _uiState.update { it.copy(billBaseInput = sanitized) }
    }

    fun updateBillDiscountInput(raw: String) {
        val sanitized = raw.filter { it in '0'..'9' || it == '.' }
        _uiState.update { it.copy(billDiscountInput = sanitized) }
    }

    fun updateBillTaxInput(raw: String) {
        val sanitized = raw.filter { it in '0'..'9' || it == '.' }
        _uiState.update { it.copy(billTaxInput = sanitized) }
    }

    fun updateBillSplitInput(raw: String) {
        val sanitized = raw.filter { it in '0'..'9' }
        _uiState.update { it.copy(billSplitInput = sanitized) }
    }

    fun addExpenseItem() {
        val current = _uiState.value
        val newItem = ExpenseItem(
            id = UUID.randomUUID().toString(),
            label = "Item ${current.expenseItems.size + 1}",
            amount = "0"
        )
        val updated = current.expenseItems + newItem
        val summary = EverydayMoneyEngine.summarizeExpenses(updated)
        _uiState.update { it.copy(expenseItems = updated, expenseSummary = summary) }
        viewModelScope.launch { prefsRepo.saveExpenseItems(updated) }
    }

    fun updateExpenseItem(id: String, label: String, amount: String) {
        val current = _uiState.value
        val sanitizedAmount = amount.filter { it in '0'..'9' || it == '.' || it == ',' }
        val updated = current.expenseItems.map { item ->
            if (item.id == id) item.copy(label = label, amount = sanitizedAmount) else item
        }
        val summary = EverydayMoneyEngine.summarizeExpenses(updated)
        _uiState.update { it.copy(expenseItems = updated, expenseSummary = summary) }
        viewModelScope.launch { prefsRepo.saveExpenseItems(updated) }
    }

    fun deleteExpenseItem(id: String) {
        val current = _uiState.value
        val updated = current.expenseItems.filterNot { it.id == id }
        val summary = EverydayMoneyEngine.summarizeExpenses(updated)
        _uiState.update { it.copy(expenseItems = updated, expenseSummary = summary) }
        viewModelScope.launch { prefsRepo.saveExpenseItems(updated) }
    }

    fun clearExpenseItems() {
        val summary = EverydayMoneyEngine.summarizeExpenses(emptyList())
        _uiState.update { it.copy(expenseItems = emptyList(), expenseSummary = summary) }
        viewModelScope.launch { prefsRepo.saveExpenseItems(emptyList()) }
    }
}
