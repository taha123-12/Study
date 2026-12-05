package com.example.ui.canvas

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.NavigateBefore
import androidx.compose.material.icons.automirrored.filled.NavigateNext
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.CoordinateBounds
import com.example.domain.VisualElement
import com.example.domain.VisualSceneSpec
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.delay
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun InteractiveVisualCanvasCard(
    scene: VisualSceneSpec,
    modifier: Modifier = Modifier
) {
    val totalSteps = scene.steps.size.coerceAtLeast(1)
    var currentStepIndex by remember(scene) { mutableIntStateOf(0) }
    var isPlaying by remember(scene) { mutableStateOf(true) }
    var zoomScale by remember(scene) { mutableFloatStateOf(1f) }
    var panOffset by remember(scene) { mutableStateOf(Offset.Zero) }
    val stepReveal = remember(scene) { Animatable(0f) }

    LaunchedEffect(scene, currentStepIndex) {
        stepReveal.snapTo(0f)
        stepReveal.animateTo(1f, animationSpec = tween(durationMillis = 520))
    }

    LaunchedEffect(scene, isPlaying, currentStepIndex) {
        if (isPlaying && totalSteps > 1) {
            delay(2600L)
            if (currentStepIndex < totalSteps - 1) {
                currentStepIndex += 1
            } else {
                isPlaying = false
            }
        }
    }

    val colorPrimary = MaterialTheme.colorScheme.secondary
    val colorSecondary = MaterialTheme.colorScheme.primary
    val colorAccent = MaterialTheme.colorScheme.tertiary
    val colorHighlight = MaterialTheme.colorScheme.error
    val colorGrid = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
    val colorAxis = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)
    val colorLabel = MaterialTheme.colorScheme.onSurface
    val boardBackground = MaterialTheme.colorScheme.surface

    val activeStep = scene.steps.getOrNull(currentStepIndex)

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("visual_canvas_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = scene.sceneTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${scene.sceneType.name.replace('_', ' ')} • Step ${currentStepIndex + 1} of $totalSteps",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { zoomScale = (zoomScale * 0.85f).coerceIn(0.6f, 3.5f) },
                        modifier = Modifier.testTag("canvas_zoom_out")
                    ) {
                        Icon(Icons.Default.ZoomOut, contentDescription = "Zoom out diagram")
                    }
                    IconButton(
                        onClick = { zoomScale = (zoomScale * 1.2f).coerceIn(0.6f, 3.5f) },
                        modifier = Modifier.testTag("canvas_zoom_in")
                    ) {
                        Icon(Icons.Default.ZoomIn, contentDescription = "Zoom in diagram")
                    }
                    IconButton(
                        onClick = {
                            zoomScale = 1f
                            panOffset = Offset.Zero
                        },
                        modifier = Modifier.testTag("canvas_reset_view")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Reset diagram view")
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(270.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(boardBackground)
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                    .pointerInput(scene) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            zoomScale = (zoomScale * zoom).coerceIn(0.6f, 3.5f)
                            panOffset += pan
                        }
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val mapper = ViewportMapper(
                        bounds = scene.bounds,
                        canvasSize = size,
                        zoom = zoomScale,
                        pan = panOffset
                    )

                    if (scene.showGrid) {
                        drawCoordinateGrid(mapper, scene.xAxisLabel, scene.yAxisLabel, colorGrid, colorAxis, colorLabel)
                    }

                    val visibleSteps = scene.steps.take(currentStepIndex + 1)
                    visibleSteps.forEachIndexed { idx, step ->
                        val isLatest = idx == currentStepIndex
                        val progress = if (isLatest) stepReveal.value else 1f
                        val alphaScale = if (isLatest) 1f else 0.72f
                        step.elements.forEach { element ->
                            val resolvedColor = when (elementColorRole(element)) {
                                "secondary" -> colorSecondary
                                "accent" -> colorAccent
                                "highlight" -> colorHighlight
                                else -> colorPrimary
                            }.copy(alpha = alphaScale)

                            drawVisualElement(
                                element = element,
                                mapper = mapper,
                                color = resolvedColor,
                                labelColor = colorLabel.copy(alpha = alphaScale),
                                progress = progress
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Montage playback controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalIconButton(
                    onClick = {
                        if (!isPlaying && currentStepIndex >= totalSteps - 1) {
                            currentStepIndex = 0
                        }
                        isPlaying = !isPlaying
                    },
                    modifier = Modifier.testTag("canvas_play_pause_button")
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isPlaying) "Pause montage" else "Play montage"
                    )
                }

                IconButton(
                    onClick = {
                        isPlaying = false
                        if (currentStepIndex > 0) currentStepIndex -= 1
                    },
                    enabled = currentStepIndex > 0,
                    modifier = Modifier.testTag("canvas_prev_step_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.NavigateBefore, contentDescription = "Previous step")
                }

                if (totalSteps > 1) {
                    Slider(
                        value = currentStepIndex.toFloat(),
                        onValueChange = {
                            isPlaying = false
                            currentStepIndex = it.roundToInt().coerceIn(0, totalSteps - 1)
                        },
                        valueRange = 0f..(totalSteps - 1).toFloat(),
                        steps = (totalSteps - 2).coerceAtLeast(0),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("canvas_step_slider")
                    )
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }

                IconButton(
                    onClick = {
                        isPlaying = false
                        if (currentStepIndex < totalSteps - 1) currentStepIndex += 1
                    },
                    enabled = currentStepIndex < totalSteps - 1,
                    modifier = Modifier.testTag("canvas_next_step_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.NavigateNext, contentDescription = "Next step")
                }
            }

            if (activeStep != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "${activeStep.stepNumber}. ${activeStep.stepTitle}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (activeStep.formulaHighlight.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.tertiaryContainer
                            ) {
                                Text(
                                    text = activeStep.formulaHighlight,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        if (activeStep.stepCaption.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = activeStep.stepCaption,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

private class ViewportMapper(
    private val bounds: CoordinateBounds,
    private val canvasSize: Size,
    private val zoom: Float,
    private val pan: Offset
) {
    private val pad = 36f
    private val usableW = max(1f, canvasSize.width - pad * 2)
    private val usableH = max(1f, canvasSize.height - pad * 2)
    private val spanX = max(0.001, bounds.maxX - bounds.minX)
    private val spanY = max(0.001, bounds.maxY - bounds.minY)
    private val centerScreen = Offset(canvasSize.width / 2f, canvasSize.height / 2f)

    fun toScreen(x: Double, y: Double): Offset {
        val normX = ((x - bounds.minX) / spanX).toFloat()
        val normY = ((bounds.maxY - y) / spanY).toFloat()
        val baseX = pad + normX * usableW
        val baseY = pad + normY * usableH
        return Offset(
            x = centerScreen.x + (baseX - centerScreen.x) * zoom + pan.x,
            y = centerScreen.y + (baseY - centerScreen.y) * zoom + pan.y
        )
    }

    fun scaleLengthX(dx: Double): Float = ((dx / spanX) * usableW * zoom).toFloat()
    fun scaleLengthY(dy: Double): Float = ((dy / spanY) * usableH * zoom).toFloat()
    fun visibleBounds(): CoordinateBounds = bounds
}

private fun elementColorRole(element: VisualElement): String = when (element) {
    is VisualElement.CurvePlot -> element.colorRole
    is VisualElement.SegmentOrVector -> element.colorRole
    is VisualElement.PointMarker -> element.colorRole
    is VisualElement.CircleShape -> element.colorRole
    is VisualElement.AngleArc -> "accent"
    is VisualElement.AnnotationNote -> "secondary"
}

private fun DrawScope.drawCoordinateGrid(
    mapper: ViewportMapper,
    xLabel: String,
    yLabel: String,
    gridColor: Color,
    axisColor: Color,
    labelColor: Color
) {
    val b = mapper.visibleBounds()
    val stepX = niceStep((b.maxX - b.minX) / 6.0)
    val stepY = niceStep((b.maxY - b.minY) / 6.0)

    var gx = kotlin.math.ceil(b.minX / stepX) * stepX
    while (gx <= b.maxX) {
        val p1 = mapper.toScreen(gx, b.minY)
        val p2 = mapper.toScreen(gx, b.maxY)
        drawLine(gridColor, p1, p2, strokeWidth = 1.2f)
        gx += stepX
    }

    var gy = kotlin.math.ceil(b.minY / stepY) * stepY
    while (gy <= b.maxY) {
        val p1 = mapper.toScreen(b.minX, gy)
        val p2 = mapper.toScreen(b.maxX, gy)
        drawLine(gridColor, p1, p2, strokeWidth = 1.2f)
        gy += stepY
    }

    // Draw X axis if 0 is within range (or along bottom)
    val axisY = if (0.0 in b.minY..b.maxY) 0.0 else b.minY
    val xStart = mapper.toScreen(b.minX, axisY)
    val xEnd = mapper.toScreen(b.maxX, axisY)
    drawLine(axisColor, xStart, xEnd, strokeWidth = 2.6f)

    // Draw Y axis if 0 is within range (or along left)
    val axisX = if (0.0 in b.minX..b.maxX) 0.0 else b.minX
    val yStart = mapper.toScreen(axisX, b.minY)
    val yEnd = mapper.toScreen(axisX, b.maxY)
    drawLine(axisColor, yStart, yEnd, strokeWidth = 2.6f)

    drawTextLabel(xLabel, Offset(xEnd.x - 16f, xEnd.y - 10f), axisColor, 26f)
    drawTextLabel(yLabel, Offset(yEnd.x + 12f, yEnd.y + 18f), axisColor, 26f)

    // Origin tick if visible
    if (0.0 in b.minX..b.maxX && 0.0 in b.minY..b.maxY) {
        val o = mapper.toScreen(0.0, 0.0)
        drawTextLabel("0", Offset(o.x + 6f, o.y + 22f), labelColor.copy(alpha = 0.55f), 22f)
    }
}

private fun DrawScope.drawVisualElement(
    element: VisualElement,
    mapper: ViewportMapper,
    color: Color,
    labelColor: Color,
    progress: Float
) {
    when (element) {
        is VisualElement.CurvePlot -> {
            if (element.points.size < 2) return
            val count = max(2, (element.points.size * progress).roundToInt().coerceAtMost(element.points.size))
            val path = Path()
            element.points.take(count).forEachIndexed { i, (x, y) ->
                val p = mapper.toScreen(x, y)
                if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
            }
            val effect = if (element.dashed) PathEffect.dashPathEffect(floatArrayOf(14f, 10f)) else null
            drawPath(
                path = path,
                color = color,
                style = Stroke(width = 5f, cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = effect)
            )
            if (element.label.isNotBlank() && progress > 0.7f) {
                val midPt = element.points[count / 2]
                val sPt = mapper.toScreen(midPt.first, midPt.second)
                drawTextLabel(element.label, Offset(sPt.x + 8f, sPt.y - 10f), color, 26f)
            }
        }
        is VisualElement.SegmentOrVector -> {
            val start = mapper.toScreen(element.x1, element.y1)
            val endFull = mapper.toScreen(element.x2, element.y2)
            val end = Offset(
                x = start.x + (endFull.x - start.x) * progress,
                y = start.y + (endFull.y - start.y) * progress
            )
            val effect = if (element.dashed) PathEffect.dashPathEffect(floatArrayOf(14f, 10f)) else null
            drawLine(
                color = color,
                start = start,
                end = end,
                strokeWidth = if (element.isArrow) 5.5f else 4.5f,
                cap = StrokeCap.Round,
                pathEffect = effect
            )
            if (element.isArrow && progress > 0.4f) {
                val angle = atan2((end.y - start.y).toDouble(), (end.x - start.x).toDouble())
                val headLen = 20.0
                val leftAngle = angle + Math.toRadians(150.0)
                val rightAngle = angle - Math.toRadians(150.0)
                val p1 = Offset(
                    (end.x + headLen * cos(leftAngle)).toFloat(),
                    (end.y + headLen * sin(leftAngle)).toFloat()
                )
                val p2 = Offset(
                    (end.x + headLen * cos(rightAngle)).toFloat(),
                    (end.y + headLen * sin(rightAngle)).toFloat()
                )
                drawLine(color, end, p1, strokeWidth = 5f, cap = StrokeCap.Round)
                drawLine(color, end, p2, strokeWidth = 5f, cap = StrokeCap.Round)
            }
            if (element.label.isNotBlank() && progress > 0.6f) {
                val mid = Offset((start.x + end.x) / 2f, (start.y + end.y) / 2f)
                drawTextLabel(element.label, Offset(mid.x + 8f, mid.y - 8f), labelColor, 26f)
            }
        }
        is VisualElement.PointMarker -> {
            val pt = mapper.toScreen(element.x, element.y)
            val radius = 10f * progress.coerceAtLeast(0.2f)
            drawCircle(color = color.copy(alpha = 0.25f), radius = radius * 1.9f, center = pt)
            drawCircle(color = color, radius = radius, center = pt)
            if (element.label.isNotBlank() && progress > 0.5f) {
                drawTextLabel(element.label, Offset(pt.x + 14f, pt.y - 12f), labelColor, 26f)
            }
        }
        is VisualElement.CircleShape -> {
            val center = mapper.toScreen(element.cx, element.cy)
            val rx = max(6f, mapper.scaleLengthX(element.radius))
            val ry = max(6f, mapper.scaleLengthY(element.radius))
            val sweep = 360f * progress
            drawArc(
                color = color,
                startAngle = 0f,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = Offset(center.x - rx, center.y - ry),
                size = Size(rx * 2f, ry * 2f),
                style = Stroke(width = 4.2f, cap = StrokeCap.Round)
            )
            if (element.label.isNotBlank() && progress > 0.6f) {
                drawTextLabel(element.label, Offset(center.x + rx * 0.4f, center.y - ry - 10f), labelColor, 26f)
            }
        }
        is VisualElement.AngleArc -> {
            val center = mapper.toScreen(element.cx, element.cy)
            val r = min(65f, max(22f, mapper.scaleLengthX(element.radius)))
            drawArc(
                color = color,
                startAngle = -element.startDeg.toFloat(),
                sweepAngle = -(element.sweepDeg * progress).toFloat(),
                useCenter = false,
                topLeft = Offset(center.x - r, center.y - r),
                size = Size(r * 2f, r * 2f),
                style = Stroke(width = 3.5f, cap = StrokeCap.Round)
            )
            if (element.label.isNotBlank() && progress > 0.6f) {
                val midRad = Math.toRadians(-(element.startDeg + element.sweepDeg / 2.0))
                val lx = center.x + (r + 18f) * cos(midRad).toFloat()
                val ly = center.y + (r + 18f) * sin(midRad).toFloat()
                drawTextLabel(element.label, Offset(lx, ly), labelColor, 24f)
            }
        }
        is VisualElement.AnnotationNote -> {
            val pt = mapper.toScreen(element.x, element.y)
            val text = if (element.subtitle.isNotBlank()) "${element.title}: ${element.subtitle}" else element.title
            if (text.isNotBlank() && progress > 0.4f) {
                drawTextLabel(text, pt, color, 26f)
            }
        }
    }
}

private fun DrawScope.drawTextLabel(
    text: String,
    pos: Offset,
    color: Color,
    textSizePx: Float
) {
    val paint = Paint().apply {
        this.color = color.toArgb()
        this.textSize = textSizePx
        this.isAntiAlias = true
        this.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    drawContext.canvas.nativeCanvas.drawText(text, pos.x, pos.y, paint)
}

private fun niceStep(raw: Double): Double {
    if (raw <= 0.0) return 1.0
    val exp = kotlin.math.floor(kotlin.math.log10(raw))
    val base = Math.pow(10.0, exp)
    val frac = raw / base
    val mult = when {
        frac <= 1.5 -> 1.0
        frac <= 3.0 -> 2.0
        frac <= 7.0 -> 5.0
        else -> 10.0
    }
    return mult * base
}
