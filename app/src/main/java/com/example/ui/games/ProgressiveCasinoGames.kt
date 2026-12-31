package com.example.ui.games

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.RepoResult
import com.example.data.UserEntity
import com.example.ui.formatPoints
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.pow
import kotlin.math.roundToLong
import kotlin.random.Random

// 13) CRASH AVIATOR
@Composable
fun CrashAviatorGame(user: UserEntity, actions: CasinoGameActions) {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val audio = LocalGameAudio.current

    var bet by remember { mutableLongStateOf(25L) }
    var activeBet by remember { mutableLongStateOf(0L) }
    var multiplier by remember { mutableDoubleStateOf(1.00) }
    var flying by remember { mutableStateOf(false) }
    var crashed by remember { mutableStateOf(false) }
    var cashedOut by remember { mutableStateOf(false) }
    var crashJob by remember { mutableStateOf<Job?>(null) }
    var status by remember { mutableStateOf("Tap Fly and Cash Out before the jet crashes!") }
    var isWin by remember { mutableStateOf<Boolean?>(null) }
    val history = remember { mutableStateListOf<HistoryBead>() }

    val flickerAnim = rememberInfiniteTransition(label = "jet_flame")
    val flameScale by flickerAnim.animateFloat(
        initialValue = 0.7f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(tween(95, easing = LinearEasing), RepeatMode.Reverse),
        label = "flame"
    )

    DisposableEffect(Unit) {
        onDispose { crashJob?.cancel() }
    }

    GameStageCard(
        title = "Crash Aviator",
        subtitle = "Live radar multiplier • Bail out before crash",
        badge = if (flying) CasinoDeck.formatMult(multiplier) else "UP TO 25×",
        accent = Color(0xFFEF4444)
    ) {
        HistoryBeadRow(beads = history, emptyHint = "RECENT CRASH POINTS")

        // Flight Deck Radar Viewport
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .shadow(10.dp, RoundedCornerShape(20.dp))
                .clip(RoundedCornerShape(20.dp))
                .background(
                    Brush.verticalGradient(listOf(Color(0xFF04070F), Color(0xFF0F172A), Color(0xFF1A0F1F)))
                )
                .border(
                    width = 1.5.dp,
                    color = when {
                        crashed -> Color(0xFFEF4444).copy(alpha = 0.85f)
                        cashedOut -> Color(0xFF22C55E).copy(alpha = 0.85f)
                        flying -> CasinoPalette.GoldMid.copy(alpha = 0.7f)
                        else -> Color.White.copy(alpha = 0.14f)
                    },
                    shape = RoundedCornerShape(20.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val padLeft = 42f
                val padBottom = 30f
                val padTop = 22f
                val padRight = 28f
                val w = size.width - padLeft - padRight
                val h = size.height - padTop - padBottom

                // Radar gridlines
                for (i in 0..4) {
                    val y = padTop + (h * i / 4f)
                    drawLine(Color.White.copy(alpha = 0.07f), Offset(padLeft, y), Offset(size.width - 10f, y), 1f)
                }
                for (i in 0..4) {
                    val x = padLeft + (w * i / 4f)
                    drawLine(Color.White.copy(alpha = 0.05f), Offset(x, padTop), Offset(x, size.height - padBottom), 1f)
                }

                // Ambient glow behind multiplier
                val glowCol = when {
                    crashed -> Color(0xFFEF4444)
                    cashedOut -> Color(0xFF22C55E)
                    else -> Color(0xFFF5A623)
                }
                drawCircle(
                    brush = Brush.radialGradient(listOf(glowCol.copy(alpha = 0.22f), Color.Transparent)),
                    radius = size.minDimension * 0.65f,
                    center = Offset(size.width * 0.5f, size.height * 0.45f)
                )

                val progress = ((multiplier - 1.0) / 7.5).coerceIn(0.0, 1.0).toFloat()
                val start = Offset(padLeft, size.height - padBottom)
                val endX = start.x + w * progress
                val endY = start.y - h * (progress * progress * 0.65f + progress * 0.35f)
                val ctrlX = start.x + (endX - start.x) * 0.55f
                val ctrlY = start.y

                if (progress > 0f) {
                    // Gradient area fill beneath flight curve
                    val fillPath = Path().apply {
                        moveTo(start.x, start.y)
                        quadraticTo(ctrlX, ctrlY, endX, endY)
                        lineTo(endX, start.y)
                        close()
                    }
                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            listOf(glowCol.copy(alpha = 0.36f), Color.Transparent),
                            startY = endY,
                            endY = start.y
                        )
                    )

                    // Glowing neon trajectory arc
                    val curvePath = Path().apply {
                        moveTo(start.x, start.y)
                        quadraticTo(ctrlX, ctrlY, endX, endY)
                    }
                    drawPath(curvePath, color = glowCol.copy(alpha = 0.35f), style = Stroke(width = 16f, cap = StrokeCap.Round))
                    drawPath(curvePath, color = glowCol, style = Stroke(width = 6f, cap = StrokeCap.Round))

                    if (crashed) {
                        // Crash explosion shockwave rings
                        drawCircle(color = Color(0xFFEF4444).copy(alpha = 0.28f), radius = 36f, center = Offset(endX, endY))
                        drawCircle(color = Color(0xFFEF4444), radius = 22f, center = Offset(endX, endY), style = Stroke(width = 4f))
                        drawCircle(color = Color(0xFFFDE68A), radius = 10f, center = Offset(endX, endY))
                    } else {
                        // Vector Jet Plane silhouette tilted along flight angle
                        val angleDeg = (-18f - progress * 24f)
                        rotate(angleDeg, pivot = Offset(endX, endY)) {
                            // Thruster flame
                            val flamePath = Path().apply {
                                moveTo(endX - 10f, endY - 5f)
                                lineTo(endX - (18f + 16f * flameScale), endY)
                                lineTo(endX - 10f, endY + 5f)
                                close()
                            }
                            drawPath(flamePath, color = Color(0xFFFDE047))
                            // Jet body
                            val jet = Path().apply {
                                moveTo(endX + 18f, endY)
                                lineTo(endX - 10f, endY - 8f)
                                lineTo(endX - 6f, endY)
                                lineTo(endX - 10f, endY + 8f)
                                close()
                            }
                            drawPath(jet, color = if (cashedOut) Color(0xFF4ADE80) else Color(0xFFEF4444))
                            // Wing highlight
                            drawLine(Color.White, Offset(endX - 2f, endY - 2f), Offset(endX + 10f, endY), 2.5f)
                        }
                    }
                }
            }

            // Left Y-axis multiplier markers
            Column(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 10.dp, top = 16.dp, bottom = 26.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                listOf("8×", "5×", "2×", "1×").forEach {
                    Text(it, fontSize = 9.sp, color = CasinoPalette.MutedText, fontWeight = FontWeight.Bold)
                }
            }

            // Center giant LED Multiplier HUD
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (crashed) {
                    Text(
                        text = "FLEW AWAY!",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black, letterSpacing = 1.6.sp),
                        color = Color(0xFFFCA5A5)
                    )
                } else if (cashedOut) {
                    Text(
                        text = "CASHED OUT!",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black, letterSpacing = 1.6.sp),
                        color = Color(0xFF86EFAC)
                    )
                }
                Text(
                    text = CasinoDeck.formatMult(multiplier),
                    style = MaterialTheme.typography.displayMedium.copy(
                        fontWeight = FontWeight.Black,
                        fontSize = 44.sp
                    ),
                    color = when {
                        crashed -> Color(0xFFF87171)
                        cashedOut -> Color(0xFF4ADE80)
                        else -> Color.White
                    }
                )
                if (flying) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = CasinoPalette.GoldMid.copy(alpha = 0.20f),
                        border = BorderStroke(1.dp, CasinoPalette.GoldLight.copy(alpha = 0.7f))
                    ) {
                        Text(
                            text = "LIVE: +${formatPoints((activeBet * multiplier).roundToLong())} PTS",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = CasinoPalette.GoldLight,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        if (!flying) {
            BetChipBar(bet, user.points, true, { bet = it })
        }
        GameStatusBanner(status, isWin, playDefaultAudio = false)

        if (!flying) {
            CasinoActionButton(
                text = "FLY AVIATOR  •  ${formatPoints(bet)} PTS",
                accent = Color(0xFFDC2626),
                testTag = "crash_fly_button",
                onClick = {
                    actions.startWager("Crash Aviator", bet) { res ->
                        if (res is RepoResult.Success) {
                            activeBet = bet
                            multiplier = 1.00
                            crashed = false
                            cashedOut = false
                            flying = true
                            isWin = null
                            status = "✈️ Climbing! Cash out before it flies away!"
                            val crashAt = (0.94 / Random.nextDouble(0.037, 0.99)).coerceIn(1.15, 25.0)
                            crashJob = scope.launch {
                                var ticks = 0
                                while (flying && multiplier < crashAt) {
                                    if (ticks % 2 == 0) audio?.playRocketTick(multiplier)
                                    ticks++
                                    delay(90)
                                    multiplier += (0.04 + (multiplier - 1.0) * 0.055)
                                }
                                if (flying) {
                                    flying = false
                                    crashed = true
                                    isWin = false
                                    audio?.playRocketCrash()
                                    val cColor = when {
                                        multiplier >= 5.0 -> Color(0xFFC084FC)
                                        multiplier >= 2.0 -> Color(0xFF4ADE80)
                                        else -> Color(0xFFF87171)
                                    }
                                    history.add(0, HistoryBead(CasinoDeck.formatMult(multiplier), cColor, Color.White))
                                    if (history.size > 8) history.removeAt(history.lastIndex)
                                    val msg = "💥 Crashed at ${CasinoDeck.formatMult(multiplier)}!"
                                    actions.creditWin("Crash Aviator", 0L, msg) { status = msg }
                                }
                            }
                        } else if (res is RepoResult.Error) {
                            status = res.message
                            isWin = false
                        }
                    }
                }
            )
        } else {
            CasinoActionButton(
                text = "CASH OUT  ${formatPoints((activeBet * multiplier).roundToLong())} PTS",
                accent = Color(0xFF16A34A),
                testTag = "crash_cashout_button",
                onClick = {
                    if (!flying) return@CasinoActionButton
                    crashJob?.cancel()
                    flying = false
                    cashedOut = true
                    val payout = (activeBet * multiplier).roundToLong()
                    audio?.playCashOut()
                    history.add(0, HistoryBead(CasinoDeck.formatMult(multiplier), Color(0xFF22C55E)))
                    if (history.size > 8) history.removeAt(history.lastIndex)
                    val msg = "💰 Cashed out at ${CasinoDeck.formatMult(multiplier)} (+${formatPoints(payout)} pts)!"
                    actions.creditWin("Crash Aviator", payout, msg) {
                        isWin = true
                        status = msg
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                }
            )
        }
    }
}

// 14) MINES (5x5 Obsidian Vault Grid)
@Composable
fun MinesGame(user: UserEntity, actions: CasinoGameActions) {
    val haptic = LocalHapticFeedback.current
    val audio = LocalGameAudio.current

    var bet by remember { mutableLongStateOf(25L) }
    var activeBet by remember { mutableLongStateOf(0L) }
    var bombCount by remember { mutableIntStateOf(5) }
    var bombs by remember { mutableStateOf<Set<Int>>(emptySet()) }
    val revealed = remember { mutableStateListOf<Int>() }
    var inRound by remember { mutableStateOf(false) }
    var busted by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Uncover glowing diamonds & avoid hidden bombs!") }
    var isWin by remember { mutableStateOf<Boolean?>(null) }

    val safeRevealed = revealed.count { it !in bombs }
    val stepFactor = when (bombCount) {
        3 -> 1.18
        5 -> 1.32
        else -> 1.48
    }
    val currentMult = if (safeRevealed == 0) 1.0 else stepFactor.pow(safeRevealed.toDouble()).coerceAtMost(20.0)
    val nextMult = stepFactor.pow((safeRevealed + 1).toDouble()).coerceAtMost(20.0)

    GameStageCard(
        title = "Diamond Mines",
        subtitle = "25-tile obsidian vault • Cash out anytime",
        badge = if (inRound) CasinoDeck.formatMult(currentMult) else "$bombCount BOMBS",
        accent = Color(0xFF0EA5E9)
    ) {
        // Live Vault HUD Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color.Black.copy(alpha = 0.34f))
                .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            VaultStat("GEMS", "$safeRevealed / ${25 - bombCount}", Color(0xFF38BDF8))
            VaultStat("CURRENT", CasinoDeck.formatMult(currentMult), CasinoPalette.GoldLight)
            VaultStat("NEXT", CasinoDeck.formatMult(nextMult), Color(0xFF4ADE80))
        }

        if (!inRound) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(3 to "LOW RISK", 5 to "CLASSIC", 7 to "HIGH RISK").forEach { (count, label) ->
                    val sel = bombCount == count
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (sel) Color(0xFFDC2626).copy(alpha = 0.25f) else Color(0xFF131B31),
                        border = BorderStroke(
                            if (sel) 1.6.dp else 1.dp,
                            if (sel) Color(0xFFEF4444) else Color.White.copy(alpha = 0.12f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                audio?.playTap()
                                bombCount = count
                            }
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text("$count Bombs", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold), color = Color.White)
                            Text(label, fontSize = 9.sp, color = if (sel) Color(0xFFFCA5A5) else CasinoPalette.MutedText, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // 5x5 Beveled Obsidian Vault Grid
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFF060A13))
                .border(1.5.dp, Color(0xFF1E293B), RoundedCornerShape(18.dp))
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            for (r in 0 until 5) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (c in 0 until 5) {
                        val idx = r * 5 + c
                        val isOpen = idx in revealed || busted
                        val isBomb = idx in bombs
                        val wasPicked = idx in revealed
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(
                                    when {
                                        !isOpen -> Brush.verticalGradient(listOf(Color(0xFF283554), Color(0xFF18223A)))
                                        isBomb -> Brush.verticalGradient(listOf(Color(0xFFDC2626), Color(0xFF7F1D1D)))
                                        else -> Brush.verticalGradient(listOf(Color(0xFF0369A1), Color(0xFF0C4A6E)))
                                    }
                                )
                                .border(
                                    width = if (wasPicked) 1.8.dp else 1.dp,
                                    color = when {
                                        !isOpen -> Color.White.copy(alpha = 0.14f)
                                        isBomb -> Color(0xFFFCA5A5)
                                        else -> Color(0xFF38BDF8)
                                    },
                                    shape = RoundedCornerShape(11.dp)
                                )
                                .clickable(enabled = inRound && idx !in revealed) {
                                    revealed.add(idx)
                                    if (idx in bombs) {
                                        inRound = false
                                        busted = true
                                        isWin = false
                                        audio?.playBombExplosion()
                                        actions.creditWin("Mines", 0L, "Hit a bomb after $safeRevealed gems") {
                                            status = "💣 Boom! Hit a mine."
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        }
                                    } else {
                                        isWin = true
                                        audio?.playGemDiscover(safeRevealed)
                                        status = "💎 Diamond found! Multiplier: ${CasinoDeck.formatMult(currentMult)}"
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            when {
                                !isOpen -> {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.16f))
                                    )
                                }
                                isBomb -> {
                                    Canvas(modifier = Modifier.size(26.dp)) {
                                        val cx = size.width / 2f
                                        val cy = size.height * 0.56f
                                        drawCircle(color = Color(0xFF111827), radius = size.minDimension * 0.34f, center = Offset(cx, cy))
                                        drawCircle(color = Color(0xFFEF4444).copy(alpha = 0.45f), radius = size.minDimension * 0.44f, center = Offset(cx, cy), style = Stroke(2f))
                                        drawLine(Color(0xFFFDE68A), Offset(cx + 2f, cy - 6f), Offset(cx + 7f, cy - 13f), 3f, StrokeCap.Round)
                                        drawCircle(color = Color(0xFFFACC15), radius = 3.5f, center = Offset(cx + 8f, cy - 14f))
                                    }
                                }
                                else -> {
                                    // Faceted glowing cyan diamond vector
                                    Canvas(modifier = Modifier.size(26.dp)) {
                                        val w = size.width
                                        val h = size.height
                                        val p = Path().apply {
                                            moveTo(w * 0.5f, h * 0.08f)
                                            lineTo(w * 0.90f, h * 0.36f)
                                            lineTo(w * 0.5f, h * 0.92f)
                                            lineTo(w * 0.10f, h * 0.36f)
                                            close()
                                        }
                                        drawPath(p, brush = Brush.linearGradient(listOf(Color(0xFFE0F2FE), Color(0xFF38BDF8), Color(0xFF0284C7))))
                                        drawPath(p, color = Color.White.copy(alpha = 0.85f), style = Stroke(1.6f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (!inRound) {
            BetChipBar(bet, user.points, true, { bet = it })
        }
        GameStatusBanner(status, isWin, playDefaultAudio = false)

        if (!inRound) {
            CasinoActionButton(
                text = "START MINES  •  ${formatPoints(bet)} PTS",
                accent = Color(0xFF0EA5E9),
                testTag = "mines_start_button",
                onClick = {
                    actions.startWager("Mines", bet) { res ->
                        if (res is RepoResult.Success) {
                            activeBet = bet
                            revealed.clear()
                            bombs = (0 until 25).shuffled(Random).take(bombCount).toSet()
                            busted = false
                            inRound = true
                            isWin = null
                            status = "Tap vault tiles to uncover diamonds!"
                        } else if (res is RepoResult.Error) {
                            status = res.message
                            isWin = false
                        }
                    }
                }
            )
        } else {
            CasinoActionButton(
                text = if (safeRevealed > 0) "CASH OUT  ${formatPoints((activeBet * currentMult).roundToLong())} PTS" else "PICK A TILE FIRST",
                accent = Color(0xFF16A34A),
                enabled = safeRevealed > 0,
                onClick = {
                    val payout = (activeBet * currentMult).roundToLong()
                    inRound = false
                    busted = true
                    audio?.playCashOut()
                    actions.creditWin("Mines", payout, "Cashed out $safeRevealed gems (${CasinoDeck.formatMult(currentMult)})") {
                        isWin = true
                        status = "💰 Cashed out ${formatPoints(payout)} pts!"
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                }
            )
        }
    }
}

@Composable
private fun VaultStat(label: String, value: String, valueColor: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, fontSize = 9.sp, letterSpacing = 0.8.sp, fontWeight = FontWeight.Bold, color = CasinoPalette.MutedText)
        Text(value, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black), color = valueColor)
    }
}

// 15) TOWER CLIMB
@Composable
fun TowerClimbGame(user: UserEntity, actions: CasinoGameActions) {
    val haptic = LocalHapticFeedback.current
    val audio = LocalGameAudio.current
    val floorMultipliers = remember { listOf(1.4, 2.0, 2.9, 4.2, 6.5, 11.0) }

    var bet by remember { mutableLongStateOf(25L) }
    var activeBet by remember { mutableLongStateOf(0L) }
    var currentFloor by remember { mutableIntStateOf(0) }
    var traps by remember { mutableStateOf<List<Int>>(emptyList()) }
    var chosenDoors by remember { mutableStateOf<List<Int>>(emptyList()) }
    var inRound by remember { mutableStateOf(false) }
    var busted by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Climb 6 neon floors — 2 safe vaults, 1 trap door!") }
    var isWin by remember { mutableStateOf<Boolean?>(null) }

    val earnedMult = if (currentFloor == 0) 1.0 else floorMultipliers[currentFloor - 1]

    GameStageCard(
        title = "Tower Climb",
        subtitle = "6 luxury vault floors • Top pays 11×!",
        badge = if (currentFloor > 0) "${earnedMult}×" else "TOP 11×",
        accent = Color(0xFFD946EF)
    ) {
        // Skyscraper Shaft Container
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF2E1065), Color(0xFF130B2C), Color(0xFF090714))))
                .border(1.5.dp, Color(0xFFD946EF).copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            for (f in 5 downTo 0) {
                val isCurrent = inRound && f == currentFloor
                val isCleared = f < chosenDoors.size && !(busted && f == currentFloor)
                val trapCol = traps.getOrNull(f) ?: -1
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (isCurrent) Color(0xFFD946EF).copy(alpha = 0.16f) else Color.Transparent
                        )
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .width(50.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                when {
                                    isCurrent -> CasinoPalette.GoldMid
                                    isCleared -> Color(0xFF16A34A).copy(alpha = 0.35f)
                                    else -> Color.White.copy(alpha = 0.08f)
                                }
                            )
                            .padding(vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${floorMultipliers[f]}×",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                            color = if (isCurrent) Color(0xFF2B1500) else Color.White,
                            textAlign = TextAlign.Center
                        )
                    }
                    for (door in 0 until 3) {
                        val wasPicked = chosenDoors.getOrNull(f) == door
                        val revealRow = isCleared || busted
                        val isTrap = door == trapCol
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(
                                    when {
                                        wasPicked && isTrap -> Brush.verticalGradient(listOf(Color(0xFFDC2626), Color(0xFF7F1D1D)))
                                        wasPicked && !isTrap -> Brush.verticalGradient(listOf(Color(0xFF22C55E), Color(0xFF15803D)))
                                        isCurrent -> Brush.verticalGradient(listOf(Color(0xFFA21CAF), Color(0xFF701A75)))
                                        revealRow && isTrap -> Brush.verticalGradient(listOf(Color(0xFF450A0A), Color(0xFF290808)))
                                        else -> Brush.verticalGradient(listOf(Color(0xFF1E293B), Color(0xFF0F172A)))
                                    }
                                )
                                .border(
                                    width = if (isCurrent) 1.8.dp else 1.dp,
                                    color = when {
                                        wasPicked && !isTrap -> Color(0xFF86EFAC)
                                        wasPicked && isTrap -> Color(0xFFFCA5A5)
                                        isCurrent -> Color(0xFFF0ABFC)
                                        else -> Color.White.copy(alpha = 0.12f)
                                    },
                                    shape = RoundedCornerShape(11.dp)
                                )
                                .clickable(enabled = isCurrent) {
                                    chosenDoors = chosenDoors + door
                                    if (door == trapCol) {
                                        inRound = false
                                        busted = true
                                        isWin = false
                                        audio?.playBombExplosion()
                                        actions.creditWin("Tower Climb", 0L, "Fell at floor ${f + 1}") {
                                            status = "💀 Trap door at Floor ${f + 1}!"
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        }
                                    } else {
                                        currentFloor++
                                        if (currentFloor == 6) {
                                            val payout = (activeBet * floorMultipliers.last()).roundToLong()
                                            inRound = false
                                            busted = true
                                            audio?.playBigWin()
                                            actions.creditWin("Tower Climb", payout, "Cleared all 6 floors (11×)!") {
                                                isWin = true
                                                status = "👑 TOP FLOOR! Won ${formatPoints(payout)} pts!"
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            }
                                        } else {
                                            isWin = true
                                            audio?.playGemDiscover(currentFloor)
                                            status = "Floor ${f + 1} cleared! Live: ${floorMultipliers[f]}×"
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = when {
                                    revealRow && isTrap -> "💀"
                                    wasPicked && !isTrap -> "💎"
                                    isCurrent -> "✦"
                                    else -> "🔒"
                                },
                                fontSize = if (isCurrent) 18.sp else 15.sp,
                                color = Color.White.copy(alpha = if (isCurrent || revealRow || wasPicked) 1f else 0.45f)
                            )
                        }
                    }
                }
            }
        }

        if (!inRound) {
            BetChipBar(bet, user.points, true, { bet = it })
        }
        GameStatusBanner(status, isWin, playDefaultAudio = false)

        if (!inRound) {
            CasinoActionButton(
                text = "START CLIMB  •  ${formatPoints(bet)} PTS",
                accent = Color(0xFFC026D3),
                testTag = "tower_start_button",
                onClick = {
                    actions.startWager("Tower Climb", bet) { res ->
                        if (res is RepoResult.Success) {
                            activeBet = bet
                            traps = List(6) { Random.nextInt(3) }
                            chosenDoors = emptyList()
                            currentFloor = 0
                            busted = false
                            inRound = true
                            isWin = null
                            status = "Pick a glowing vault door on Floor 1!"
                        } else if (res is RepoResult.Error) {
                            status = res.message
                            isWin = false
                        }
                    }
                }
            )
        } else {
            CasinoActionButton(
                text = if (currentFloor > 0) "CASH OUT  ${formatPoints((activeBet * earnedMult).roundToLong())} PTS" else "CLEAR FLOOR 1 FIRST",
                accent = Color(0xFF16A34A),
                enabled = currentFloor > 0,
                onClick = {
                    val payout = (activeBet * earnedMult).roundToLong()
                    inRound = false
                    busted = true
                    audio?.playCashOut()
                    actions.creditWin("Tower Climb", payout, "Cashed out at Floor $currentFloor (${earnedMult}×)") {
                        isWin = true
                        status = "💰 Cashed out ${formatPoints(payout)} pts!"
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                }
            )
        }
    }
}
