package com.example.domain

import org.json.JSONObject
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

enum class SceneType {
    GRAPH,
    GEOMETRY,
    PHYSICS_VECTOR,
    CHEM_REACTION;

    companion object {
        fun fromRaw(raw: String?): SceneType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: GRAPH
    }
}

data class CoordinateBounds(
    val minX: Double = -6.0,
    val maxX: Double = 6.0,
    val minY: Double = -6.0,
    val maxY: Double = 6.0
)

sealed interface VisualElement {
    data class CurvePlot(
        val label: String,
        val expression: String,
        val points: List<Pair<Double, Double>>,
        val colorRole: String = "primary",
        val dashed: Boolean = false
    ) : VisualElement

    data class SegmentOrVector(
        val x1: Double,
        val y1: Double,
        val x2: Double,
        val y2: Double,
        val label: String = "",
        val isArrow: Boolean = false,
        val dashed: Boolean = false,
        val colorRole: String = "accent"
    ) : VisualElement

    data class PointMarker(
        val x: Double,
        val y: Double,
        val label: String,
        val colorRole: String = "highlight"
    ) : VisualElement

    data class CircleShape(
        val cx: Double,
        val cy: Double,
        val radius: Double,
        val label: String = "",
        val colorRole: String = "secondary"
    ) : VisualElement

    data class AngleArc(
        val cx: Double,
        val cy: Double,
        val radius: Double,
        val startDeg: Double,
        val sweepDeg: Double,
        val label: String = ""
    ) : VisualElement

    data class AnnotationNote(
        val x: Double,
        val y: Double,
        val title: String,
        val subtitle: String = ""
    ) : VisualElement
}

data class MontageStep(
    val stepNumber: Int,
    val stepTitle: String,
    val stepCaption: String,
    val formulaHighlight: String = "",
    val elements: List<VisualElement>
)

data class VisualSceneSpec(
    val sceneTitle: String,
    val sceneType: SceneType,
    val xAxisLabel: String = "x",
    val yAxisLabel: String = "y",
    val showGrid: Boolean = true,
    val bounds: CoordinateBounds = CoordinateBounds(),
    val steps: List<MontageStep>,
    val rawJson: String = ""
)

