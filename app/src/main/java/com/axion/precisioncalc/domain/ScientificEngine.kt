package com.axion.precisioncalc.domain

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

enum class AngleMode {
    DEG, RAD
}

sealed interface EvalResult {
    data class Success(val value: BigDecimal, val formatted: String) : EvalResult
    data class Error(val message: String) : EvalResult
}

data class FormattedExpression(
    val formatted: String,
    val rawToDisplay: IntArray,
    val displayToRaw: IntArray
)

object ScientificEngine {
    private val MC = MathContext(34, RoundingMode.HALF_UP)
    private val DISPLAY_MC = MathContext(15, RoundingMode.HALF_UP)
    private val PI_DEC = BigDecimal("3.1415926535897932384626433832795029")
    private val E_DEC = BigDecimal("2.7182818284590452353602874713526625")

    private enum class TokenType {
        NUMBER, CONST, FUNC, OP, POSTFIX, LPAREN, RPAREN, COMMA
    }

    private data class Token(val type: TokenType, val value: String)

    private val FUNCTIONS = setOf(
        "sin", "cos", "tan", "asin", "acos", "atan",
        "log", "ln", "sqrt", "abs", "root"
    )

    private fun isValueEnding(t: Token?): Boolean {
        if (t == null) return false
        return t.type == TokenType.NUMBER ||
            t.type == TokenType.CONST ||
            t.type == TokenType.RPAREN ||
            t.type == TokenType.POSTFIX
    }

    private fun isValueStarting(t: Token): Boolean {
        return t.type == TokenType.NUMBER ||
            t.type == TokenType.CONST ||
            t.type == TokenType.FUNC ||
            t.type == TokenType.LPAREN
    }

    private fun tokenize(rawInput: String): List<Token> {
        val input = rawInput.replace(Regex("\\s+"), "")
        if (input.isEmpty()) return emptyList()

        val raw = mutableListOf<Token>()
        var i = 0
        while (i < input.length) {
            val ch = input[i]
            if (ch in '0'..'9' || (ch == '.' && i + 1 < input.length && input[i + 1] in '0'..'9')) {
                val sb = StringBuilder()
                var hasDot = false
                while (i < input.length) {
                    val c = input[i]
                    if (c in '0'..'9') {
                        sb.append(c)
                        i++
                    } else if (c == '.' && !hasDot) {
                        hasDot = true
                        sb.append(c)
                        i++
                    } else if ((c == 'e' || c == 'E') && i + 1 < input.length &&
                        (input[i + 1] == '+' || input[i + 1] == '-' || input[i + 1] in '0'..'9')
                    ) {
                        sb.append('E')
                        i++
                        if (input[i] == '+' || input[i] == '-') {
                            sb.append(input[i])
                            i++
                        }
                        if (i >= input.length || input[i] !in '0'..'9') {
                            throw IllegalArgumentException("Syntax error: invalid exponent")
                        }
                        while (i < input.length && input[i] in '0'..'9') {
                            sb.append(input[i])
                            i++
                        }
                        break
                    } else {
                        break
                    }
                }
                raw.add(Token(TokenType.NUMBER, sb.toString()))
                continue
            }

            when {
                ch == 'π' -> {
                    raw.add(Token(TokenType.CONST, "π")); i++
                }
                ch == '√' -> {
                    raw.add(Token(TokenType.FUNC, "sqrt")); i++
                }
                input.startsWith("ⁿ√", i) -> {
                    raw.add(Token(TokenType.OP, "ⁿ√")); i += 2
                }
                ch == '×' || ch == '*' -> {
                    raw.add(Token(TokenType.OP, "×")); i++
                }
                ch == '÷' || ch == '/' -> {
                    raw.add(Token(TokenType.OP, "÷")); i++
                }
                ch == '+' || ch == '^' -> {
                    raw.add(Token(TokenType.OP, ch.toString())); i++
                }
                ch == '-' || ch == '−' -> {
                    raw.add(Token(TokenType.OP, "-")); i++
                }
                ch == '!' || ch == '%' -> {
                    raw.add(Token(TokenType.POSTFIX, ch.toString())); i++
                }
                ch == '(' -> {
                    raw.add(Token(TokenType.LPAREN, "(")); i++
                }
                ch == ')' -> {
                    raw.add(Token(TokenType.RPAREN, ")")); i++
                }
                ch == ',' -> {
                    raw.add(Token(TokenType.COMMA, ",")); i++
                }
                ch in 'a'..'z' || ch in 'A'..'Z' -> {
                    val start = i
                    while (i < input.length && (input[i] in 'a'..'z' || input[i] in 'A'..'Z')) {
                        i++
                    }
                    when (val ident = input.substring(start, i)) {
                        "ANS", "ans" -> raw.add(Token(TokenType.CONST, "ANS"))
                        "pi" -> raw.add(Token(TokenType.CONST, "π"))
                        "e" -> raw.add(Token(TokenType.CONST, "e"))
                        "nPr", "P" -> raw.add(Token(TokenType.OP, "nPr"))
                        "nCr", "C" -> raw.add(Token(TokenType.OP, "nCr"))
                        "yroot" -> raw.add(Token(TokenType.OP, "ⁿ√"))
                        in FUNCTIONS -> raw.add(Token(TokenType.FUNC, ident))
                        else -> throw IllegalArgumentException("Syntax error: unknown symbol \"$ident\"")
                    }
                }
                else -> throw IllegalArgumentException("Syntax error: unexpected character \"$ch\"")
            }
        }

        val tokens = mutableListOf<Token>()
        for (curr in raw) {
            val prev = tokens.lastOrNull()
            if (isValueEnding(prev) && isValueStarting(curr)) {
                tokens.add(Token(TokenType.OP, "×"))
            }
            tokens.add(curr)
        }
        return tokens
    }

