package com.example.ui.games

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.RepoResult
import com.example.data.UserEntity
import com.example.ui.formatPoints
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.random.Random

// 1) COIN FLIP
@Composable
fun CoinFlipGame(user: UserEntity, actions: CasinoGameActions) {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val audio = LocalGameAudio.current
    val flipAnim = remember { Animatable(0f) }
    val jumpAnim = remember { Animatable(0f) }

    var bet by remember { mutableLongStateOf(25L) }
    var pickHeads by remember { mutableStateOf(true) }
    var flipping by remember { mutableStateOf(false) }
    var landedHeads by remember { mutableStateOf(true) }
    var status by remember { mutableStateOf("Pick Heads or Tails and flip the sovereign coin!") }
    var isWin by remember { mutableStateOf<Boolean?>(null) }
    val history = remember { mutableStateListOf<HistoryBead>() }

    GameStageCard(
        title = "Coin Flip",
        subtitle = "Instant 50/50 toss • 1.95× sovereign payout",
        badge = "1.95×",
        accent = CasinoPalette.GoldMid
    ) {
        HistoryBeadRow(beads = history, emptyHint = "RECENT TOSSES (H / T)")

        // Spotlight Pedestal Arena
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(186.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(
                    Brush.radialGradient(
                        colors = listOf(Color(0xFF422006), Color(0xFF0E1426)),
                        radius = 340f
                    )
                )
                .border(1.dp, CasinoPalette.GoldMid.copy(alpha = 0.35f), RoundedCornerShape(20.dp)),
            contentAlignment = Alignment.Center
        ) {
            // Dynamic soft coin shadow on pedestal
            val shadowScale = (1f - jumpAnim.value * 0.45f).coerceIn(0.45f, 1f)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 18.dp)
                    .size(width = (108 * shadowScale).dp, height = (16 * shadowScale).dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f * shadowScale))
            )

            // 3D Sculpted Gold/Platinum Sovereign Coin
            val showHeads = if (flipping) ((flipAnim.value / 180f).toInt() % 2 == 0) else landedHeads
            Box(
                modifier = Modifier
                    .size(134.dp)
                    .graphicsLayer {
                        translationY = -jumpAnim.value * 44f
                        rotationY = flipAnim.value
                        cameraDistance = 14f * density
                    }
                    .shadow(16.dp, CircleShape)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            if (showHeads) {
                                listOf(Color(0xFFFFF7D6), Color(0xFFF5A623), Color(0xFFB45309))
                            } else {
                                listOf(Color(0xFFF8FAFC), Color(0xFF94A3B8), Color(0xFF475569))
                            }
                        )
                    )
                    .border(4.dp, if (showHeads) CasinoPalette.GoldLight else Color.White, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                // Milled coin edge notches
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val r = size.minDimension / 2f
                    val center = Offset(size.width / 2f, size.height / 2f)
                    for (i in 0 until 24) {
                        val rad = (i * 15.0) * PI / 180.0
                        drawLine(
                            color = Color.Black.copy(alpha = 0.16f),
                            start = Offset(center.x + (r - 12f) * cos(rad).toFloat(), center.y + (r - 12f) * sin(rad).toFloat()),
                            end = Offset(center.x + (r - 5f) * cos(rad).toFloat(), center.y + (r - 5f) * sin(rad).toFloat()),
                            strokeWidth = 2f
                        )
                    }
                    drawCircle(
                        color = if (showHeads) Color(0xFF78350F).copy(alpha = 0.4f) else Color(0xFF1E293B).copy(alpha = 0.4f),
                        radius = r - 15f,
                        center = center,
                        style = Stroke(width = 2.5f)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (showHeads) "👑" else "★",
                        fontSize = 38.sp
                    )
                    Text(
                        text = if (showHeads) "HEADS" else "TAILS",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black, letterSpacing = 1.sp),
                        color = if (showHeads) Color(0xFF451A03) else Color(0xFF0F172A)
                    )
                }
            }
        }

        // Embossed Heads / Tails Betting Bays
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf(true to "👑 HEADS", false to "★ TAILS").forEach { (isHeads, label) ->
                val sel = pickHeads == isHeads
                val accent = if (isHeads) CasinoPalette.GoldMid else Color(0xFF94A3B8)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (sel) accent.copy(alpha = 0.25f) else Color(0xFF131B31),
                    border = BorderStroke(if (sel) 2.dp else 1.dp, if (sel) accent else Color.White.copy(alpha = 0.12f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(enabled = !flipping) {
                            audio?.playTap()
                            pickHeads = isHeads
                        }
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(label, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black), color = if (sel) Color.White else CasinoPalette.MutedText)
                        Spacer(Modifier.width(6.dp))
                        Text("1.95×", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = accent)
                    }
                }
            }
        }

        BetChipBar(bet, user.points, !flipping, { bet = it })
        GameStatusBanner(status, isWin)

        CasinoActionButton(
            text = if (flipping) "COIN IN THE AIR..." else "FLIP COIN  •  ${formatPoints(bet)} PTS",
            accent = CasinoPalette.GoldMid,
            contentColor = Color(0xFF2B1500),
            enabled = !flipping,
            testTag = "coin_flip_button",
            onClick = {
                if (flipping) return@CasinoActionButton
                if (user.points < bet) {
                    status = "Insufficient points for this bet."
                    isWin = false
                    return@CasinoActionButton
                }
                flipping = true
                isWin = null
                status = "Tossing sovereign coin..."
                val resultHeads = Random.nextBoolean()
                val won = resultHeads == pickHeads
                val payout = if (won) (bet * 1.95).roundToLong() else 0L
                val resultName = if (resultHeads) "Heads" else "Tails"
                val detail = if (won) "Won $payout pts ($resultName)" else "Lost $bet pts ($resultName)"

                scope.launch {
                    audio?.playCoinToss()
                    val spinSoundJob = launch {
                        delay(160)
                        repeat(5) { step ->
                            audio?.playCoinSpinTick()
                            delay(130L + step * 25L)
                        }
                    }
                    val jumpJob = launch {
                        jumpAnim.animateTo(1f, tween(450, easing = FastOutSlowInEasing))
                        jumpAnim.animateTo(0f, tween(550, easing = FastOutSlowInEasing))
                    }
                    flipAnim.snapTo(0f)
                    flipAnim.animateTo(1800f, animationSpec = tween(1050))
                    spinSoundJob.cancel()
                    jumpJob.join()
                    audio?.playCoinLand()
                    landedHeads = resultHeads
                    history.add(0, HistoryBead(if (resultHeads) "H" else "T", if (resultHeads) CasinoPalette.GoldMid else Color(0xFF94A3B8)))
                    if (history.size > 10) history.removeAt(history.lastIndex)
                    delay(120)
                    actions.settleInstant("Coin Flip", bet, payout, detail) { res ->
                        when (res) {
                            is RepoResult.Success -> {
                                isWin = won
                                status = if (won) "🎉 $resultName! Won ${formatPoints(payout)} pts!" else "Landed $resultName. Try again!"
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                            is RepoResult.Error -> {
                                isWin = false
                                status = res.message
                            }
                        }
                        flipping = false
                    }
                }
            }
        )
    }
}

