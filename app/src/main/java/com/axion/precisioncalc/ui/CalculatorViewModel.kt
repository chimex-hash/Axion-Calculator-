package com.axion.precisioncalc.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.axion.precisioncalc.data.CurrencyRepository
import com.axion.precisioncalc.data.HistoryEntry
import com.axion.precisioncalc.data.PreferencesRepository
import com.axion.precisioncalc.domain.AngleMode
import com.axion.precisioncalc.domain.CurrencyEngine
import com.axion.precisioncalc.domain.EvalResult
import com.axion.precisioncalc.domain.ScientificEngine
import com.axion.precisioncalc.domain.UnitCategoryId
import com.axion.precisioncalc.domain.UnitConverterEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.util.UUID

enum class AppMode {
    CALCULATOR, UNIT_CONVERTER, CURRENCY_CONVERTER
}

data class CalculatorUiState(
    val mode: AppMode = AppMode.CALCULATOR,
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
    val customRateInput: String = "1650"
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
                    val activeAngle = if (!initializedFromPrefs) prefs.defaultAngleMode else curr.angleMode
                    initializedFromPrefs = true
                    curr.copy(
                        isDarkTheme = prefs.isDarkTheme,
                        hapticsEnabled = prefs.hapticsEnabled,
                        defaultAngleMode = prefs.defaultAngleMode,
                        angleMode = activeAngle,
                        memoryValue = prefs.memoryValue,
                        hasMemory = prefs.hasMemory,
                        history = prefs.history,
                        cachedRates = prefs.cachedRates,
                        ratesUpdatedAt = prefs.ratesUpdatedAt,
                        isLiveRates = prefs.isLiveRateSource
                    )
                }
                if (_uiState.value.mode == AppMode.CURRENCY_CONVERTER) {
                    recomputeCurrency()
                }
            }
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
            state.copy(
                cursorPosition = snapped,
                justEvaluated = false
            )
        }
    }

    fun moveCursorLeft() {
        _uiState.update { state ->
            val nextPos = ScientificEngine.moveCursorLeft(state.expression, state.cursorPosition)
            state.copy(
                cursorPosition = nextPos,
                justEvaluated = false
            )
        }
    }

    fun moveCursorRight() {
        _uiState.update { state ->
            val nextPos = ScientificEngine.moveCursorRight(state.expression, state.cursorPosition)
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
    }

    fun backspace() {
        _uiState.update { state ->
            val (nextExpr, nextCursor) = ScientificEngine.backspaceAtCursor(state.expression, state.cursorPosition)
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
                viewModelScope.launch { prefsRepo.saveHistory(updatedHistory) }
            }
            is EvalResult.Error -> {
                _uiState.update { it.copy(errorMessage = res.message) }
            }
        }
    }

    fun loadHistoryEntry(entry: HistoryEntry) {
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

    fun clearHistory() {
        _uiState.update { it.copy(history = emptyList()) }
        viewModelScope.launch { prefsRepo.saveHistory(emptyList()) }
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
        val fromId = units.first().id
        val toId = units.getOrElse(1) { units.first() }.id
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
    }

    fun setCurrencyTo(code: String) {
        _uiState.update { it.copy(currencyTo = code) }
        recomputeCurrency()
    }

    fun swapCurrencies() {
        _uiState.update { it.copy(currencyFrom = it.currencyTo, currencyTo = it.currencyFrom) }
        recomputeCurrency()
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
}
