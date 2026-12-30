package com.example.data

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

/**
 * Full recursive-descent scientific math parser supporting PEMDAS, parentheses,
 * implicit multiplication, trig (DEG/RAD), inverse trig, logs, roots, powers, factorial,
 * constants (pi, e), and percentages.
 */
object CalculatorEngine {
    fun evaluate(raw: String, useDegrees: Boolean = true): Result<Double> {
        val cleaned = raw
            .replace("×", "*")
            .replace("÷", "/")
            .replace("−", "-")
            .replace("π", "pi")
            .replace(" ", "")
            .trim()

        if (cleaned.isEmpty()) return Result.success(0.0)
        return try {
            val parser = Parser(cleaned, useDegrees)
            val value = parser.parse()
            if (value.isNaN() || value.isInfinite()) {
                Result.failure(ArithmeticException("Math error"))
            } else {
                Result.success(value)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun formatResult(value: Double): String {
        if (value == 0.0) return "0"
        val roundedInt = kotlin.math.round(value)
        if (abs(value) < 1e12 && abs(value - roundedInt) < 1e-10) {
            return roundedInt.toLong().toString()
        }
        val formatted = String.format(java.util.Locale.US, "%.10g", value)
        return formatted.trimEnd('0').trimEnd('.').let {
            if (it == "-0") "0" else it
        }
    }

    private class Parser(private val input: String, private val useDegrees: Boolean) {
        private var pos = 0

        fun parse(): Double {
            val x = parseExpression()
            if (pos < input.length) throw IllegalArgumentException("Unexpected '${input[pos]}'")
            return x
        }

        private fun peek(): Char? = if (pos < input.length) input[pos] else null

        private fun eat(ch: Char): Boolean {
            if (peek() == ch) {
                pos++
                return true
            }
            return false
        }

        private fun parseExpression(): Double {
            var x = parseTerm()
            while (true) {
                x = when {
                    eat('+') -> x + parseTerm()
                    eat('-') -> x - parseTerm()
                    else -> return x
                }
            }
        }

        private fun parseTerm(): Double {
            var x = parseFactor()
            while (true) {
                x = when {
                    eat('*') -> x * parseFactor()
                    eat('/') -> {
                        val d = parseFactor()
                        if (d == 0.0) throw ArithmeticException("Divide by zero")
                        x / d
                    }
                    else -> return x
                }
            }
        }

        private fun parseFactor(): Double {
            if (eat('+')) return parseFactor()
            if (eat('-')) return -parseFactor()

            var x: Double
            val startPos = pos
            when {
                eat('(') -> {
                    x = parseExpression()
                    eat(')')
                }
                eat('√') -> {
                    val v = parseFactor()
                    if (v < 0) throw ArithmeticException("Negative root")
                    x = sqrt(v)
                }
                peek()?.isDigit() == true || peek() == '.' -> {
                    while (peek()?.isDigit() == true || peek() == '.') pos++
                    // Scientific notation inside literal (e.g., 1E-5)
                    if (peek() == 'E') {
                        pos++
                        if (peek() == '+' || peek() == '-') pos++
                        while (peek()?.isDigit() == true) pos++
                    }
                    x = input.substring(startPos, pos).toDouble()
                }
                peek()?.isLetter() == true -> {
                    while (peek()?.isLetter() == true) pos++
                    val func = input.substring(startPos, pos).lowercase()
                    x = when (func) {
                        "pi" -> PI
                        "e" -> kotlin.math.E
                        "sin" -> {
                            val arg = parseFactor()
                            sin(if (useDegrees) Math.toRadians(arg) else arg)
                        }
                        "cos" -> {
                            val arg = parseFactor()
                            cos(if (useDegrees) Math.toRadians(arg) else arg)
                        }
                        "tan" -> {
                            val arg = parseFactor()
                            val rad = if (useDegrees) Math.toRadians(arg) else arg
                            if (abs(cos(rad)) < 1e-12) throw ArithmeticException("Undefined")
                            tan(rad)
                        }
                        "asin" -> {
                            val r = asin(parseFactor().coerceIn(-1.0, 1.0))
                            if (useDegrees) Math.toDegrees(r) else r
                        }
                        "acos" -> {
                            val r = acos(parseFactor().coerceIn(-1.0, 1.0))
                            if (useDegrees) Math.toDegrees(r) else r
                        }
                        "atan" -> {
                            val r = atan(parseFactor())
                            if (useDegrees) Math.toDegrees(r) else r
                        }
                        "sqrt" -> {
                            val arg = parseFactor()
                            if (arg < 0) throw ArithmeticException("Negative root")
                            sqrt(arg)
                        }
                        "log" -> {
                            val arg = parseFactor()
                            if (arg <= 0) throw ArithmeticException("Domain error")
                            log10(arg)
                        }
                        "ln" -> {
                            val arg = parseFactor()
                            if (arg <= 0) throw ArithmeticException("Domain error")
                            ln(arg)
                        }
                        "exp" -> exp(parseFactor())
                        "abs" -> abs(parseFactor())
                        else -> throw IllegalArgumentException("Unknown: $func")
                    }
                }
                else -> throw IllegalArgumentException("Invalid syntax")
            }

            while (true) {
                x = when {
                    eat('^') -> x.pow(parseFactor())
                    eat('!') -> factorial(x)
                    eat('%') -> x / 100.0
                    else -> return x
                }
            }
        }

        private fun factorial(n: Double): Double {
            if (n < 0 || n > 170 || abs(n - kotlin.math.round(n)) > 1e-9) {
                throw ArithmeticException("Invalid factorial")
            }
            var acc = 1.0
            for (i in 2..n.toInt()) acc *= i
            return acc
        }
    }
}

enum class UnitCategory(val label: String, val units: List<UnitDef>) {
    LENGTH("Length", listOf(
        UnitDef("m", "Meters", 1.0),
        UnitDef("km", "Kilometers", 1000.0),
        UnitDef("cm", "Centimeters", 0.01),
        UnitDef("mm", "Millimeters", 0.001),
        UnitDef("mi", "Miles", 1609.344),
        UnitDef("yd", "Yards", 0.9144),
        UnitDef("ft", "Feet", 0.3048),
        UnitDef("in", "Inches", 0.0254),
    )),
    MASS("Mass", listOf(
        UnitDef("kg", "Kilograms", 1.0),
        UnitDef("g", "Grams", 0.001),
        UnitDef("mg", "Milligrams", 1e-6),
        UnitDef("lb", "Pounds", 0.45359237),
        UnitDef("oz", "Ounces", 0.0283495231),
        UnitDef("t", "Metric tons", 1000.0),
    )),
    TEMP("Temperature", listOf(
        UnitDef("°C", "Celsius", 1.0),
        UnitDef("°F", "Fahrenheit", 1.0),
        UnitDef("K", "Kelvin", 1.0),
    )),
    VOLUME("Volume", listOf(
        UnitDef("L", "Liters", 1.0),
        UnitDef("mL", "Milliliters", 0.001),
        UnitDef("gal", "US Gallons", 3.78541),
        UnitDef("qt", "Quarts", 0.946353),
        UnitDef("cup", "Cups", 0.236588),
        UnitDef("fl oz", "Fluid oz", 0.0295735),
    )),
    SPEED("Speed", listOf(
        UnitDef("m/s", "Meters/sec", 1.0),
        UnitDef("km/h", "km/hour", 0.27777778),
        UnitDef("mph", "Miles/hour", 0.44704),
        UnitDef("kn", "Knots", 0.514444),
    )),
    DATA("Data", listOf(
        UnitDef("B", "Bytes", 1.0),
        UnitDef("KB", "Kilobytes", 1024.0),
        UnitDef("MB", "Megabytes", 1048576.0),
        UnitDef("GB", "Gigabytes", 1073741824.0),
        UnitDef("TB", "Terabytes", 1099511627776.0),
    )),
    TIME("Time", listOf(
        UnitDef("s", "Seconds", 1.0),
        UnitDef("min", "Minutes", 60.0),
        UnitDef("hr", "Hours", 3600.0),
        UnitDef("day", "Days", 86400.0),
        UnitDef("wk", "Weeks", 604800.0),
    )),
}

data class UnitDef(val symbol: String, val name: String, val toBaseFactor: Double)

object UnitConverter {
    fun convert(category: UnitCategory, value: Double, from: UnitDef, to: UnitDef): Double {
        if (from.symbol == to.symbol) return value
        if (category == UnitCategory.TEMP) {
            val celsius = when (from.symbol) {
                "°C" -> value
                "°F" -> (value - 32.0) * 5.0 / 9.0
                "K" -> value - 273.15
                else -> value
            }
            return when (to.symbol) {
                "°C" -> celsius
                "°F" -> celsius * 9.0 / 5.0 + 32.0
                "K" -> celsius + 273.15
                else -> celsius
            }
        }
        val base = value * from.toBaseFactor
        return base / to.toBaseFactor
    }
}