// 2) DICE OVER / UNDER
@Composable
fun DiceRollGame(user: UserEntity, actions: CasinoGameActions) {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val audio = LocalGameAudio.current

    var bet by remember { mutableLongStateOf(25L) }
    var target by remember { mutableFloatStateOf(50f) }
    var rollOver by remember { mutableStateOf(true) }
    var rolling by remember { mutableStateOf(false) }
    var lastRoll by remember { mutableIntStateOf(50) }
    var status by remember { mutableStateOf("Slide your win zone and roll 1–100!") }
    var isWin by remember { mutableStateOf<Boolean?>(null) }
    val history = remember { mutableStateListOf<HistoryBead>() }

    val targetInt = target.toInt()
    val winChance = if (rollOver) (100 - targetInt) else targetInt
    val multiplier = (96.0 / winChance.coerceAtLeast(1)).coerceAtMost(9.5)

    GameStageCard(
        title = "Dice Over/Under",
        subtitle = "Precision 1–100 slider • Provably crisp odds",
        badge = CasinoDeck.formatMult(multiplier),
        accent = Color(0xFF10B981)
    ) {
        HistoryBeadRow(beads = history, emptyHint = "RECENT ROLLS (1–100)")

        // Digital LED Roll Display + Win Zone Track
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF064E3B), Color(0xFF071A16))))
                .border(1.5.dp, Color(0xFF10B981).copy(alpha = 0.5f), RoundedCornerShape(20.dp))
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = lastRoll.toString(),
                style = MaterialTheme.typography.displayMedium.copy(
                    fontWeight = FontWeight.Black,
                    fontSize = 52.sp
                ),
                color = when (isWin) {
                    true -> Color(0xFF4ADE80)
                    false -> Color(0xFFF87171)
                    null -> Color.White
                }
            )

            // Horizontal Green/Red Win-Zone Probability Bar with Result Marker Pin
            Box(modifier = Modifier.fillMaxWidth().height(34.dp), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxWidth().height(26.dp)) {
                    val trackY = size.height / 2f
                    val trackH = 12.dp.toPx()
                    val splitX = (targetInt / 100f) * size.width
                    val rollX = ((lastRoll.coerceIn(1, 100)) / 100f) * size.width

                    // Left half
                    drawRoundRect(
                        color = if (!rollOver) Color(0xFF22C55E) else Color(0xFFEF4444),
                        topLeft = Offset(0f, trackY - trackH / 2f),
                        size = Size(splitX.coerceAtLeast(4f), trackH),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                    // Right half
                    drawRoundRect(
                        color = if (rollOver) Color(0xFF22C55E) else Color(0xFFEF4444),
                        topLeft = Offset(splitX, trackY - trackH / 2f),
                        size = Size((size.width - splitX).coerceAtLeast(4f), trackH),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                    // Target divider notch
                    drawLine(Color.White, Offset(splitX, 0f), Offset(splitX, size.height), 3f)
                    // Rolled marker pin
                    drawCircle(color = Color.White, radius = 11.dp.toPx(), center = Offset(rollX, trackY))
                    drawCircle(
                        color = when (isWin) {
                            true -> Color(0xFF16A34A)
                            false -> Color(0xFFDC2626)
                            null -> CasinoPalette.GoldMid
                        },
                        radius = 7.dp.toPx(),
                        center = Offset(rollX, trackY)
                    )
                }
            }

            // Live Stats Trio
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                DiceStat("WIN CHANCE", "$winChance%", Color(0xFF86EFAC))
                DiceStat("PAYOUT", CasinoDeck.formatMult(multiplier), CasinoPalette.GoldLight)
                DiceStat("ON WIN", "+${formatPoints((bet * multiplier).roundToLong())}", Color.White)
            }
        }

        // Slider + Over/Under Toggle
        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf(false to "UNDER $targetInt", true to "OVER $targetInt").forEach { (isOver, label) ->
                    val sel = rollOver == isOver
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (sel) Color(0xFF10B981).copy(alpha = 0.25f) else Color(0xFF131B31),
                        border = BorderStroke(if (sel) 1.8.dp else 1.dp, if (sel) Color(0xFF10B981) else Color.White.copy(alpha = 0.12f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(enabled = !rolling) {
                                audio?.playTap()
                                rollOver = isOver
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(label, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold), color = Color.White)
                        }
                    }
                }
            }
            Slider(
                value = target,
                onValueChange = { target = it },
                valueRange = 15f..85f,
                enabled = !rolling,
                colors = SliderDefaults.colors(
                    thumbColor = CasinoPalette.GoldLight,
                    activeTrackColor = Color(0xFF10B981),
                    inactiveTrackColor = Color(0xFF334155)
                )
            )
        }

        BetChipBar(bet, user.points, !rolling, { bet = it })
        GameStatusBanner(status, isWin)

        CasinoActionButton(
            text = if (rolling) "ROLLING..." else "ROLL DICE  •  ${formatPoints(bet)} PTS",
            accent = Color(0xFF10B981),
            enabled = !rolling,
            testTag = "dice_roll_button",
            onClick = {
                if (rolling) return@CasinoActionButton
                if (user.points < bet) {
                    status = "Insufficient points."
                    isWin = false
                    return@CasinoActionButton
                }
                rolling = true
                isWin = null
                scope.launch {
                    repeat(10) { step ->
                        lastRoll = Random.nextInt(1, 101)
                        if (step % 2 == 0) audio?.playDiceRattle()
                        delay(58)
                    }
                    val finalRoll = Random.nextInt(1, 101)
                    lastRoll = finalRoll
                    val won = if (rollOver) finalRoll > targetInt else finalRoll < targetInt
                    val payout = if (won) (bet * multiplier).roundToLong() else 0L
                    history.add(0, HistoryBead(finalRoll.toString(), if (won) Color(0xFF22C55E) else Color(0xFFEF4444)))
                    if (history.size > 9) history.removeAt(history.lastIndex)
                    val detail = if (won) "Rolled $finalRoll, won $payout pts" else "Rolled $finalRoll, lost $bet pts"
                    actions.settleInstant("Dice Over/Under", bet, payout, detail) { res ->
                        when (res) {
                            is RepoResult.Success -> {
                                isWin = won
                                status = if (won) "🎲 Rolled $finalRoll! Won ${formatPoints(payout)} pts!" else "Rolled $finalRoll. Missed target."
                                if (won) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                            is RepoResult.Error -> {
                                isWin = false
                                status = res.message
                            }
                        }
                        rolling = false
                    }
                }
            }
        )
    }
}