    private fun autoCloseParentheses(tokens: List<Token>): List<Token> {
        var balance = 0
        for (t in tokens) {
            if (t.type == TokenType.LPAREN) balance++
            else if (t.type == TokenType.RPAREN) {
                balance--
                if (balance < 0) throw IllegalArgumentException("Syntax error: unmatched \")\"")
            }
        }
        if (balance == 0) return tokens
        val out = tokens.toMutableList()
        repeat(balance) { out.add(Token(TokenType.RPAREN, ")")) }
        return out
    }

    fun evaluate(expression: String, angleMode: AngleMode, ansValue: String = "0"): EvalResult {
        val trimmed = expression.trim()
        if (trimmed.isEmpty()) return EvalResult.Error("Empty expression")
        return try {
            val ans = BigDecimal(ansValue.ifBlank { "0" })
            val tokens = autoCloseParentheses(tokenize(trimmed))
            val parser = Parser(tokens, angleMode, ans)
            val result = parser.parse()
            EvalResult.Success(result, formatResult(result))
        } catch (e: Exception) {
            EvalResult.Error(e.message ?: "Syntax error")
        }
    }

    fun evaluateLivePreview(expression: String, angleMode: AngleMode, ansValue: String = "0"): String? {
        val trimmed = expression.trim()
        if (trimmed.isEmpty()) return null
        if (trimmed.matches(Regex("^-?\\d+(\\.\\d+)?$"))) return null
        return when (val res = evaluate(trimmed, angleMode, ansValue)) {
            is EvalResult.Success -> res.formatted
            is EvalResult.Error -> null
        }
    }

    fun formatResult(value: BigDecimal): String {
        if (value.abs() < BigDecimal("1e-25")) return "0"
        val rounded = value.round(DISPLAY_MC).stripTrailingZeros()
        val absVal = rounded.abs()
        return if (absVal >= BigDecimal("1e12") || (absVal > BigDecimal.ZERO && absVal < BigDecimal("1e-9"))) {
            rounded.toString()
        } else {
            rounded.toPlainString()
        }
    }

