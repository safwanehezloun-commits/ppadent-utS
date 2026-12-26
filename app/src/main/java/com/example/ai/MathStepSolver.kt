package com.example.ai

import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sqrt

data class MathSolutionResult(
    val title: String,
    val steps: List<String>,
    val finalAnswer: String,
    val isSolved: Boolean
)

/**
 * Deterministic, safe step-by-step solver for arithmetic, linear & quadratic equations,
 * percentages, and core physics formulas. Uses no dynamic code evaluation.
 */
object MathStepSolver {

    fun trySolve(rawInput: String): MathSolutionResult? {
        val cleaned = normalizeMathText(rawInput)
        if (cleaned.isBlank()) return null

        solvePhysics(cleaned)?.let { return it }
        solvePercentage(cleaned)?.let { return it }
        if (cleaned.contains("=")) {
            solveQuadratic(cleaned)?.let { return it }
            solveLinear(cleaned)?.let { return it }
        }
        return solveArithmetic(cleaned)
    }

    private fun normalizeMathText(input: String): String {
        val arabicDigits = mapOf(
            '٠' to '0', '١' to '1', '٢' to '2', '٣' to '3', '٤' to '4',
            '٥' to '5', '٦' to '6', '٧' to '7', '٨' to '8', '٩' to '9',
            '×' to '*', '÷' to '/', '−' to '-', '–' to '-', '²' to '2',
            'س' to 'x', 'ص' to 'y', '٫' to '.', '،' to ','
        )
        val sb = StringBuilder()
        for (ch in input) {
            if (ch == '²') {
                sb.append("^2")
            } else {
                sb.append(arabicDigits[ch] ?: ch)
            }
        }
        return sb.toString()
            .replace(Regex("(?i)احسب|حل المعادلة|حل|solve|calculate"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun solveQuadratic(input: String): MathSolutionResult? {
        val compact = input.replace(" ", "").lowercase()
        val match = Regex("^([+-]?\\d*(?:\\.\\d+)?)x\\^2([+-]\\d*(?:\\.\\d+)?)?x?([+-]\\d+(?:\\.\\d+)?)?=0$").find(compact)
            ?: return null

        val aStr = match.groupValues[1]
        val a = parseCoeff(aStr)
        if (abs(a) < 1e-12) return null

        // Re-extract b and c accurately from LHS
        val lhs = compact.substringBefore("=")
        val afterX2 = lhs.substringAfter("x^2")
        val b: Double
        val c: Double
        if (afterX2.contains("x")) {
            val bPart = afterX2.substringBefore("x")
            b = parseCoeff(bPart)
            val cPart = afterX2.substringAfter("x")
            c = if (cPart.isBlank()) 0.0 else cPart.toDoubleOrNull() ?: return null
        } else {
            b = 0.0
            c = if (afterX2.isBlank()) 0.0 else afterX2.toDoubleOrNull() ?: return null
        }

        val delta = b * b - 4 * a * c
        val steps = mutableListOf(
            "1. نحدد المعاملات في المعادلة التربيعية: a = ${fmt(a)}، b = ${fmt(b)}، c = ${fmt(c)}",
            "2. نحسب المميز: Δ = b² - 4ac = (${fmt(b)})² - 4(${fmt(a)})(${fmt(c)}) = ${fmt(delta)}"
        )

        return when {
            delta > 1e-12 -> {
                val sqrtD = sqrt(delta)
                val x1 = (-b + sqrtD) / (2 * a)
                val x2 = (-b - sqrtD) / (2 * a)
                steps += "3. بما أن Δ > 0 يوجد جذران حقيقيان مختلفان: √Δ = ${fmt(sqrtD)}"
                steps += "4. x₁ = (-b + √Δ) / (2a) = ${fmt(x1)}"
                steps += "5. x₂ = (-b - √Δ) / (2a) = ${fmt(x2)}"
                MathSolutionResult(
                    title = "حل معادلة من الدرجة الثانية",
                    steps = steps,
                    finalAnswer = "x₁ = ${fmt(x1)} ، x₂ = ${fmt(x2)}",
                    isSolved = true
                )
            }
            abs(delta) <= 1e-12 -> {
                val x = -b / (2 * a)
                steps += "3. بما أن Δ = 0 يوجد حل حقيقي مضاعف واحد: x = -b / (2a) = ${fmt(x)}"
                MathSolutionResult(
                    title = "حل معادلة من الدرجة الثانية",
                    steps = steps,
                    finalAnswer = "x = ${fmt(x)}",
                    isSolved = true
                )
            }
            else -> {
                val real = -b / (2 * a)
                val imag = sqrt(abs(delta)) / (2 * a)
                steps += "3. بما أن Δ < 0 لا توجد حلول حقيقية، والحلول مركبة."
                MathSolutionResult(
                    title = "حل معادلة من الدرجة الثانية",
                    steps = steps,
                    finalAnswer = "x = ${fmt(real)} ± ${fmt(imag)}i",
                    isSolved = true
                )
            }
        }
    }

    private fun solveLinear(input: String): MathSolutionResult? {
        val compact = input.replace(" ", "").lowercase()
        if (compact.contains("x^2")) return null
        val match = Regex("^([+-]?\\d*(?:\\.\\d+)?)x([+-]\\d+(?:\\.\\d+)?)?=([+-]?\\d+(?:\\.\\d+)?)$").find(compact)
            ?: return null

        val a = parseCoeff(match.groupValues[1])
        val b = if (match.groupValues[2].isBlank()) 0.0 else match.groupValues[2].toDoubleOrNull() ?: return null
        val c = match.groupValues[3].toDoubleOrNull() ?: return null
        if (abs(a) < 1e-12) return null

        val rhs = c - b
        val x = rhs / a
        val steps = mutableListOf(
            "1. نكتب المعادلة بصورتها القياسية: ${fmt(a)}x ${if (b >= 0) "+ ${fmt(b)}" else "- ${fmt(abs(b))}"} = ${fmt(c)}",
            "2. ننقل الحد الثابت إلى الطرف الآخر: ${fmt(a)}x = ${fmt(c)} ${if (b >= 0) "- ${fmt(b)}" else "+ ${fmt(abs(b))}"} = ${fmt(rhs)}",
            "3. نقسم الطرفين على معامل المجهول (${fmt(a)}): x = ${fmt(rhs)} / ${fmt(a)} = ${fmt(x)}",
            "4. التحقق: ${fmt(a)} × ${fmt(x)} ${if (b >= 0) "+ ${fmt(b)}" else "- ${fmt(abs(b))}"} = ${fmt(a * x + b)}"
        )
        return MathSolutionResult(
            title = "حل معادلة خطية",
            steps = steps,
            finalAnswer = "x = ${fmt(x)}",
            isSolved = true
        )
    }

    private fun solvePercentage(input: String): MathSolutionResult? {
        val match = Regex("(\\d+(?:\\.\\d+)?)\\s*%\\s*(?:من|of|\\*)\\s*(\\d+(?:\\.\\d+)?)", RegexOption.IGNORE_CASE).find(input)
            ?: return null
        val pct = match.groupValues[1].toDoubleOrNull() ?: return null
        val base = match.groupValues[2].toDoubleOrNull() ?: return null
        val ans = (pct / 100.0) * base
        return MathSolutionResult(
            title = "حساب النسبة المئوية",
            steps = listOf(
                "1. نحول النسبة المئوية إلى عدد عشري: ${fmt(pct)}% = ${fmt(pct / 100.0)}",
                "2. نضرب الناتج في القيمة الكلية: ${fmt(pct / 100.0)} × ${fmt(base)} = ${fmt(ans)}"
            ),
            finalAnswer = fmt(ans),
            isSolved = true
        )
    }

    private fun solvePhysics(input: String): MathSolutionResult? {
        val lower = input.lowercase()
        val mVal = Regex("\\bm\\s*=\\s*(\\d+(?:\\.\\d+)?)").find(lower)?.groupValues?.get(1)?.toDoubleOrNull()
        val aVal = Regex("\\ba\\s*=\\s*(\\d+(?:\\.\\d+)?)").find(lower)?.groupValues?.get(1)?.toDoubleOrNull()
        if (mVal != null && aVal != null) {
            val f = mVal * aVal
            return MathSolutionResult(
                title = "قانون نيوتن الثاني (القوة)",
                steps = listOf(
                    "1. المعطيات: الكتلة m = ${fmt(mVal)} kg، التسارع a = ${fmt(aVal)} m/s²",
                    "2. القانون: F = m × a",
                    "3. التعويض: F = ${fmt(mVal)} × ${fmt(aVal)} = ${fmt(f)} N"
                ),
                finalAnswer = "F = ${fmt(f)} N",
                isSolved = true
            )
        }
        val dVal = Regex("\\bd\\s*=\\s*(\\d+(?:\\.\\d+)?)").find(lower)?.groupValues?.get(1)?.toDoubleOrNull()
        val tVal = Regex("\\bt\\s*=\\s*(\\d+(?:\\.\\d+)?)").find(lower)?.groupValues?.get(1)?.toDoubleOrNull()
        if (dVal != null && tVal != null && abs(tVal) > 1e-12) {
            val v = dVal / tVal
            return MathSolutionResult(
                title = "حساب السرعة المتوسطة",
                steps = listOf(
                    "1. المعطيات: المسافة d = ${fmt(dVal)} m، الزمن t = ${fmt(tVal)} s",
                    "2. القانون: v = d / t",
                    "3. التعويض: v = ${fmt(dVal)} / ${fmt(tVal)} = ${fmt(v)} m/s"
                ),
                finalAnswer = "v = ${fmt(v)} m/s",
                isSolved = true
            )
        }
        val iVal = Regex("\\bi\\s*=\\s*(\\d+(?:\\.\\d+)?)").find(lower)?.groupValues?.get(1)?.toDoubleOrNull()
        val rVal = Regex("\\br\\s*=\\s*(\\d+(?:\\.\\d+)?)").find(lower)?.groupValues?.get(1)?.toDoubleOrNull()
        if (iVal != null && rVal != null) {
            val v = iVal * rVal
            return MathSolutionResult(
                title = "قانون أوم (فرق الجهد)",
                steps = listOf(
                    "1. المعطيات: التيار I = ${fmt(iVal)} A، المقاومة R = ${fmt(rVal)} Ω",
                    "2. القانون: V = I × R",
                    "3. التعويض: V = ${fmt(iVal)} × ${fmt(rVal)} = ${fmt(v)} V"
                ),
                finalAnswer = "V = ${fmt(v)} V",
                isSolved = true
            )
        }
        return null
    }

    private fun solveArithmetic(input: String): MathSolutionResult? {
        val expr = input.replace(" ", "")
        if (!Regex("^[0-9+\\-*/^().]+$").matches(expr)) return null
        if (!expr.any { it in "+-*/^" }) return null
        return runCatching {
            val parser = ExprParser(expr)
            val value = parser.parseExpression()
            if (parser.pos != expr.length || value.isNaN() || value.isInfinite()) return null
            MathSolutionResult(
                title = "تبسيط وحساب تعبير رياضي",
                steps = listOf(
                    "1. التعبير الأصلي: $expr",
                    "2. نطبق أولوية العمليات (الأقواس ← الأسس ← الضرب والقسمة ← الجمع والطرح).",
                    "3. الناتج النهائي بعد الحساب: ${fmt(value)}"
                ),
                finalAnswer = fmt(value),
                isSolved = true
            )
        }.getOrNull()
    }

    private fun parseCoeff(raw: String): Double = when (raw) {
        "", "+" -> 1.0
        "-" -> -1.0
        else -> raw.toDoubleOrNull() ?: 1.0
    }

    private fun fmt(v: Double): String {
        val rounded = kotlin.math.round(v * 10_000.0) / 10_000.0
        return if (abs(rounded - rounded.toLong()) < 1e-9) {
            rounded.toLong().toString()
        } else {
            rounded.toString()
        }
    }

    private class ExprParser(private val s: String) {
        var pos = 0

        fun parseExpression(): Double {
            var x = parseTerm()
            while (pos < s.length) {
                when (s[pos]) {
                    '+' -> { pos++; x += parseTerm() }
                    '-' -> { pos++; x -= parseTerm() }
                    else -> return x
                }
            }
            return x
        }

        private fun parseTerm(): Double {
            var x = parsePower()
            while (pos < s.length) {
                when (s[pos]) {
                    '*' -> { pos++; x *= parsePower() }
                    '/' -> {
                        pos++
                        val d = parsePower()
                        if (abs(d) < 1e-12) return Double.NaN
                        x /= d
                    }
                    else -> return x
                }
            }
            return x
        }

        private fun parsePower(): Double {
            val base = parseFactor()
            if (pos < s.length && s[pos] == '^') {
                pos++
                return base.pow(parsePower())
            }
            return base
        }

        private fun parseFactor(): Double {
            if (pos < s.length && s[pos] == '+') { pos++; return parseFactor() }
            if (pos < s.length && s[pos] == '-') { pos++; return -parseFactor() }
            if (pos < s.length && s[pos] == '(') {
                pos++
                val v = parseExpression()
                if (pos < s.length && s[pos] == ')') pos++
                return v
            }
            val start = pos
            while (pos < s.length && (s[pos].isDigit() || s[pos] == '.')) pos++
            if (start == pos) return Double.NaN
            return s.substring(start, pos).toDoubleOrNull() ?: Double.NaN
        }
    }
}