@Composable
private fun DiceStat(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, fontSize = 9.sp, letterSpacing = 0.8.sp, fontWeight = FontWeight.Bold, color = CasinoPalette.MutedText)
        Text(value, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black), color = color)
    }
}

// 3) 7 UP 7 DOWN
@Composable
fun SevenUpDownGame(user: UserEntity, actions: CasinoGameActions) {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val audio = LocalGameAudio.current

    var bet by remember { mutableLongStateOf(25L) }
    var choice by remember { mutableStateOf("up") }
    var die1 by remember { mutableIntStateOf(3) }
    var die2 by remember { mutableIntStateOf(4) }
    var tilt1 by remember { mutableFloatStateOf(-6f) }
    var tilt2 by remember { mutableFloatStateOf(7f) }
    var rolling by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Predict the sum of two ivory dice!") }
    var isWin by remember { mutableStateOf<Boolean?>(null) }
    val history = remember { mutableStateListOf<HistoryBead>() }

    GameStageCard(
        title = "7 Up 7 Down",
        subtitle = "Classic 2-dice felt table • Lucky 7 pays 5×!",
        badge = "LUCKY 7 = 5×",
        accent = Color(0xFF0EA5E9)
    ) {
        HistoryBeadRow(beads = history, emptyHint = "RECENT DICE SUMS")

        // Velvet Felt Dice Table
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Brush.radialGradient(listOf(Color(0xFF0C4A6E), Color(0xFF082F49), Color(0xFF041422))))
                .border(2.dp, CasinoPalette.GoldMid.copy(alpha = 0.55f), RoundedCornerShape(22.dp))
                .padding(vertical = 22.dp, horizontal = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DiceBoxView(value = die1, size = 74.dp, rotationDeg = tilt1)
                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .clip(CircleShape)
                        .background(Brush.radialGradient(listOf(CasinoPalette.GoldLight, CasinoPalette.GoldMid)))
                        .border(2.dp, Color.White, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("SUM", fontSize = 8.sp, fontWeight = FontWeight.Black, color = Color(0xFF451A03))
                        Text(
                            text = "${die1 + die2}",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Black),
                            color = Color(0xFF2B1500)
                        )
                    }
                }
                DiceBoxView(value = die2, size = 74.dp, rotationDeg = tilt2)
            }
        }

        // 3 Casino Betting Bays
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                Triple("down", "7 DOWN\n2–6", "2×") to Color(0xFF0284C7),
                Triple("seven", "LUCKY 7\n= 7", "5×") to CasinoPalette.GoldMid,
                Triple("up", "7 UP\n8–12", "2×") to Color(0xFF16A34A)
            ).forEach { (info, col) ->
                val (key, label, mult) = info
                val sel = choice == key
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (sel) col.copy(alpha = 0.28f) else Color(0xFF131B31),
                    border = BorderStroke(if (sel) 2.dp else 1.dp, if (sel) col else Color.White.copy(alpha = 0.12f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(74.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(enabled = !rolling) {
                            audio?.playTap()
                            choice = key
                        }
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(mult, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black), color = if (sel) CasinoPalette.GoldLight else col)
                        Text(
                            label,
                            fontSize = 10.sp,
                            lineHeight = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White.copy(alpha = if (sel) 1f else 0.72f),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            }
        }

        BetChipBar(bet, user.points, !rolling, { bet = it })
        GameStatusBanner(status, isWin)

        CasinoActionButton(
            text = if (rolling) "TUMBLING DICE..." else "ROLL 2 DICE  •  ${formatPoints(bet)} PTS",
            accent = Color(0xFF0284C7),
            enabled = !rolling,
            testTag = "seven_up_down_roll_button",
            onClick = {
                if (rolling) return@CasinoActionButton
                if (user.points < bet) {
                    status = "Insufficient points."
                    isWin = false
                    return@CasinoActionButton
                }
                rolling = true
                isWin = null
                scope.launch {
                    repeat(10) { step ->
                        die1 = Random.nextInt(1, 7)
                        die2 = Random.nextInt(1, 7)
                        tilt1 = Random.nextFloat() * 36f - 18f
                        tilt2 = Random.nextFloat() * 36f - 18f
                        if (step % 2 == 0) audio?.playDiceRattle()
                        delay(72)
                    }
                    val d1 = Random.nextInt(1, 7)
                    val d2 = Random.nextInt(1, 7)
                    die1 = d1; die2 = d2
                    tilt1 = -6f; tilt2 = 7f
                    val sum = d1 + d2
                    val outcomeKey = when {
                        sum < 7 -> "down"
                        sum == 7 -> "seven"
                        else -> "up"
                    }
                    val won = outcomeKey == choice
                    val mult = if (outcomeKey == "seven") 5L else 2L
                    val payout = if (won) bet * mult else 0L
                    val hColor = when (outcomeKey) {
                        "seven" -> CasinoPalette.GoldMid
                        "up" -> Color(0xFF22C55E)
                        else -> Color(0xFF38BDF8)
                    }
                    history.add(0, HistoryBead("$sum", hColor))
                    if (history.size > 10) history.removeAt(history.lastIndex)
                    val detail = if (won) "Sum $sum, won $payout pts" else "Sum $sum, lost $bet pts"
                    actions.settleInstant("7 Up 7 Down", bet, payout, detail) { res ->
                        when (res) {
                            is RepoResult.Success -> {
                                isWin = won
                                status = if (won) "🎲 Sum $sum! Won ${formatPoints(payout)} pts!" else "Sum $sum. Try again!"
                                if (won) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                            is RepoResult.Error -> {
                                isWin = false
                                status = res.message
                            }
                        }
                        rolling = false
                    }
                }
            }
        )
    }
}

// 4) COLOR PREDICTION (Wingo Style)
@Composable
fun ColorPredictionGame(user: UserEntity, actions: CasinoGameActions) {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val audio = LocalGameAudio.current

    var bet by remember { mutableLongStateOf(25L) }
    var pickedColor by remember { mutableStateOf("green") }
    var lastNumber by remember { mutableIntStateOf(7) }
    var spinning by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Pick Red, Violet, or Green to predict 0–9!") }
    var isWin by remember { mutableStateOf<Boolean?>(null) }
    val history = remember { mutableStateListOf<HistoryBead>() }

    fun colorOf(num: Int): String = when (num) {
        0, 5 -> "violet"
        1, 3, 7, 9 -> "green"
        else -> "red"
    }

    fun bgFor(key: String): Color = when (key) {
        "red" -> Color(0xFFE11D48)
        "green" -> Color(0xFF16A34A)
        else -> Color(0xFF8B5CF6)
    }

    GameStageCard(
        title = "Color Prediction",
        subtitle = "0 & 5 = Violet (4.5×) • Odd = Green • Even = Red",
        badge = "VIOLET 4.5×",
        accent = Color(0xFFE11D48)
    ) {
        HistoryBeadRow(beads = history, emptyHint = "RECENT DRAWN ORBS")

        // Glowing Wingo Crystal Orb Stage
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Brush.radialGradient(listOf(bgFor(colorOf(lastNumber)).copy(alpha = 0.28f), Color(0xFF0A0E1B))))
                .border(1.dp, bgFor(colorOf(lastNumber)).copy(alpha = 0.45f), RoundedCornerShape(20.dp))
                .padding(vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val activeCol = bgFor(colorOf(lastNumber))
            Box(
                modifier = Modifier
                    .size(118.dp)
                    .shadow(18.dp, CircleShape, ambientColor = activeCol, spotColor = activeCol)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color.White.copy(alpha = 0.55f), activeCol, activeCol.copy(alpha = 0.65f)),
                            center = Offset(110f, 95f)
                        )
                    )
                    .border(3.5.dp, Color.White.copy(alpha = 0.9f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = lastNumber.toString(),
                        style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Black, fontSize = 44.sp),
                        color = Color.White
                    )
                    Text(
                        text = colorOf(lastNumber).uppercase(),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.2.sp,
                        color = Color.White
                    )
                }
            }

            // Miniature 0–9 Legend Dots
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (0..9).forEach { n ->
                    val c = bgFor(colorOf(n))
                    val active = n == lastNumber
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(if (active) c else c.copy(alpha = 0.28f))
                            .border(if (active) 1.5.dp else 0.dp, Color.White, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("$n", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
        }

        // Color Betting Tiles
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                Triple("red", "RED", "2×"),
                Triple("violet", "VIOLET", "4.5×"),
                Triple("green", "GREEN", "2×")
            ).forEach { (key, label, mult) ->
                val sel = pickedColor == key
                val col = bgFor(key)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (sel) col else col.copy(alpha = 0.18f),
                    border = BorderStroke(if (sel) 2.dp else 1.dp, if (sel) Color.White else col.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(58.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(enabled = !spinning) {
                            audio?.playTap()
                            pickedColor = key
                        }
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(label, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black), color = Color.White)
                        Text(mult, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White.copy(alpha = 0.88f))
                    }
                }
            }
        }

        BetChipBar(bet, user.points, !spinning, { bet = it })
        GameStatusBanner(status, isWin)

        CasinoActionButton(
            text = if (spinning) "REVEALING ORB..." else "BET ${pickedColor.uppercase()}  •  ${formatPoints(bet)} PTS",
            accent = bgFor(pickedColor),
            enabled = !spinning,
            testTag = "color_prediction_button",
            onClick = {
                if (spinning) return@CasinoActionButton
                if (user.points < bet) {
                    status = "Insufficient points."
                    isWin = false
                    return@CasinoActionButton
                }
                spinning = true
                isWin = null
                scope.launch {
                    repeat(12) { step ->
                        lastNumber = Random.nextInt(10)
                        if (step % 2 == 0) audio?.playColorChime(step / 2)
                        delay(65)
                    }
                    val resultNum = Random.nextInt(10)
                    lastNumber = resultNum
                    val resultCol = colorOf(resultNum)
                    val won = resultCol == pickedColor
                    val mult = if (resultCol == "violet") 4.5 else 2.0
                    val payout = if (won) (bet * mult).roundToLong() else 0L
                    history.add(0, HistoryBead("#$resultNum", bgFor(resultCol)))
                    if (history.size > 10) history.removeAt(history.lastIndex)
                    val detail = if (won) "$resultCol ($resultNum), won $payout pts" else "$resultCol ($resultNum), lost $bet pts"
                    actions.settleInstant("Color Prediction", bet, payout, detail) { res ->
                        when (res) {
                            is RepoResult.Success -> {
                                isWin = won
                                status = if (won) "🎯 Hit ${resultCol.uppercase()} #$resultNum! Won ${formatPoints(payout)} pts!" else "Landed ${resultCol.uppercase()} #$resultNum."
                                if (won) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                            is RepoResult.Error -> {
                                isWin = false
                                status = res.message
                            }
                        }
                        spinning = false
                    }
                }
            }
        )
    }
}