    fun formatNumberForDisplay(raw: String): String {
        if (raw.isEmpty()) return ""
        val expIdx = raw.indexOfFirst { it == 'e' || it == 'E' }
        val mantissa = if (expIdx >= 0) raw.substring(0, expIdx) else raw
        val exponent = if (expIdx >= 0) raw.substring(expIdx) else ""

        val sign = if (mantissa.startsWith("-") || mantissa.startsWith("+")) mantissa.substring(0, 1) else ""
        val unsignedMantissa = if (sign.isNotEmpty()) mantissa.substring(1) else mantissa

        val dotIdx = unsignedMantissa.indexOf('.')
        val intPart = if (dotIdx >= 0) unsignedMantissa.substring(0, dotIdx) else unsignedMantissa
        val fracPart = if (dotIdx >= 0) unsignedMantissa.substring(dotIdx) else ""

        val formattedInt = if (intPart.length > 3 && intPart.all { it in '0'..'9' }) {
            val sb = StringBuilder(intPart.length + intPart.length / 3)
            val rem = intPart.length % 3
            for (idx in intPart.indices) {
                if (idx > 0 && (idx - rem) % 3 == 0) {
                    sb.append(',')
                }
                sb.append(intPart[idx])
            }
            sb.toString()
        } else {
            intPart
        }

        return sign + formattedInt + fracPart + exponent
    }

    private val ATOMIC_TOKENS = listOf(
        "asin(", "acos(", "atan(", "sqrt(", "sin(", "cos(", "tan(", "log(", "abs(", "ln(",
        "ANS", "nPr", "nCr", "ⁿ√", "√("
    )

    fun formatExpressionForDisplay(raw: String): String =
        formatExpressionWithMapping(raw).formatted

