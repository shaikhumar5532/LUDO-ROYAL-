package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.engine.LudoEngine
import com.example.model.PlayerColor
import com.example.ui.theme.BoardTrackBorder
import com.example.ui.theme.BoardTrackLight
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.LudoBlue
import com.example.ui.theme.LudoBlueDark
import com.example.ui.theme.LudoBlueLight
import com.example.ui.theme.LudoGreen
import com.example.ui.theme.LudoGreenDark
import com.example.ui.theme.LudoGreenLight
import com.example.ui.theme.LudoRed
import com.example.ui.theme.LudoRedDark
import com.example.ui.theme.LudoRedLight
import com.example.ui.theme.LudoYellow
import com.example.ui.theme.LudoYellowDark
import com.example.ui.theme.LudoYellowLight
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.RoyalNavyDeep
import com.example.ui.theme.RoyalNavyVoid
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

fun PlayerColor.primaryColor(): Color = when (this) {
    PlayerColor.RED -> LudoRed
    PlayerColor.GREEN -> LudoGreen
    PlayerColor.YELLOW -> LudoYellow
    PlayerColor.BLUE -> LudoBlue
}

fun PlayerColor.darkColor(): Color = when (this) {
    PlayerColor.RED -> LudoRedDark
    PlayerColor.GREEN -> LudoGreenDark
    PlayerColor.YELLOW -> LudoYellowDark
    PlayerColor.BLUE -> LudoBlueDark
}

fun PlayerColor.lightColor(): Color = when (this) {
    PlayerColor.RED -> LudoRedLight
    PlayerColor.GREEN -> LudoGreenLight
    PlayerColor.YELLOW -> LudoYellowLight
    PlayerColor.BLUE -> LudoBlueLight
}