object VisualSceneParser {
    fun parse(jsonString: String): VisualSceneSpec? {
        if (jsonString.isBlank()) return null
        return try {
            val root = JSONObject(jsonString)
            val title = root.optString("sceneTitle", "Visual Explanation")
            val sceneType = SceneType.fromRaw(root.optString("sceneType", "GRAPH"))
            val xLabel = root.optString("xAxisLabel", "x")
            val yLabel = root.optString("yAxisLabel", "y")
            val showGrid = root.optBoolean("showGrid", true)

            val boundsObj = root.optJSONObject("bounds")
            val minX = boundsObj?.optDouble("minX", -6.0) ?: -6.0
            val maxX = boundsObj?.optDouble("maxX", 6.0) ?: 6.0
            val minY = boundsObj?.optDouble("minY", -6.0) ?: -6.0
            val maxY = boundsObj?.optDouble("maxY", 6.0) ?: 6.0
            val safeBounds = CoordinateBounds(
                minX = if (minX.isFinite() && minX < maxX) minX else -6.0,
                maxX = if (maxX.isFinite() && minX < maxX) maxX else 6.0,
                minY = if (minY.isFinite() && minY < maxY) minY else -6.0,
                maxY = if (maxY.isFinite() && minY < maxY) maxY else 6.0
            )

            val stepsArray = root.optJSONArray("steps") ?: return null
            val steps = mutableListOf<MontageStep>()
            for (i in 0 until stepsArray.length()) {
                val stepObj = stepsArray.optJSONObject(i) ?: continue
                val stepNum = stepObj.optInt("stepNumber", i + 1)
                val stepTitle = stepObj.optString("stepTitle", "Step ${i + 1}")
                val stepCaption = stepObj.optString("stepCaption", "")
                val formulaHighlight = stepObj.optString("formulaHighlight", "")
                val elementsArray = stepObj.optJSONArray("elements")
                val elements = mutableListOf<VisualElement>()
                if (elementsArray != null) {
                    for (j in 0 until elementsArray.length()) {
                        val el = elementsArray.optJSONObject(j) ?: continue
                        parseElement(el, safeBounds)?.let { elements.add(it) }
                    }
                }
                steps.add(
                    MontageStep(
                        stepNumber = stepNum,
                        stepTitle = stepTitle,
                        stepCaption = stepCaption,
                        formulaHighlight = formulaHighlight,
                        elements = elements
                    )
                )
            }
            if (steps.isEmpty()) return null
            VisualSceneSpec(
                sceneTitle = title,
                sceneType = sceneType,
                xAxisLabel = xLabel,
                yAxisLabel = yLabel,
                showGrid = showGrid,
                bounds = safeBounds,
                steps = steps,
                rawJson = jsonString
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun parseElement(obj: JSONObject, bounds: CoordinateBounds): VisualElement? {
        return when (obj.optString("kind").uppercase()) {
            "CURVE" -> {
                val label = obj.optString("label", "")
                val expr = obj.optString("expression", "")
                val colorRole = obj.optString("colorRole", "primary")
                val dashed = obj.optBoolean("dashed", false)
                val ptsArray = obj.optJSONArray("points")
                val parsedPoints = mutableListOf<Pair<Double, Double>>()
                if (ptsArray != null) {
                    for (k in 0 until ptsArray.length()) {
                        val pt = ptsArray.optJSONObject(k) ?: continue
                        val x = pt.optDouble("x", Double.NaN)
                        val y = pt.optDouble("y", Double.NaN)
                        if (x.isFinite() && y.isFinite()) {
                            parsedPoints.add(x to y)
                        }
                    }
                }
                val finalPoints = if (parsedPoints.size >= 2) {
                    parsedPoints
                } else {
                    sampleExpression(expr, bounds.minX, bounds.maxX)
                }
                if (finalPoints.isEmpty()) null
                else VisualElement.CurvePlot(label, expr, finalPoints, colorRole, dashed)
            }
            "SEGMENT", "VECTOR" -> {
                val x1 = obj.optDouble("x1", 0.0)
                val y1 = obj.optDouble("y1", 0.0)
                val x2 = obj.optDouble("x2", 1.0)
                val y2 = obj.optDouble("y2", 1.0)
                if (!x1.isFinite() || !y1.isFinite() || !x2.isFinite() || !y2.isFinite()) return null
                VisualElement.SegmentOrVector(
                    x1 = x1,
                    y1 = y1,
                    x2 = x2,
                    y2 = y2,
                    label = obj.optString("label", ""),
                    isArrow = obj.optString("kind").equals("VECTOR", ignoreCase = true) ||
                        obj.optBoolean("isArrow", false),
                    dashed = obj.optBoolean("dashed", false),
                    colorRole = obj.optString("colorRole", "accent")
                )
            }
            "POINT" -> {
                val x = obj.optDouble("x1", obj.optDouble("x", Double.NaN))
                val y = obj.optDouble("y1", obj.optDouble("y", Double.NaN))
                if (!x.isFinite() || !y.isFinite()) return null
                VisualElement.PointMarker(
                    x = x,
                    y = y,
                    label = obj.optString("label", ""),
                    colorRole = obj.optString("colorRole", "highlight")
                )
            }
            "CIRCLE" -> {
                val cx = obj.optDouble("x1", 0.0)
                val cy = obj.optDouble("y1", 0.0)
                val r = obj.optDouble("radius", 1.0)
                if (!cx.isFinite() || !cy.isFinite() || !r.isFinite() || r <= 0.0) return null
                VisualElement.CircleShape(
                    cx = cx,
                    cy = cy,
                    radius = r,
                    label = obj.optString("label", ""),
                    colorRole = obj.optString("colorRole", "secondary")
                )
            }
            "ANGLE" -> {
                val cx = obj.optDouble("x1", 0.0)
                val cy = obj.optDouble("y1", 0.0)
                val r = obj.optDouble("radius", 1.0)
                val start = obj.optDouble("startDeg", 0.0)
                val sweep = obj.optDouble("sweepDeg", 45.0)
                if (!cx.isFinite() || !cy.isFinite() || !r.isFinite()) return null
                VisualElement.AngleArc(
                    cx = cx,
                    cy = cy,
                    radius = r,
                    startDeg = start,
                    sweepDeg = sweep,
                    label = obj.optString("label", "")
                )
            }
            "NOTE" -> {
                val x = obj.optDouble("x1", 0.0)
                val y = obj.optDouble("y1", 0.0)
                VisualElement.AnnotationNote(
                    x = if (x.isFinite()) x else 0.0,
                    y = if (y.isFinite()) y else 0.0,
                    title = obj.optString("label", ""),
                    subtitle = obj.optString("expression", "")
                )
            }
            else -> null
        }
    }

    private fun sampleExpression(expr: String, minX: Double, maxX: Double): List<Pair<Double, Double>> {
        if (expr.isBlank()) return emptyList()
        val cleaned = expr.substringAfter("=").trim()
        val steps = 80
        val dx = (maxX - minX) / steps
        val pts = mutableListOf<Pair<Double, Double>>()
        for (i in 0..steps) {
            val x = minX + i * dx
            val y = MathExprEvaluator.evaluate(cleaned, x)
            if (y != null && y.isFinite() && abs(y) < 1000.0) {
                pts.add(x to y)
            }
        }
        return pts
    }
}

/**
 * Lightweight recursive-descent math expression evaluator supporting +, -, *, /, ^,
 * parentheses, constants (pi, e), and functions (sin, cos, tan, sqrt, abs, ln, exp).
 */
object MathExprEvaluator {
    fun evaluate(expression: String, xValue: Double): Double? {
        return try {
            val parser = Parser(expression.replace(" ", "").lowercase(), xValue)
            val result = parser.parseExpression()
            if (parser.isAtEnd()) result else null
        } catch (_: Exception) {
            null
        }
    }

    private class Parser(private val s: String, private val xValue: Double) {
        private var pos = 0

        fun isAtEnd(): Boolean = pos >= s.length

        private fun peek(): Char? = if (pos < s.length) s[pos] else null

        fun parseExpression(): Double {
            var x = parseTerm()
            while (true) {
                when (peek()) {
                    '+' -> { pos++; x += parseTerm() }
                    '-' -> { pos++; x -= parseTerm() }
                    else -> return x
                }
            }
        }

        private fun parseTerm(): Double {
            var x = parseFactor()
            while (true) {
                val c = peek()
                when {
                    c == '*' -> { pos++; x *= parseFactor() }
                    c == '/' -> { pos++; x /= parseFactor() }
                    // Implicit multiplication like 2x or 3(x+1)
                    c == 'x' || c == '(' || (c != null && c.isLetter()) -> {
                        x *= parseFactor()
                    }
                    else -> return x
                }
            }
        }

        private fun parseFactor(): Double {
            var x = parseUnary()
            if (peek() == '^') {
                pos++
                x = x.pow(parseFactor())
            }
            return x
        }

        private fun parseUnary(): Double {
            return when (peek()) {
                '+' -> { pos++; parseUnary() }
                '-' -> { pos++; -parseUnary() }
                else -> parsePrimary()
            }
        }

        private fun parsePrimary(): Double {
            val c = peek() ?: throw IllegalArgumentException("Unexpected end")
            if (c == '(') {
                pos++
                val v = parseExpression()
                if (peek() == ')') pos++
                return v
            }
            if (c.isDigit() || c == '.') {
                val start = pos
                while (peek()?.let { it.isDigit() || it == '.' } == true) pos++
                return s.substring(start, pos).toDouble()
            }
            if (c.isLetter()) {
                val start = pos
                while (peek()?.isLetter() == true) pos++
                val name = s.substring(start, pos)
                return when (name) {
                    "x" -> xValue
                    "pi" -> Math.PI
                    "e" -> Math.E
                    else -> {
                        val arg = if (peek() == '(') {
                            pos++
                            val inner = parseExpression()
                            if (peek() == ')') pos++
                            inner
                        } else {
                            parseFactor()
                        }
                        when (name) {
                            "sin" -> sin(arg)
                            "cos" -> cos(arg)
                            "tan" -> tan(arg)
                            "sqrt" -> sqrt(arg)
                            "abs" -> abs(arg)
                            "ln" -> ln(arg)
                            "exp" -> exp(arg)
                            else -> throw IllegalArgumentException("Unknown fn: $name")
                        }
                    }
                }
            }
            throw IllegalArgumentException("Unexpected char: $c")
        }
    }
}