    fun formatExpressionWithMapping(raw: String): FormattedExpression {
        if (raw.isEmpty()) {
            return FormattedExpression(
                formatted = "",
                rawToDisplay = intArrayOf(0),
                displayToRaw = intArrayOf(0)
            )
        }

        val out = StringBuilder(raw.length + 12)
        val charStart = IntArray(raw.length) { -1 }
        val charEnd = IntArray(raw.length) { -1 }
        val hasTrailingSpaceAfter = BooleanArray(raw.length)
        var i = 0
        var prevWasValue = false

        fun appendBinaryOp(rawIndex: Int, tokenLen: Int, op: String) {
            if (out.isNotEmpty() && out.last() != ' ') {
                out.append(' ')
            }
            val startD = out.length
            out.append(op)
            val endD = out.length
            for (k in 0 until tokenLen) {
                charStart[rawIndex + k] = startD + k.coerceAtMost(op.length - 1)
                charEnd[rawIndex + k] = (startD + k + 1).coerceAtMost(endD)
            }
            out.append(' ')
            hasTrailingSpaceAfter[rawIndex + tokenLen - 1] = true
        }

        fun appendFormattedNumberSlice(startIdx: Int, endIdx: Int) {
            val slice = raw.substring(startIdx, endIdx)
            val expIdx = slice.indexOfFirst { it == 'e' || it == 'E' }
            val mantissa = if (expIdx >= 0) slice.substring(0, expIdx) else slice
            val dotIdx = mantissa.indexOf('.')
            val intLen = if (dotIdx >= 0) dotIdx else mantissa.length
            val useCommas = intLen > 3 && mantissa.substring(0, intLen).all { it in '0'..'9' }
            val rem = intLen % 3

            for (k in slice.indices) {
                if (useCommas && k in 1 until intLen && (k - rem) % 3 == 0) {
                    out.append(',')
                }
                charStart[startIdx + k] = out.length
                out.append(slice[k])
                charEnd[startIdx + k] = out.length
            }
        }

        while (i < raw.length) {
            val ch = raw[i]
            if (ch.isWhitespace()) {
                charStart[i] = out.length
                charEnd[i] = out.length
                i++
                continue
            }

            if (ch in '0'..'9' || ch == '.') {
                val start = i
                var hasDot = false
                while (i < raw.length) {
                    val c = raw[i]
                    if (c in '0'..'9') {
                        i++
                    } else if (c == '.' && !hasDot) {
                        hasDot = true
                        i++
                    } else if ((c == 'e' || c == 'E') && i + 1 < raw.length &&
                        (raw[i + 1] in '0'..'9' ||
                            ((raw[i + 1] == '+' || raw[i + 1] == '-') && i + 2 < raw.length && raw[i + 2] in '0'..'9'))
                    ) {
                        i++
                        if (raw[i] == '+' || raw[i] == '-') i++
                        while (i < raw.length && raw[i] in '0'..'9') i++
                        break
                    } else {
                        break
                    }
                }
                appendFormattedNumberSlice(start, i)
                prevWasValue = true
                continue
            }

            if (raw.startsWith("ⁿ√", i)) {
                appendBinaryOp(i, 2, "ⁿ√")
                prevWasValue = false
                i += 2
                continue
            }

            if (ch in 'a'..'z' || ch in 'A'..'Z') {
                val start = i
                while (i < raw.length && (raw[i] in 'a'..'z' || raw[i] in 'A'..'Z')) {
                    i++
                }
                val ident = raw.substring(start, i)
                if (ident == "nPr" || ident == "nCr") {
                    appendBinaryOp(start, ident.length, ident)
                    prevWasValue = false
                } else {
                    for (k in ident.indices) {
                        charStart[start + k] = out.length
                        out.append(ident[k])
                        charEnd[start + k] = out.length
                    }
                    prevWasValue = ident == "ANS" || ident == "ans" || ident == "e" || ident == "pi"
                }
                continue
            }

            when (ch) {
                '+', '×', '÷' -> {
                    appendBinaryOp(i, 1, ch.toString())
                    prevWasValue = false
                }
                '-', '−' -> {
                    if (prevWasValue) {
                        appendBinaryOp(i, 1, ch.toString())
                    } else {
                        charStart[i] = out.length
                        out.append(ch)
                        charEnd[i] = out.length
                    }
                    prevWasValue = false
                }
                '^', '√', '(' -> {
                    charStart[i] = out.length
                    out.append(ch)
                    charEnd[i] = out.length
                    prevWasValue = false
                }
                ')', '!', '%', 'π' -> {
                    charStart[i] = out.length
                    out.append(ch)
                    charEnd[i] = out.length
                    prevWasValue = true
                }
                ',' -> {
                    charStart[i] = out.length
                    out.append(", ")
                    charEnd[i] = out.length + 1 - 1
                    hasTrailingSpaceAfter[i] = true
                    prevWasValue = false
                }
                else -> {
                    charStart[i] = out.length
                    out.append(ch)
                    charEnd[i] = out.length
                    prevWasValue = false
                }
            }
            i++
        }

        val formatted = out.toString().trimEnd()
        val rawToDisplay = IntArray(raw.length + 1)
        rawToDisplay[0] = 0
        for (r in 1 until raw.length) {
            rawToDisplay[r] = if (hasTrailingSpaceAfter[r - 1]) {
                charStart[r].coerceIn(0, formatted.length)
            } else {
                charEnd[r - 1].coerceIn(0, formatted.length)
            }
        }
        rawToDisplay[raw.length] = formatted.length

        val displayToRaw = IntArray(formatted.length + 1)
        for (d in 0..formatted.length) {
            var count = 0
            while (count < raw.length && charStart[count] in 0 until d) {
                count++
            }
            displayToRaw[d] = snapCursorToTokenBoundary(raw, count)
        }

        return FormattedExpression(
            formatted = formatted,
            rawToDisplay = rawToDisplay,
            displayToRaw = displayToRaw
        )
    }

    fun snapCursorToTokenBoundary(raw: String, cursor: Int): Int {
        val clamped = cursor.coerceIn(0, raw.length)
        var i = 0
        while (i < raw.length) {
            val match = ATOMIC_TOKENS.firstOrNull { raw.startsWith(it, i) }
            if (match != null) {
                val end = i + match.length
                if (clamped in (i + 1) until end) {
                    return if (clamped - i < end - clamped) i else end
                }
                i = end
            } else {
                i++
            }
        }
        return clamped
    }

    fun moveCursorLeft(raw: String, cursor: Int): Int {
        val pos = cursor.coerceIn(0, raw.length)
        if (pos == 0) return 0
        val prefix = raw.substring(0, pos)
        val match = ATOMIC_TOKENS.firstOrNull { prefix.endsWith(it) }
        return if (match != null) pos - match.length else pos - 1
    }

    fun moveCursorRight(raw: String, cursor: Int): Int {
        val pos = cursor.coerceIn(0, raw.length)
        if (pos >= raw.length) return raw.length
        val suffix = raw.substring(pos)
        val match = ATOMIC_TOKENS.firstOrNull { suffix.startsWith(it) }
        return if (match != null) pos + match.length else pos + 1
    }