@Composable
fun LudoBoard3D(
    tokens: List<Int>,
    activeTurnColor: PlayerColor,
    validTokenIndices: List<Int>,
    is3DPerspective: Boolean,
    captureBurstColor: PlayerColor?,
    onTokenTapped: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "board_glow")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.65f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(750, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "token_pulse"
    )
    val particleProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900),
            repeatMode = RepeatMode.Restart
        ),
        label = "particle_burst"
    )

    val tiltX by animateFloatAsState(
        targetValue = if (is3DPerspective) 16f else 0f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 260f),
        label = "board_tilt"
    )

    // Smoothly animate each of the 16 token coordinates (row, col)
    val animRows = (0 until 16).map { idx ->
        val color = PlayerColor.entries[idx / 4]
        val tokenIdx = idx % 4
        val pos = tokens.getOrElse(idx) { -1 }
        val (targetRow, _) = LudoEngine.tokenBoardCoord(color, tokenIdx, pos)
        animateFloatAsState(
            targetValue = targetRow,
            animationSpec = spring(dampingRatio = 0.72f, stiffness = 320f),
            label = "row_$idx"
        )
    }
    val animCols = (0 until 16).map { idx ->
        val color = PlayerColor.entries[idx / 4]
        val tokenIdx = idx % 4
        val pos = tokens.getOrElse(idx) { -1 }
        val (_, targetCol) = LudoEngine.tokenBoardCoord(color, tokenIdx, pos)
        animateFloatAsState(
            targetValue = targetCol,
            animationSpec = spring(dampingRatio = 0.72f, stiffness = 320f),
            label = "col_$idx"
        )
    }

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .graphicsLayer {
                rotationX = tiltX
                cameraDistance = 16f * density
            }
            .shadow(
                elevation = 24.dp,
                shape = RoundedCornerShape(22.dp),
                ambientColor = GoldPrimary,
                spotColor = NeonCyan
            )
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.linearGradient(
                    listOf(GoldBright, GoldPrimary, GoldDeep)
                )
            )
            .padding(6.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(BoardTrackLight)
            .testTag("ludo_board_3d")
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(tokens, activeTurnColor, validTokenIndices) {
                    detectTapGestures { tapOffset ->
                        if (validTokenIndices.isEmpty()) return@detectTapGestures
                        val cell = size.width / 15f
                        var bestIdx = -1
                        var bestDist = Float.MAX_VALUE
                        val base = activeTurnColor.index * 4
                        for (tIdx in validTokenIndices) {
                            val pos = tokens.getOrElse(base + tIdx) { -1 }
                            val (r, c) = LudoEngine.tokenBoardCoord(activeTurnColor, tIdx, pos)
                            val cx = (c + 0.5f) * cell
                            val cy = (r + 0.5f) * cell
                            val d = hypot(tapOffset.x - cx, tapOffset.y - cy)
                            if (d < cell * 1.35f && d < bestDist) {
                                bestDist = d
                                bestIdx = tIdx
                            }
                        }
                        if (bestIdx != -1) {
                            onTokenTapped(bestIdx)
                        }
                    }
                }
        ) {
            val cell = size.width / 15f

            // 1. Draw 15x15 base grid cells
            for (r in 0 until 15) {
                for (c in 0 until 15) {
                    val left = c * cell
                    val top = r * cell
                    drawRect(
                        color = BoardTrackLight,
                        topLeft = Offset(left, top),
                        size = Size(cell, cell)
                    )
                    drawRect(
                        color = BoardTrackBorder.copy(alpha = 0.7f),
                        topLeft = Offset(left, top),
                        size = Size(cell, cell),
                        style = Stroke(width = 1.dp.toPx() * 0.55f)
                    )
                }
            }

            // 2. Colored home stretches & start squares
            // Red home stretch: row 7, cols 1..5 + start (6, 1)
            for (c in 1..5) drawColoredCell(7, c, cell, LudoRed)
            drawColoredCell(6, 1, cell, LudoRed)
            // Green home stretch: col 7, rows 1..5 + start (1, 8)
            for (r in 1..5) drawColoredCell(r, 7, cell, LudoGreen)
            drawColoredCell(1, 8, cell, LudoGreen)
            // Yellow home stretch: row 7, cols 9..13 + start (8, 13)
            for (c in 9..13) drawColoredCell(7, c, cell, LudoYellow)
            drawColoredCell(8, 13, cell, LudoYellow)
            // Blue home stretch: col 7, rows 9..13 + start (13, 6)
            for (r in 9..13) drawColoredCell(r, 7, cell, LudoBlue)
            drawColoredCell(13, 6, cell, LudoBlue)

            // 3. Safe Zone Stars
            for (safeIdx in LudoEngine.SAFE_GLOBAL_CELLS) {
                val (r, c) = LudoEngine.OUTER_TRACK_COORDS[safeIdx]
                drawStar(
                    center = Offset((c + 0.5f) * cell, (r + 0.5f) * cell),
                    outerRadius = cell * 0.34f,
                    color = if (safeIdx in setOf(0, 13, 26, 39)) Color.White else GoldPrimary
                )
            }

            // 4. Four 6x6 Corner Yards with 3D Bevel & Token Bases
            drawCornerYard(0, 0, cell, PlayerColor.RED, activeTurnColor == PlayerColor.RED, pulse)
            drawCornerYard(0, 9, cell, PlayerColor.GREEN, activeTurnColor == PlayerColor.GREEN, pulse)
            drawCornerYard(9, 9, cell, PlayerColor.YELLOW, activeTurnColor == PlayerColor.YELLOW, pulse)
            drawCornerYard(9, 0, cell, PlayerColor.BLUE, activeTurnColor == PlayerColor.BLUE, pulse)

            // 5. Center 3x3 Home Goal Triangles + Royal Emblem
            val cLeft = 6f * cell
            val cTop = 6f * cell
            val cRight = 9f * cell
            val cBottom = 9f * cell
            val center = Offset(7.5f * cell, 7.5f * cell)

            // Red left triangle
            drawTriangle(Offset(cLeft, cTop), Offset(cLeft, cBottom), center, LudoRed)
            // Green top triangle
            drawTriangle(Offset(cLeft, cTop), Offset(cRight, cTop), center, LudoGreen)
            // Yellow right triangle
            drawTriangle(Offset(cRight, cTop), Offset(cRight, cBottom), center, LudoYellow)
            // Blue bottom triangle
            drawTriangle(Offset(cLeft, cBottom), Offset(cRight, cBottom), center, LudoBlue)

            drawCircle(
                brush = Brush.radialGradient(listOf(GoldBright, GoldPrimary, GoldDeep), center = center, radius = cell * 0.52f),
                radius = cell * 0.44f,
                center = center
            )
            drawStar(center = center, outerRadius = cell * 0.28f, color = RoyalNavyVoid)

            // 6. Group overlapping tokens on identical coordinates so stacked pawns remain visible
            val coordGroups = mutableMapOf<Pair<Int, Int>, MutableList<Int>>()
            for (idx in 0 until 16) {
                val key = (animRows[idx].value * 10f).toInt() to (animCols[idx].value * 10f).toInt()
                coordGroups.getOrPut(key) { mutableListOf() }.add(idx)
            }

            // 7. Draw 3D Glossy Pawns
            for (idx in 0 until 16) {
                val color = PlayerColor.entries[idx / 4]
                val tokenIdx = idx % 4
                val isSelectable = (color == activeTurnColor) && (tokenIdx in validTokenIndices)

                val key = (animRows[idx].value * 10f).toInt() to (animCols[idx].value * 10f).toInt()
                val group = coordGroups[key] ?: listOf(idx)
                val slotInGroup = group.indexOf(idx)
                val offsetShift = if (group.size > 1) {
                    val angle = (2.0 * PI * slotInGroup) / group.size
                    Offset((cos(angle) * cell * 0.16).toFloat(), (sin(angle) * cell * 0.16).toFloat())
                } else Offset.Zero

                val cx = (animCols[idx].value + 0.5f) * cell + offsetShift.x
                val cy = (animRows[idx].value + 0.5f) * cell + offsetShift.y
                val pawnRadius = if (group.size > 1) cell * 0.31f else cell * 0.38f

                draw3DPawn(
                    center = Offset(cx, cy),
                    radius = pawnRadius,
                    color = color,
                    selectable = isSelectable,
                    pulse = pulse
                )
            }

            // 8. Capture celebration burst particles
            if (captureBurstColor != null) {
                val burstColor = captureBurstColor.primaryColor()
                for (i in 0 until 14) {
                    val angle = (2.0 * PI * i) / 14.0
                    val dist = cell * (1.2f + 2.5f * particleProgress)
                    val pCenter = Offset(
                        center.x + (cos(angle) * dist).toFloat(),
                        center.y + (sin(angle) * dist).toFloat()
                    )
                    drawCircle(
                        color = if (i % 2 == 0) GoldBright else burstColor,
                        radius = cell * 0.16f * (1f - particleProgress * 0.6f),
                        center = pCenter
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawColoredCell(row: Int, col: Int, cell: Float, color: Color) {
    val left = col * cell
    val top = row * cell
    drawRect(
        color = color.copy(alpha = 0.88f),
        topLeft = Offset(left + 1f, top + 1f),
        size = Size(cell - 2f, cell - 2f)
    )
    drawRect(
        color = Color.White.copy(alpha = 0.4f),
        topLeft = Offset(left + 1f, top + 1f),
        size = Size(cell - 2f, cell - 2f),
        style = Stroke(width = 1f)
    )
}

private fun DrawScope.drawCornerYard(
    startRow: Int,
    startCol: Int,
    cell: Float,
    color: PlayerColor,
    isActiveTurn: Boolean,
    pulse: Float
) {
    val left = startCol * cell
    val top = startRow * cell
    val yardSize = cell * 6f

    drawRect(
        brush = Brush.linearGradient(
            listOf(color.primaryColor(), color.darkColor()),
            start = Offset(left, top),
            end = Offset(left + yardSize, top + yardSize)
        ),
        topLeft = Offset(left, top),
        size = Size(yardSize, yardSize)
    )

    if (isActiveTurn) {
        drawRect(
            color = GoldBright.copy(alpha = 0.5f + 0.35f * (pulse - 0.65f)),
            topLeft = Offset(left + 2f, top + 2f),
            size = Size(yardSize - 4f, yardSize - 4f),
            style = Stroke(width = cell * 0.14f)
        )
    }

    // Inner white beveled pad
    val innerMargin = cell * 0.85f
    drawRoundRect(
        color = Color.White.copy(alpha = 0.96f),
        topLeft = Offset(left + innerMargin, top + innerMargin),
        size = Size(yardSize - innerMargin * 2f, yardSize - innerMargin * 2f),
        cornerRadius = CornerRadius(cell * 0.5f, cell * 0.5f)
    )

    // 4 recessed token sockets
    val yardCoords = LudoEngine.YARD_COORDS[color] ?: emptyList()
    for ((r, c) in yardCoords) {
        val sx = (c + 0.5f) * cell
        val sy = (r + 0.5f) * cell
        drawCircle(
            color = color.primaryColor().copy(alpha = 0.24f),
            radius = cell * 0.48f,
            center = Offset(sx, sy)
        )
        drawCircle(
            color = color.darkColor().copy(alpha = 0.55f),
            radius = cell * 0.48f,
            center = Offset(sx, sy),
            style = Stroke(width = 1.5f)
        )
    }
}

private fun DrawScope.drawTriangle(p1: Offset, p2: Offset, p3: Offset, color: Color) {
    val path = Path().apply {
        moveTo(p1.x, p1.y)
        lineTo(p2.x, p2.y)
        lineTo(p3.x, p3.y)
        close()
    }
    drawPath(path = path, color = color)
    drawPath(path = path, color = Color.White.copy(alpha = 0.5f), style = Stroke(width = 1.5f))
}

private fun DrawScope.drawStar(center: Offset, outerRadius: Float, color: Color) {
    val innerRadius = outerRadius * 0.44f
    val path = Path()
    for (i in 0 until 10) {
        val r = if (i % 2 == 0) outerRadius else innerRadius
        val angle = -PI / 2.0 + i * PI / 5.0
        val x = center.x + (cos(angle) * r).toFloat()
        val y = center.y + (sin(angle) * r).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path = path, color = color)
}

private fun DrawScope.draw3DPawn(
    center: Offset,
    radius: Float,
    color: PlayerColor,
    selectable: Boolean,
    pulse: Float
) {
    // Selectable breathing halo
    if (selectable) {
        drawCircle(
            color = GoldBright.copy(alpha = 0.65f),
            radius = radius * 1.32f * pulse,
            center = center,
            style = Stroke(width = radius * 0.24f)
        )
    }

    // Ground drop shadow
    drawCircle(
        color = Color.Black.copy(alpha = 0.36f),
        radius = radius * 1.05f,
        center = Offset(center.x + radius * 0.14f, center.y + radius * 0.22f)
    )

    // 3D base pedestal
    drawCircle(
        color = color.darkColor(),
        radius = radius,
        center = center
    )

    // Outer white/gold rim
    drawCircle(
        color = if (selectable) GoldBright else Color.White,
        radius = radius,
        center = center,
        style = Stroke(width = radius * 0.18f)
    )

    // Elevated glossy 3D dome
    val domeCenter = Offset(center.x - radius * 0.06f, center.y - radius * 0.16f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(color.lightColor(), color.primaryColor(), color.darkColor()),
            center = Offset(domeCenter.x - radius * 0.25f, domeCenter.y - radius * 0.25f),
            radius = radius * 1.15f
        ),
        radius = radius * 0.78f,
        center = domeCenter
    )

    // Specular highlight dot
    drawCircle(
        color = Color.White.copy(alpha = 0.78f),
        radius = radius * 0.22f,
        center = Offset(domeCenter.x - radius * 0.26f, domeCenter.y - radius * 0.28f)
    )
}

@Composable
fun Dice3DView(
    value: Int,
    isRolling: Boolean,
    accentColor: Color,
    canRoll: Boolean,
    onRollClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 78.dp
) {
    val infiniteTransition = rememberInfiniteTransition(label = "dice_tumble")
    val rollAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(320),
            repeatMode = RepeatMode.Restart
        ),
        label = "tumble_angle"
    )

    val displayFace = if (isRolling) {
        ((rollAngle / 60f).toInt() % 6) + 1
    } else {
        value.coerceIn(1, 6)
    }

    var bounceTarget by remember { mutableFloatStateOf(1f) }
    LaunchedEffect(isRolling, value) {
        bounceTarget = if (isRolling) 1.14f else 1f
    }
    val scale by animateFloatAsState(
        targetValue = bounceTarget,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = 400f),
        label = "dice_scale"
    )

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                if (isRolling) {
                    rotationZ = rollAngle
                    rotationX = 22f * sin(rollAngle * (PI / 180.0)).toFloat()
                    rotationY = 22f * cos(rollAngle * (PI / 180.0)).toFloat()
                } else {
                    rotationX = 12f
                    rotationY = -10f
                }
                cameraDistance = 12f * density
            }
            .shadow(
                elevation = if (canRoll) 18.dp else 6.dp,
                shape = RoundedCornerShape(18.dp),
                ambientColor = accentColor,
                spotColor = GoldPrimary
            )
            .clip(RoundedCornerShape(18.dp))
            .background(RoyalNavyDeep)
            .border(
                width = if (canRoll) 2.5.dp else 1.5.dp,
                color = if (canRoll) GoldBright else accentColor.copy(alpha = 0.6f),
                shape = RoundedCornerShape(18.dp)
            )
            .testTag("dice_3d_button")
            .semantics {
                contentDescription = if (canRoll) "Roll 3D Die" else "3D Die showing $displayFace"
            }
            .clickable(enabled = canRoll, role = Role.Button, onClick = onRollClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
            // 3D beveled ivory die body
            drawRoundRect(
                brush = Brush.linearGradient(
                    listOf(Color.White, Color(0xFFE2E8F0), Color(0xFFCBD5E1))
                ),
                cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx())
            )
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(2f, 2f),
                size = Size(this.size.width - 4f, this.size.height - 4f),
                cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
                style = Stroke(width = 2f)
            )

            val pipColor = if (displayFace == 6) GoldDeep else RoyalNavyVoid
            val pipRadius = this.size.minDimension * 0.105f
            val q1 = 0.25f
            val q2 = 0.50f
            val q3 = 0.75f

            val pips = when (displayFace) {
                1 -> listOf(q2 to q2)
                2 -> listOf(q1 to q1, q3 to q3)
                3 -> listOf(q1 to q1, q2 to q2, q3 to q3)
                4 -> listOf(q1 to q1, q3 to q1, q1 to q3, q3 to q3)
                5 -> listOf(q1 to q1, q3 to q1, q2 to q2, q1 to q3, q3 to q3)
                else -> listOf(q1 to q1, q3 to q1, q1 to q2, q3 to q2, q1 to q3, q3 to q3)
            }
            for ((px, py) in pips) {
                val c = Offset(this.size.width * px, this.size.height * py)
                drawCircle(color = pipColor, radius = pipRadius, center = c)
                drawCircle(
                    color = Color.White.copy(alpha = 0.4f),
                    radius = pipRadius * 0.35f,
                    center = Offset(c.x - pipRadius * 0.25f, c.y - pipRadius * 0.25f)
                )
            }
        }
    }
}