// 5) LIMBO ROCKET
@Composable
fun LimboGame(user: UserEntity, actions: CasinoGameActions) {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val audio = LocalGameAudio.current

    var bet by remember { mutableLongStateOf(25L) }
    var targetMult by remember { mutableFloatStateOf(2.0f) }
    var resultMult by remember { mutableStateOf(1.00) }
    var launching by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Set your target multiplier & launch into orbit!") }
    var isWin by remember { mutableStateOf<Boolean?>(null) }
    val history = remember { mutableStateListOf<HistoryBead>() }
    val stars = remember { List(24) { Offset(Random.nextFloat(), Random.nextFloat()) } }

    val targetRounded = ((targetMult * 10f).toInt() / 10.0)
    val chancePct = (96.0 / targetRounded).coerceIn(1.0, 95.0)

    GameStageCard(
        title = "Limbo Rocket",
        subtitle = "Beat your target multiplier to win big",
        badge = "TARGET ${targetRounded}×",
        accent = Color(0xFF3B82F6)
    ) {
        HistoryBeadRow(beads = history, emptyHint = "RECENT ORBIT RESULTS")

        // Deep-Space Launchpad Viewport
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(176.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF020617), Color(0xFF0F172A), Color(0xFF172554))))
                .border(
                    width = 1.5.dp,
                    color = when (isWin) {
                        true -> Color(0xFF22C55E).copy(alpha = 0.8f)
                        false -> Color(0xFFEF4444).copy(alpha = 0.8f)
                        null -> Color(0xFF3B82F6).copy(alpha = 0.45f)
                    },
                    shape = RoundedCornerShape(20.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                stars.forEachIndexed { idx, s ->
                    drawCircle(
                        color = Color.White.copy(alpha = if (idx % 3 == 0) 0.7f else 0.35f),
                        radius = if (idx % 4 == 0) 2.2f else 1.3f,
                        center = Offset(s.x * size.width, s.y * size.height)
                    )
                }
                // Rocket rising subtly on left side
                val alt = ((resultMult - 1.0) / 8.0).coerceIn(0.0, 1.0).toFloat()
                val rx = size.width * 0.14f
                val ry = size.height * (0.78f - alt * 0.52f)
                if (launching || isWin != null) {
                    drawLine(
                        brush = Brush.verticalGradient(listOf(Color(0xFFFDE047), Color(0xFFF97316), Color.Transparent)),
                        start = Offset(rx, ry + 14f),
                        end = Offset(rx, ry + 48f),
                        strokeWidth = 8f,
                        cap = StrokeCap.Round
                    )
                }
                val rocket = Path().apply {
                    moveTo(rx, ry - 18f)
                    lineTo(rx + 9f, ry + 10f)
                    lineTo(rx - 9f, ry + 10f)
                    close()
                }
                drawPath(rocket, color = Color.White)
                drawCircle(color = Color(0xFF38BDF8), radius = 3.5f, center = Offset(rx, ry - 2f))
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = CasinoDeck.formatMult(resultMult),
                    style = MaterialTheme.typography.displayMedium.copy(
                        fontWeight = FontWeight.Black,
                        fontSize = 48.sp
                    ),
                    color = when (isWin) {
                        true -> Color(0xFF4ADE80)
                        false -> Color(0xFFF87171)
                        null -> Color.White
                    }
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color.White.copy(alpha = 0.08f)
                    ) {
                        Text(
                            text = "TARGET ${CasinoDeck.formatMult(targetRounded)}",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF93C5FD),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color.White.copy(alpha = 0.08f)
                    ) {
                        Text(
                            text = "CHANCE ${chancePct.toInt()}%",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = CasinoPalette.GoldLight,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        Column(modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("TARGET MULTIPLIER", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = CasinoPalette.MutedText)
                Text(
                    "WIN: +${formatPoints((bet * targetRounded).roundToLong())} PTS",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = CasinoPalette.GoldLight
                )
            }
            Slider(
                value = targetMult,
                onValueChange = { targetMult = it },
                valueRange = 1.2f..25f,
                enabled = !launching,
                colors = SliderDefaults.colors(
                    thumbColor = CasinoPalette.GoldLight,
                    activeTrackColor = Color(0xFF3B82F6),
                    inactiveTrackColor = Color(0xFF334155)
                )
            )
        }

        BetChipBar(bet, user.points, !launching, { bet = it })
        GameStatusBanner(status, isWin, playDefaultAudio = false)

        CasinoActionButton(
            text = if (launching) "LAUNCHING..." else "LAUNCH ROCKET  •  ${formatPoints(bet)} PTS",
            accent = Color(0xFF2563EB),
            enabled = !launching,
            testTag = "limbo_launch_button",
            onClick = {
                if (launching) return@CasinoActionButton
                if (user.points < bet) {
                    status = "Insufficient points."
                    isWin = false
                    return@CasinoActionButton
                }
                launching = true
                isWin = null
                scope.launch {
                    val roll = Random.nextDouble(0.01, 1.0)
                    val rocketPoint = (0.96 / roll).coerceIn(1.0, 100.0)
                    repeat(10) { step ->
                        resultMult = 1.0 + Random.nextDouble(0.1, targetRounded * 1.4)
                        if (step % 2 == 0) audio?.playRocketTick(1.0 + step * 0.7)
                        delay(60)
                    }
                    resultMult = rocketPoint
                    val won = rocketPoint >= targetRounded
                    val payout = if (won) (bet * targetRounded).roundToLong() else 0L
                    history.add(0, HistoryBead(CasinoDeck.formatMult(rocketPoint), if (won) Color(0xFF22C55E) else Color(0xFFEF4444)))
                    if (history.size > 8) history.removeAt(history.lastIndex)
                    val detail = if (won) {
                        "Hit ${CasinoDeck.formatMult(rocketPoint)}, won $payout pts"
                    } else {
                        "Crashed at ${CasinoDeck.formatMult(rocketPoint)}"
                    }
                    actions.settleInstant("Limbo Rocket", bet, payout, detail) { res ->
                        when (res) {
                            is RepoResult.Success -> {
                                isWin = won
                                if (won) {
                                    audio?.playWin()
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    status = "🚀 Hit ${CasinoDeck.formatMult(rocketPoint)}! Won ${formatPoints(payout)} pts!"
                                } else {
                                    audio?.playRocketCrash()
                                    status = "Crashed at ${CasinoDeck.formatMult(rocketPoint)} (target ${CasinoDeck.formatMult(targetRounded)})."
                                }
                            }
                            is RepoResult.Error -> {
                                isWin = false
                                status = res.message
                            }
                        }
                        launching = false
                    }
                }
            }
        )
    }
}