    private val BINARY_OP_CHARS = setOf('+', '-', '−', '×', '÷', '^')
    private val MULTI_CHAR_BINARY_OPS = listOf("ⁿ√", "nPr", "nCr")
    private val REPLACEABLE_BINARY_OPS = setOf("+", "-", "×", "÷", "^", "ⁿ√", "nPr", "nCr")

    fun insertAtCursor(
        raw: String,
        cursor: Int,
        token: String,
        justEvaluated: Boolean,
        isOperatorStart: Boolean
    ): Pair<String, Int> {
        if (justEvaluated && !isOperatorStart && cursor >= raw.length) {
            return token to token.length
        }
        val pos = cursor.coerceIn(0, raw.length)
        var prefix = raw.substring(0, pos)
        var suffix = raw.substring(pos)

        if (token in REPLACEABLE_BINARY_OPS) {
            val trailingMulti = MULTI_CHAR_BINARY_OPS.firstOrNull { prefix.endsWith(it) }
            val trailingSingle = if (trailingMulti == null && prefix.isNotEmpty() && prefix.last() in BINARY_OP_CHARS) {
                prefix.last().toString()
            } else null
            val trailingOp = trailingMulti ?: trailingSingle

            if (trailingOp != null) {
                val beforeOp = prefix.dropLast(trailingOp.length)
                val atUnaryStart = beforeOp.isEmpty() || beforeOp.last() == '('
                if (atUnaryStart) {
                    return if (token == "-") {
                        (beforeOp + "-" + suffix) to (beforeOp.length + 1)
                    } else {
                        raw to pos
                    }
                }
                prefix = beforeOp
            } else if ((prefix.isEmpty() || prefix.last() == '(') && token != "-") {
                return raw to pos
            }

            val leadingMulti = MULTI_CHAR_BINARY_OPS.firstOrNull { suffix.startsWith(it) }
            val leadingSingle = if (leadingMulti == null && suffix.isNotEmpty() && suffix.first() in BINARY_OP_CHARS) {
                suffix.first().toString()
            } else null
            val leadingOp = leadingMulti ?: leadingSingle
            if (leadingOp != null) {
                suffix = suffix.drop(leadingOp.length)
            }
        }

        val nextExpr = prefix + token + suffix
        return nextExpr to (prefix.length + token.length)
    }

    fun backspaceAtCursor(raw: String, cursor: Int): Pair<String, Int> {
        val pos = cursor.coerceIn(0, raw.length)
        if (pos == 0) return raw to 0
        val prefix = raw.substring(0, pos)
        val match = ATOMIC_TOKENS.firstOrNull { prefix.endsWith(it) }
        val deleteLen = match?.length ?: 1
        val nextExpr = raw.substring(0, pos - deleteLen) + raw.substring(pos)
        return nextExpr to (pos - deleteLen)
    }

    private val PLAIN_NUMBER_REGEX = Regex("^-?(?:\\d+\\.?\\d*|\\.\\d+)(?:[eE][+-]?\\d+)?$")

    fun resolveTransferableNumericResult(
        expression: String,
        livePreview: String?,
        errorMessage: String?,
        justEvaluated: Boolean
    ): String? {
        if (!errorMessage.isNullOrBlank()) return null
        val candidate = when {
            !livePreview.isNullOrBlank() -> livePreview.trim()
            justEvaluated && expression.isNotBlank() -> expression.trim()
            expression.isNotBlank() && PLAIN_NUMBER_REGEX.matches(expression.trim()) -> expression.trim()
            else -> null
        } ?: return null

        val cleaned = candidate.replace(",", "")
        return try {
            val dec = BigDecimal(cleaned)
            if (!PLAIN_NUMBER_REGEX.matches(cleaned)) return null
            val d = dec.toDouble()
            if (d.isNaN() || d.isInfinite()) null else cleaned
        } catch (_: Exception) {
            null
        }
    }

