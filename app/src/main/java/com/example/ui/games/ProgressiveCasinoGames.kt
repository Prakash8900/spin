package com.example.ui.games

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.RepoResult
import com.example.data.UserEntity
import com.example.ui.formatPoints
import com.example.ui.theme.SpinEarnTokens
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToLong
import kotlin.random.Random

// 13) CRASH AVIATOR
@Composable
fun CrashAviatorGame(user: UserEntity, actions: CasinoGameActions) {
    val extras = SpinEarnTokens.extras
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    var bet by remember { mutableLongStateOf(25L) }
    var activeBet by remember { mutableLongStateOf(0L) }
    var multiplier by remember { mutableDoubleStateOf(1.00) }
    var flying by remember { mutableStateOf(false) }
    var crashed by remember { mutableStateOf(false) }
    var cashedOut by remember { mutableStateOf(false) }
    var crashJob by remember { mutableStateOf<Job?>(null) }
    var status by remember { mutableStateOf("Tap Fly and Cash Out before it crashes!") }
    var isWin by remember { mutableStateOf<Boolean?>(null) }

    DisposableEffect(Unit) {
        onDispose { crashJob?.cancel() }
    }

    GameStageCard(
        title = "Crash Aviator",
        subtitle = "Multiplier climbs live — cash out in time!",
        badge = if (flying) CasinoDeck.formatMult(multiplier) else "Up to 25×",
        accent = Color(0xFFDC2626)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(185.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF0F172A), Color(0xFF1E293B)))),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxWidth().height(185.dp)) {
                val progress = ((multiplier - 1.0) / 8.0).coerceIn(0.0, 1.0).toFloat()
                val start = Offset(24f, size.height - 24f)
                val endX = start.x + (size.width - 56f) * progress
                val endY = start.y - (size.height - 56f) * (progress * progress * 0.7f + progress * 0.3f)

                // Grid lines
                for (i in 1..3) {
                    val y = size.height * i / 4f
                    drawLine(Color.White.copy(alpha = 0.08f), Offset(0f, y), Offset(size.width, y), 1f)
                }

                if (progress > 0f) {
                    val path = Path().apply {
                        moveTo(start.x, start.y)
                        quadraticTo((start.x + endX) / 2f, start.y, endX, endY)
                    }
                    drawPath(
                        path = path,
                        color = if (crashed) Color(0xFFEF4444) else if (cashedOut) Color(0xFF22C55E) else Color(0xFFF5A623),
                        style = Stroke(width = 8f, cap = StrokeCap.Round)
                    )
                    drawCircle(
                        color = if (crashed) Color(0xFFEF4444) else Color.White,
                        radius = 11f,
                        center = Offset(endX, endY)
                    )
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (crashed) "CRASHED ${CasinoDeck.formatMult(multiplier)}" else CasinoDeck.formatMult(multiplier),
                    style = MaterialTheme.typography.displaySmall.copy(fontSize = 36.sp),
                    color = when {
                        crashed -> Color(0xFFF87171)
                        cashedOut -> Color(0xFF4ADE80)
                        else -> Color.White
                    }
                )
                if (flying) {
                    Text(
                        text = "Cash out: ${formatPoints((activeBet * multiplier).roundToLong())} pts",
                        style = MaterialTheme.typography.labelLarge,
                        color = extras.gold
                    )
                }
            }
        }

        if (!flying) {
            BetChipBar(bet, user.points, true, { bet = it })
        }
        GameStatusBanner(status, isWin)

        if (!flying) {
            Button(
                onClick = {
                    actions.startWager("Crash Aviator", bet) { res ->
                        if (res is RepoResult.Success) {
                            activeBet = bet
                            multiplier = 1.00
                            crashed = false
                            cashedOut = false
                            flying = true
                            isWin = null
                            status = "✈️ Taking off! Cash out anytime!"
                            val crashAt = (0.94 / Random.nextDouble(0.037, 0.99)).coerceIn(1.15, 25.0)
                            crashJob = scope.launch {
                                while (flying && multiplier < crashAt) {
                                    delay(90)
                                    multiplier += (0.04 + (multiplier - 1.0) * 0.055)
                                }
                                if (flying) {
                                    flying = false
                                    crashed = true
                                    isWin = false
                                    val msg = "💥 Crashed at ${CasinoDeck.formatMult(multiplier)}!"
                                    actions.creditWin("Crash Aviator", 0L, msg) { status = msg }
                                }
                            }
                        } else if (res is RepoResult.Error) {
                            status = res.message
                            isWin = false
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("crash_fly_button")
            ) {
                Text("Fly Aviator (${formatPoints(bet)} pts)")
            }
        } else {
            Button(
                onClick = {
                    if (!flying) return@Button
                    crashJob?.cancel()
                    flying = false
                    cashedOut = true
                    val payout = (activeBet * multiplier).roundToLong()
                    val msg = "💰 Cashed out at ${CasinoDeck.formatMult(multiplier)} (+${formatPoints(payout)} pts)!"
                    actions.creditWin("Crash Aviator", payout, msg) {
                        isWin = true
                        status = msg
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = extras.success),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("crash_cashout_button")
            ) {
                Text("Cash Out ${formatPoints((activeBet * multiplier).roundToLong())} pts")
            }
        }
    }
}

// 14) MINES (5x5 Grid)
@Composable
fun MinesGame(user: UserEntity, actions: CasinoGameActions) {
    val extras = SpinEarnTokens.extras
    val haptic = LocalHapticFeedback.current

    var bet by remember { mutableLongStateOf(25L) }
    var activeBet by remember { mutableLongStateOf(0L) }
    var bombCount by remember { mutableIntStateOf(5) }
    var bombs by remember { mutableStateOf<Set<Int>>(emptySet()) }
    val revealed = remember { mutableStateListOf<Int>() }
    var inRound by remember { mutableStateOf(false) }
    var busted by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Pick gems, dodge bombs, cash out anytime!") }
    var isWin by remember { mutableStateOf<Boolean?>(null) }

    val safeRevealed = revealed.count { it !in bombs }
    val stepFactor = when (bombCount) {
        3 -> 1.18
        5 -> 1.32
        else -> 1.48
    }
    val currentMult = if (safeRevealed == 0) 1.0 else Math.pow(stepFactor, safeRevealed.toDouble()).coerceAtMost(20.0)

    GameStageCard(
        title = "Mines",
        subtitle = "25 tiles • Find diamonds, avoid bombs",
        badge = if (inRound) CasinoDeck.formatMult(currentMult) else "$bombCount bombs",
        accent = Color(0xFF0EA5E9)
    ) {
        if (!inRound) {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                listOf(3, 5, 7).forEachIndexed { idx, count ->
                    SegmentedButton(
                        selected = bombCount == count,
                        onClick = { bombCount = count },
                        shape = SegmentedButtonDefaults.itemShape(idx, 3)
                    ) { Text("$count Bombs") }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (r in 0 until 5) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (c in 0 until 5) {
                        val idx = r * 5 + c
                        val isOpen = idx in revealed || busted
                        val isBomb = idx in bombs
                        val bg = when {
                            !isOpen -> Color(0xFF1E293B)
                            isBomb -> Color(0xFFDC2626)
                            else -> Color(0xFF0EA5E9)
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(bg)
                                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(10.dp))
                                .clickable(enabled = inRound && idx !in revealed) {
                                    revealed.add(idx)
                                    if (idx in bombs) {
                                        inRound = false
                                        busted = true
                                        isWin = false
                                        actions.creditWin("Mines", 0L, "Hit a bomb after $safeRevealed gems") {
                                            status = "💣 Boom! Hit a bomb."
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        }
                                    } else {
                                        isWin = true
                                        status = "💎 Gem found! Multiplier: ${CasinoDeck.formatMult(currentMult)}"
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = when {
                                    !isOpen -> "?"
                                    isBomb -> "💣"
                                    else -> "💎"
                                },
                                fontSize = 18.sp,
                                color = Color.White.copy(alpha = if (isOpen) 1f else 0.35f)
                            )
                        }
                    }
                }
            }
        }

        if (!inRound) {
            BetChipBar(bet, user.points, true, { bet = it })
        }
        GameStatusBanner(status, isWin)

        if (!inRound) {
            Button(
                onClick = {
                    actions.startWager("Mines", bet) { res ->
                        if (res is RepoResult.Success) {
                            activeBet = bet
                            revealed.clear()
                            bombs = (0 until 25).shuffled(Random).take(bombCount).toSet()
                            busted = false
                            inRound = true
                            isWin = null
                            status = "Tap tiles to uncover diamonds!"
                        } else if (res is RepoResult.Error) {
                            status = res.message
                            isWin = false
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0EA5E9)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("mines_start_button")
            ) {
                Text("Start Mines (${formatPoints(bet)} pts)")
            }
        } else {
            Button(
                onClick = {
                    val payout = (activeBet * currentMult).roundToLong()
                    inRound = false
                    busted = true
                    actions.creditWin("Mines", payout, "Cashed out $safeRevealed gems (${CasinoDeck.formatMult(currentMult)})") {
                        isWin = true
                        status = "💰 Cashed out ${formatPoints(payout)} pts!"
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                },
                enabled = safeRevealed > 0,
                colors = ButtonDefaults.buttonColors(containerColor = extras.success),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text(
                    if (safeRevealed > 0) "Cash Out ${formatPoints((activeBet * currentMult).roundToLong())} pts"
                    else "Pick a tile first"
                )
            }
        }
    }
}

// 15) TOWER CLIMB
@Composable
fun TowerClimbGame(user: UserEntity, actions: CasinoGameActions) {
    val extras = SpinEarnTokens.extras
    val haptic = LocalHapticFeedback.current
    val floorMultipliers = remember { listOf(1.4, 2.0, 2.9, 4.2, 6.5, 11.0) }

    var bet by remember { mutableLongStateOf(25L) }
    var activeBet by remember { mutableLongStateOf(0L) }
    var currentFloor by remember { mutableIntStateOf(0) } // 0..6
    var traps by remember { mutableStateOf<List<Int>>(emptyList()) }
    var chosenDoors by remember { mutableStateOf<List<Int>>(emptyList()) }
    var inRound by remember { mutableStateOf(false) }
    var busted by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Climb 6 floors — 2 safe gems, 1 skull per floor!") }
    var isWin by remember { mutableStateOf<Boolean?>(null) }

    val earnedMult = if (currentFloor == 0) 1.0 else floorMultipliers[currentFloor - 1]

    GameStageCard(
        title = "Tower Climb",
        subtitle = "6 floors • Dodge the trap door",
        badge = if (currentFloor > 0) "${earnedMult}×" else "Up to 11×",
        accent = Color(0xFFC026D3)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (f in 5 downTo 0) {
                val isCurrent = inRound && f == currentFloor
                val isCleared = f < chosenDoors.size && !(busted && f == currentFloor)
                val trapCol = traps.getOrNull(f) ?: -1
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${floorMultipliers[f]}×",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isCurrent) extras.gold else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(width = 46.dp, height = 24.dp)
                    )
                    for (door in 0 until 3) {
                        val wasPicked = chosenDoors.getOrNull(f) == door
                        val revealRow = isCleared || busted
                        val isTrap = door == trapCol
                        val bg = when {
                            wasPicked && isTrap -> Color(0xFFDC2626)
                            wasPicked && !isTrap -> Color(0xFF16A34A)
                            isCurrent -> Color(0xFFC026D3).copy(alpha = 0.25f)
                            revealRow && isTrap -> Color(0xFF7F1D1D)
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(bg)
                                .border(
                                    width = if (isCurrent) 1.5.dp else 0.dp,
                                    color = if (isCurrent) Color(0xFFC026D3) else Color.Transparent,
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable(enabled = isCurrent) {
                                    chosenDoors = chosenDoors + door
                                    if (door == trapCol) {
                                        inRound = false
                                        busted = true
                                        isWin = false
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
                                            actions.creditWin("Tower Climb", payout, "Cleared all 6 floors (11×)!") {
                                                isWin = true
                                                status = "👑 TOP FLOOR! Won ${formatPoints(payout)} pts!"
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            }
                                        } else {
                                            isWin = true
                                            status = "Floor ${f + 1} safe! Current: ${floorMultipliers[f]}×"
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
                                    isCurrent -> "🚪"
                                    else -> "·"
                                },
                                fontSize = 18.sp
                            )
                        }
                    }
                }
            }
        }

        if (!inRound) {
            BetChipBar(bet, user.points, true, { bet = it })
        }
        GameStatusBanner(status, isWin)

        if (!inRound) {
            Button(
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
                            status = "Pick a door on Floor 1!"
                        } else if (res is RepoResult.Error) {
                            status = res.message
                            isWin = false
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC026D3)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("tower_start_button")
            ) {
                Text("Start Climb (${formatPoints(bet)} pts)")
            }
        } else {
            Button(
                onClick = {
                    val payout = (activeBet * earnedMult).roundToLong()
                    inRound = false
                    busted = true
                    actions.creditWin("Tower Climb", payout, "Cashed out at Floor $currentFloor (${earnedMult}×)") {
                        isWin = true
                        status = "💰 Cashed out ${formatPoints(payout)} pts!"
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                },
                enabled = currentFloor > 0,
                colors = ButtonDefaults.buttonColors(containerColor = extras.success),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text(
                    if (currentFloor > 0) "Cash Out ${formatPoints((activeBet * earnedMult).roundToLong())} pts"
                    else "Clear Floor 1 first"
                )
            }
        }
    }
}