    fun sanitizeNumericForTargetInput(rawNumeric: String, allowNegative: Boolean): String {
        return try {
            val dec = BigDecimal(rawNumeric.replace(",", "").trim())
            val normalized = if (!allowNegative && dec < BigDecimal.ZERO) dec.abs() else dec
            val plain = normalized.stripTrailingZeros().toPlainString()
            if (plain == "-0") "0" else plain
        } catch (_: Exception) {
            "0"
        }
    }

    private class Parser(
        private val tokens: List<Token>,
        private val angleMode: AngleMode,
        private val ans: BigDecimal
    ) {
        private var pos = 0

        private fun peek(): Token? = tokens.getOrNull(pos)
        private fun consume(): Token = tokens[pos++]

        fun parse(): BigDecimal {
            if (tokens.isEmpty()) throw IllegalArgumentException("Empty expression")
            val v = parseAddSub()
            if (pos < tokens.size) {
                throw IllegalArgumentException("Syntax error near \"${tokens[pos].value}\"")
            }
            return v
        }

        private fun parseAddSub(): BigDecimal {
            var left = parseMulDiv()
            while (peek()?.type == TokenType.OP && (peek()!!.value == "+" || peek()!!.value == "-")) {
                val op = consume().value
                val right = parseMulDiv()
                left = if (op == "+") left.add(right, MC) else left.subtract(right, MC)
            }
            return left
        }

        private fun parseMulDiv(): BigDecimal {
            var left = parseUnary()
            while (peek()?.type == TokenType.OP && peek()!!.value in setOf("×", "÷", "nPr", "nCr")) {
                val op = consume().value
                val right = parseUnary()
                left = when (op) {
                    "×" -> left.multiply(right, MC)
                    "÷" -> {
                        if (right.compareTo(BigDecimal.ZERO) == 0) {
                            throw ArithmeticException("Division by zero")
                        }
                        left.divide(right, MC)
                    }
                    "nPr" -> permutation(left, right)
                    "nCr" -> combination(left, right)
                    else -> left
                }
            }
            return left
        }

        private fun parseUnary(): BigDecimal {
            if (peek()?.type == TokenType.OP && (peek()!!.value == "+" || peek()!!.value == "-")) {
                val op = consume().value
                val valDec = parseUnary()
                return if (op == "-") valDec.negate() else valDec
            }
            return parsePower()
        }

        private fun parsePower(): BigDecimal {
            val base = parsePostfix()
            if (peek()?.type == TokenType.OP && (peek()!!.value == "^" || peek()!!.value == "ⁿ√")) {
                val op = consume().value
                val expDec = parseUnary()
                if (op == "^") {
                    if (base.compareTo(BigDecimal.ZERO) == 0 && expDec < BigDecimal.ZERO) {
                        throw ArithmeticException("Division by zero in negative exponent")
                    }
                    if (expDec.stripTrailingZeros().scale() <= 0) {
                        val intExp = expDec.intValueExact()
                        if (abs(intExp) <= 1000) {
                            return base.pow(intExp, MC)
                        }
                    }
                    if (base < BigDecimal.ZERO) {
                        throw IllegalArgumentException("Domain error: fractional power of negative number")
                    }
                    val d = base.toDouble().pow(expDec.toDouble())
                    if (!d.isFinite()) throw ArithmeticException("Overflow error")
                    return BigDecimal.valueOf(d)
                } else {
                    if (base.compareTo(BigDecimal.ZERO) == 0) {
                        throw IllegalArgumentException("Domain error: root degree cannot be zero")
                    }
                    val d = expDec.toDouble().pow(1.0 / base.toDouble())
                    if (!d.isFinite()) throw IllegalArgumentException("Domain error: invalid root")
                    return BigDecimal.valueOf(d)
                }
            }
            return base
        }

        private fun parsePostfix(): BigDecimal {
            var v = parsePrimary()
            while (peek()?.type == TokenType.POSTFIX) {
                when (consume().value) {
                    "!" -> v = factorial(v)
                    "%" -> v = v.divide(BigDecimal(100), MC)
                }
            }
            return v
        }

        private fun parsePrimary(): BigDecimal {
            val tok = peek() ?: throw IllegalArgumentException("Incomplete expression")
            return when (tok.type) {
                TokenType.NUMBER -> {
                    consume()
                    BigDecimal(tok.value, MC)
                }
                TokenType.CONST -> {
                    consume()
                    when (tok.value) {
                        "π" -> PI_DEC
                        "e" -> E_DEC
                        "ANS" -> ans
                        else -> BigDecimal.ZERO
                    }
                }
                TokenType.LPAREN -> {
                    consume()
                    val inner = parseAddSub()
                    if (peek()?.type != TokenType.RPAREN) {
                        throw IllegalArgumentException("Syntax error: expected \")\"")
                    }
                    consume()
                    inner
                }
                TokenType.FUNC -> {
                    val fn = consume().value
                    val arg1: BigDecimal
                    var arg2: BigDecimal? = null
                    if (peek()?.type == TokenType.LPAREN) {
                        consume()
                        arg1 = parseAddSub()
                        if (fn == "root" && peek()?.type == TokenType.COMMA) {
                            consume()
                            arg2 = parseAddSub()
                        }
                        if (peek()?.type != TokenType.RPAREN) {
                            throw IllegalArgumentException("Syntax error: expected \")\" after $fn")
                        }
                        consume()
                    } else {
                        arg1 = parseUnary()
                    }
                    evalFunction(fn, arg1, arg2)
                }
                else -> throw IllegalArgumentException("Syntax error near \"${tok.value}\"")
            }
        }

        private fun evalFunction(fn: String, a1: BigDecimal, a2: BigDecimal?): BigDecimal {
            return when (fn) {
                "sin", "cos", "tan" -> computeTrig(fn, a1)
                "asin", "acos", "atan" -> computeInverseTrig(fn, a1)
                "log" -> {
                    if (a1 <= BigDecimal.ZERO) throw IllegalArgumentException("Domain error: log requires positive input")
                    BigDecimal.valueOf(log10(a1.toDouble()))
                }
                "ln" -> {
                    if (a1 <= BigDecimal.ZERO) throw IllegalArgumentException("Domain error: ln requires positive input")
                    BigDecimal.valueOf(ln(a1.toDouble()))
                }
                "sqrt" -> {
                    if (a1 < BigDecimal.ZERO) throw IllegalArgumentException("Domain error: square root of negative number")
                    a1.sqrt(MC)
                }
                "abs" -> a1.abs()
                "root" -> {
                    val target = a2 ?: throw IllegalArgumentException("Syntax error: root requires 2 arguments")
                    if (a1.compareTo(BigDecimal.ZERO) == 0) throw IllegalArgumentException("Domain error: root degree cannot be zero")
                    BigDecimal.valueOf(target.toDouble().pow(1.0 / a1.toDouble()))
                }
                else -> throw IllegalArgumentException("Unknown function: $fn")
            }
        }

        private fun computeTrig(fn: String, x: BigDecimal): BigDecimal {
            if (angleMode == AngleMode.DEG) {
                val rawMod = x.remainder(BigDecimal(360))
                val deg = if (rawMod < BigDecimal.ZERO) rawMod.add(BigDecimal(360)) else rawMod
                if (fn == "sin") {
                    if (deg.compareTo(BigDecimal.ZERO) == 0 || deg.compareTo(BigDecimal(180)) == 0) return BigDecimal.ZERO
                    if (deg.compareTo(BigDecimal(30)) == 0 || deg.compareTo(BigDecimal(150)) == 0) return BigDecimal("0.5")
                    if (deg.compareTo(BigDecimal(210)) == 0 || deg.compareTo(BigDecimal(330)) == 0) return BigDecimal("-0.5")
                    if (deg.compareTo(BigDecimal(90)) == 0) return BigDecimal.ONE
                    if (deg.compareTo(BigDecimal(270)) == 0) return BigDecimal("-1")
                } else if (fn == "cos") {
                    if (deg.compareTo(BigDecimal(90)) == 0 || deg.compareTo(BigDecimal(270)) == 0) return BigDecimal.ZERO
                    if (deg.compareTo(BigDecimal(60)) == 0 || deg.compareTo(BigDecimal(300)) == 0) return BigDecimal("0.5")
                    if (deg.compareTo(BigDecimal(120)) == 0 || deg.compareTo(BigDecimal(240)) == 0) return BigDecimal("-0.5")
                    if (deg.compareTo(BigDecimal.ZERO) == 0) return BigDecimal.ONE
                    if (deg.compareTo(BigDecimal(180)) == 0) return BigDecimal("-1")
                } else if (fn == "tan") {
                    if (deg.compareTo(BigDecimal(90)) == 0 || deg.compareTo(BigDecimal(270)) == 0) {
                        throw IllegalArgumentException("Domain error: tan is undefined at 90° / 270°")
                    }
                    if (deg.compareTo(BigDecimal.ZERO) == 0 || deg.compareTo(BigDecimal(180)) == 0) return BigDecimal.ZERO
                    if (deg.compareTo(BigDecimal(45)) == 0 || deg.compareTo(BigDecimal(225)) == 0) return BigDecimal.ONE
                    if (deg.compareTo(BigDecimal(135)) == 0 || deg.compareTo(BigDecimal(315)) == 0) return BigDecimal("-1")
                }
                val rad = deg.toDouble() * PI / 180.0
                return BigDecimal.valueOf(
                    when (fn) {
                        "sin" -> sin(rad)
                        "cos" -> cos(rad)
                        else -> tan(rad)
                    }
                )
            }
            val rad = x.toDouble()
            if (fn == "tan" && abs(cos(rad)) < 1e-15) {
                throw IllegalArgumentException("Domain error: tan is undefined at π/2 + kπ")
            }
            return BigDecimal.valueOf(
                when (fn) {
                    "sin" -> sin(rad)
                    "cos" -> cos(rad)
                    else -> tan(rad)
                }
            )
        }

        private fun computeInverseTrig(fn: String, x: BigDecimal): BigDecimal {
            val d = x.toDouble()
            if ((fn == "asin" || fn == "acos") && (d < -1.0 || d > 1.0)) {
                throw IllegalArgumentException("Domain error: $fn requires input in [-1, 1]")
            }
            val rad = when (fn) {
                "asin" -> asin(d)
                "acos" -> acos(d)
                else -> atan(d)
            }
            val out = if (angleMode == AngleMode.DEG) rad * 180.0 / PI else rad
            return BigDecimal.valueOf(out)
        }

        private fun factorial(n: BigDecimal): BigDecimal {
            if (n < BigDecimal.ZERO || n.stripTrailingZeros().scale() > 0) {
                throw IllegalArgumentException("Domain error: factorial requires a non-negative integer")
            }
            val intN = n.intValueExact()
            if (intN > 170) throw ArithmeticException("Overflow error: factorial exceeds limit (170!)")
            var res = BigDecimal.ONE
            for (k in 2..intN) {
                res = res.multiply(BigDecimal(k), MC)
            }
            return res
        }

        private fun permutation(n: BigDecimal, r: BigDecimal): BigDecimal {
            if (n < BigDecimal.ZERO || r < BigDecimal.ZERO ||
                n.stripTrailingZeros().scale() > 0 || r.stripTrailingZeros().scale() > 0
            ) {
                throw IllegalArgumentException("Domain error: nPr requires non-negative integers")
            }
            val nInt = n.intValueExact()
            val rInt = r.intValueExact()
            if (rInt > nInt) throw IllegalArgumentException("Domain error: r cannot exceed n in nPr")
            var res = BigDecimal.ONE
            for (k in nInt downTo (nInt - rInt + 1)) {
                res = res.multiply(BigDecimal(k), MC)
            }
            return res
        }

        private fun combination(n: BigDecimal, r: BigDecimal): BigDecimal {
            if (n < BigDecimal.ZERO || r < BigDecimal.ZERO ||
                n.stripTrailingZeros().scale() > 0 || r.stripTrailingZeros().scale() > 0
            ) {
                throw IllegalArgumentException("Domain error: nCr requires non-negative integers")
            }
            val nInt = n.intValueExact()
            val rInt = minOf(r.intValueExact(), nInt - r.intValueExact())
            if (r.intValueExact() > nInt) throw IllegalArgumentException("Domain error: r cannot exceed n in nCr")
            var res = BigDecimal.ONE
            for (k in 1..rInt) {
                res = res.multiply(BigDecimal(nInt - rInt + k), MC).divide(BigDecimal(k), MC)
            }
            return res
        }
    }
}
