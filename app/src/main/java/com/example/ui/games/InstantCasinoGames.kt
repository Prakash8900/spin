package com.example.ui.games

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToLong
import kotlin.random.Random

// 1) COIN FLIP
@Composable
fun CoinFlipGame(user: UserEntity, actions: CasinoGameActions) {
    val extras = SpinEarnTokens.extras
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val flipAnim = remember { Animatable(0f) }

    var bet by remember { mutableLongStateOf(25L) }
    var pickHeads by remember { mutableStateOf(true) }
    var flipping by remember { mutableStateOf(false) }
    var landedHeads by remember { mutableStateOf(true) }
    var status by remember { mutableStateOf("Pick Heads or Tails and flip!") }
    var isWin by remember { mutableStateOf<Boolean?>(null) }

    GameStageCard(
        title = "Coin Flip",
        subtitle = "Instant 50/50 toss • 1.95× payout",
        badge = "1.95×",
        accent = extras.gold
    ) {
        Box(
            modifier = Modifier
                .size(136.dp)
                .graphicsLayer {
                    rotationY = flipAnim.value
                    cameraDistance = 12f * density
                }
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(Color(0xFFFFE58F), Color(0xFFF5A623), Color(0xFFB45309))
                    )
                )
                .border(4.dp, Color.White, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (landedHeads) "👑" else "★",
                    fontSize = 40.sp
                )
                Text(
                    text = if (landedHeads) "HEADS" else "TAILS",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = Color(0xFF451A03)
                )
            }
        }

        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            SegmentedButton(
                selected = pickHeads,
                onClick = { pickHeads = true },
                enabled = !flipping,
                shape = SegmentedButtonDefaults.itemShape(0, 2)
            ) { Text("👑 Heads") }
            SegmentedButton(
                selected = !pickHeads,
                onClick = { pickHeads = false },
                enabled = !flipping,
                shape = SegmentedButtonDefaults.itemShape(1, 2)
            ) { Text("★ Tails") }
        }

        BetChipBar(bet, user.points, !flipping, { bet = it })
        GameStatusBanner(status, isWin)

        Button(
            onClick = {
                if (flipping) return@Button
                if (user.points < bet) {
                    status = "Insufficient points for this bet."
                    isWin = false
                    return@Button
                }
                flipping = true
                isWin = null
                status = "Flipping..."
                val resultHeads = Random.nextBoolean()
                val won = resultHeads == pickHeads
                val payout = if (won) (bet * 1.95).roundToLong() else 0L
                val resultName = if (resultHeads) "Heads" else "Tails"
                val detail = if (won) "Won $payout pts ($resultName)" else "Lost $bet pts ($resultName)"

                scope.launch {
                    flipAnim.snapTo(0f)
                    flipAnim.animateTo(1800f, animationSpec = tween(1100))
                    landedHeads = resultHeads
                    actions.settleInstant("Coin Flip", bet, payout, detail) { res ->
                        when (res) {
                            is RepoResult.Success -> {
                                isWin = won
                                status = if (won) "🎉 $resultName! Won ${formatPoints(payout)} pts!" else "Landed $resultName. Better luck next toss!"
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
            },
            enabled = !flipping,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("coin_flip_button")
        ) {
            Text(if (flipping) "Flipping..." else "Flip Coin (${formatPoints(bet)} pts)")
        }
    }
}

// 2) DICE OVER / UNDER
@Composable
fun DiceRollGame(user: UserEntity, actions: CasinoGameActions) {
    val extras = SpinEarnTokens.extras
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    var bet by remember { mutableLongStateOf(25L) }
    var target by remember { mutableFloatStateOf(50f) }
    var rollOver by remember { mutableStateOf(true) }
    var rolling by remember { mutableStateOf(false) }
    var lastRoll by remember { mutableIntStateOf(50) }
    var status by remember { mutableStateOf("Adjust target slider and roll!") }
    var isWin by remember { mutableStateOf<Boolean?>(null) }

    val targetInt = target.toInt()
    val winChance = if (rollOver) (100 - targetInt) else targetInt
    val multiplier = (96.0 / winChance.coerceAtLeast(1)).coerceAtMost(9.5)

    GameStageCard(
        title = "Dice Over/Under",
        subtitle = "Roll 1–100 against your target",
        badge = CasinoDeck.formatMult(multiplier),
        accent = extras.success
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(110.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(
                    Brush.horizontalGradient(listOf(Color(0xFF064E3B), Color(0xFF047857)))
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = lastRoll.toString(),
                    style = MaterialTheme.typography.displaySmall.copy(fontSize = 44.sp),
                    color = Color.White
                )
                Text(
                    text = "Chance: $winChance%  •  Win: ${formatPoints((bet * multiplier).roundToLong())} pts",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFFA7F3D0)
                )
            }
        }

        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            SegmentedButton(
                selected = !rollOver,
                onClick = { rollOver = false },
                enabled = !rolling,
                shape = SegmentedButtonDefaults.itemShape(0, 2)
            ) { Text("Under $targetInt") }
            SegmentedButton(
                selected = rollOver,
                onClick = { rollOver = true },
                enabled = !rolling,
                shape = SegmentedButtonDefaults.itemShape(1, 2)
            ) { Text("Over $targetInt") }
        }

        Column(modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Target: $targetInt", style = MaterialTheme.typography.labelLarge)
                Text("Payout: ${CasinoDeck.formatMult(multiplier)}", style = MaterialTheme.typography.labelLarge, color = extras.success)
            }
            Slider(
                value = target,
                onValueChange = { target = it },
                valueRange = 15f..85f,
                enabled = !rolling
            )
        }

        BetChipBar(bet, user.points, !rolling, { bet = it })
        GameStatusBanner(status, isWin)

        Button(
            onClick = {
                if (rolling) return@Button
                if (user.points < bet) {
                    status = "Insufficient points."
                    isWin = false
                    return@Button
                }
                rolling = true
                isWin = null
                scope.launch {
                    repeat(10) {
                        lastRoll = Random.nextInt(1, 101)
                        delay(55)
                    }
                    val finalRoll = Random.nextInt(1, 101)
                    lastRoll = finalRoll
                    val won = if (rollOver) finalRoll > targetInt else finalRoll < targetInt
                    val payout = if (won) (bet * multiplier).roundToLong() else 0L
                    val detail = if (won) "Rolled $finalRoll, won $payout pts" else "Rolled $finalRoll, lost $bet pts"
                    actions.settleInstant("Dice Over/Under", bet, payout, detail) { res ->
                        when (res) {
                            is RepoResult.Success -> {
                                isWin = won
                                status = if (won) "Rolled $finalRoll! Won ${formatPoints(payout)} pts!" else "Rolled $finalRoll. Missed target."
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
            },
            enabled = !rolling,
            colors = ButtonDefaults.buttonColors(containerColor = extras.success),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("dice_roll_button")
        ) {
            Text(if (rolling) "Rolling..." else "Roll Dice (${formatPoints(bet)} pts)")
        }
    }
}

// 3) 7 UP 7 DOWN
@Composable
fun SevenUpDownGame(user: UserEntity, actions: CasinoGameActions) {
    val extras = SpinEarnTokens.extras
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    var bet by remember { mutableLongStateOf(25L) }
    var choice by remember { mutableStateOf("up") } // down | seven | up
    var die1 by remember { mutableIntStateOf(3) }
    var die2 by remember { mutableIntStateOf(4) }
    var rolling by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Predict the sum of 2 dice!") }
    var isWin by remember { mutableStateOf<Boolean?>(null) }

    GameStageCard(
        title = "7 Up 7 Down",
        subtitle = "2-dice classic • Lucky 7 pays 5×!",
        badge = "5× Lucky 7",
        accent = Color(0xFF0284C7)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Brush.horizontalGradient(listOf(Color(0xFF0C4A6E), Color(0xFF0284C7))))
                .padding(vertical = 20.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            DiceBoxView(die1)
            Spacer(Modifier.width(16.dp))
            Text("+", style = MaterialTheme.typography.headlineLarge, color = Color.White)
            Spacer(Modifier.width(16.dp))
            DiceBoxView(die2)
            Spacer(Modifier.width(16.dp))
            Text("= ${die1 + die2}", style = MaterialTheme.typography.headlineLarge, color = extras.gold)
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                Triple("down", "7 Down (2–6)", "2×"),
                Triple("seven", "Lucky 7", "5×"),
                Triple("up", "7 Up (8–12)", "2×")
            ).forEach { (key, label, mult) ->
                val selected = choice == key
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) Color(0xFF0284C7) else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .weight(1f)
                        .clickable(enabled = !rolling) { choice = key }
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = mult,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) Color.White.copy(alpha = 0.9f) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        BetChipBar(bet, user.points, !rolling, { bet = it })
        GameStatusBanner(status, isWin)

        Button(
            onClick = {
                if (rolling) return@Button
                if (user.points < bet) {
                    status = "Insufficient points."
                    isWin = false
                    return@Button
                }
                rolling = true
                isWin = null
                scope.launch {
                    repeat(10) {
                        die1 = Random.nextInt(1, 7)
                        die2 = Random.nextInt(1, 7)
                        delay(70)
                    }
                    val d1 = Random.nextInt(1, 7)
                    val d2 = Random.nextInt(1, 7)
                    die1 = d1
                    die2 = d2
                    val sum = d1 + d2
                    val outcomeKey = when {
                        sum < 7 -> "down"
                        sum == 7 -> "seven"
                        else -> "up"
                    }
                    val won = outcomeKey == choice
                    val mult = if (outcomeKey == "seven") 5L else 2L
                    val payout = if (won) bet * mult else 0L
                    val detail = if (won) "Sum $sum, won $payout pts" else "Sum $sum, lost $bet pts"
                    actions.settleInstant("7 Up 7 Down", bet, payout, detail) { res ->
                        when (res) {
                            is RepoResult.Success -> {
                                isWin = won
                                status = if (won) "Sum $sum! Won ${formatPoints(payout)} pts!" else "Sum $sum. Try again!"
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
            },
            enabled = !rolling,
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0284C7)),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("seven_up_down_roll_button")
        ) {
            Text(if (rolling) "Rolling..." else "Roll 2 Dice (${formatPoints(bet)} pts)")
        }
    }
}

// 4) COLOR PREDICTION
@Composable
fun ColorPredictionGame(user: UserEntity, actions: CasinoGameActions) {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    var bet by remember { mutableLongStateOf(25L) }
    var pickedColor by remember { mutableStateOf("green") } // red | violet | green
    var lastNumber by remember { mutableIntStateOf(7) }
    var spinning by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Pick Red, Green, or Violet!") }
    var isWin by remember { mutableStateOf<Boolean?>(null) }

    fun colorOf(num: Int): String = when (num) {
        0, 5 -> "violet"
        1, 3, 7, 9 -> "green"
        else -> "red"
    }

    fun bgFor(key: String): Color = when (key) {
        "red" -> Color(0xFFE11D48)
        "green" -> Color(0xFF16A34A)
        else -> Color(0xFF7C3AED)
    }

    GameStageCard(
        title = "Color Prediction",
        subtitle = "0 & 5 = Violet (4.5×) • Odd = Green • Even = Red",
        badge = "4.5× Violet",
        accent = Color(0xFFE11D48)
    ) {
        val currentBg = bgFor(colorOf(lastNumber))
        Box(
            modifier = Modifier
                .size(126.dp)
                .clip(CircleShape)
                .background(currentBg)
                .border(5.dp, Color.White, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = lastNumber.toString(),
                    style = MaterialTheme.typography.displaySmall.copy(fontSize = 44.sp),
                    color = Color.White
                )
                Text(
                    text = colorOf(lastNumber).uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White.copy(alpha = 0.9f)
                )
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                Triple("red", "Red", "2×"),
                Triple("violet", "Violet", "4.5×"),
                Triple("green", "Green", "2×")
            ).forEach { (key, label, mult) ->
                val selected = pickedColor == key
                val col = bgFor(key)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) col else col.copy(alpha = 0.16f),
                    modifier = Modifier
                        .weight(1f)
                        .border(
                            width = if (selected) 2.5.dp else 0.dp,
                            color = if (selected) Color.White else Color.Transparent,
                            shape = RoundedCornerShape(14.dp)
                        )
                        .clickable(enabled = !spinning) { pickedColor = key }
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(label, style = MaterialTheme.typography.titleSmall, color = if (selected) Color.White else col)
                        Text(mult, style = MaterialTheme.typography.labelSmall, color = if (selected) Color.White.copy(alpha = 0.9f) else col)
                    }
                }
            }
        }

        BetChipBar(bet, user.points, !spinning, { bet = it })
        GameStatusBanner(status, isWin)

        Button(
            onClick = {
                if (spinning) return@Button
                if (user.points < bet) {
                    status = "Insufficient points."
                    isWin = false
                    return@Button
                }
                spinning = true
                isWin = null
                scope.launch {
                    repeat(12) {
                        lastNumber = Random.nextInt(10)
                        delay(65)
                    }
                    val resultNum = Random.nextInt(10)
                    lastNumber = resultNum
                    val resultCol = colorOf(resultNum)
                    val won = resultCol == pickedColor
                    val mult = if (resultCol == "violet") 4.5 else 2.0
                    val payout = if (won) (bet * mult).roundToLong() else 0L
                    val detail = if (won) "$resultCol ($resultNum), won $payout pts" else "$resultCol ($resultNum), lost $bet pts"
                    actions.settleInstant("Color Prediction", bet, payout, detail) { res ->
                        when (res) {
                            is RepoResult.Success -> {
                                isWin = won
                                status = if (won) "Hit ${resultCol.uppercase()} #$resultNum! Won ${formatPoints(payout)} pts!" else "Landed ${resultCol.uppercase()} #$resultNum."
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
            },
            enabled = !spinning,
            colors = ButtonDefaults.buttonColors(containerColor = bgFor(pickedColor)),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("color_prediction_button")
        ) {
            Text(if (spinning) "Revealing..." else "Predict ${pickedColor.replaceFirstChar { it.uppercase() }}")
        }
    }
}

// 5) LIMBO ROCKET
@Composable
fun LimboGame(user: UserEntity, actions: CasinoGameActions) {
    val extras = SpinEarnTokens.extras
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    var bet by remember { mutableLongStateOf(25L) }
    var targetMult by remember { mutableFloatStateOf(2.0f) }
    var resultMult by remember { mutableStateOf(1.00) }
    var launching by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Set a target multiplier and launch!") }
    var isWin by remember { mutableStateOf<Boolean?>(null) }

    val targetRounded = ((targetMult * 10f).toInt() / 10.0)
    val chancePct = (96.0 / targetRounded).coerceIn(1.0, 95.0)

    GameStageCard(
        title = "Limbo Rocket",
        subtitle = "Beat your target multiplier to win",
        badge = "${targetRounded}×",
        accent = Color(0xFF2563EB)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(128.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF0F172A), Color(0xFF1E3A8A)))),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = CasinoDeck.formatMult(resultMult),
                    style = MaterialTheme.typography.displaySmall.copy(fontSize = 46.sp),
                    color = when (isWin) {
                        true -> extras.success
                        false -> extras.danger
                        null -> Color.White
                    }
                )
                Text(
                    text = "Target: ${CasinoDeck.formatMult(targetRounded)}  •  Win chance: ${chancePct.toInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFFBFDBFE)
                )
            }
        }

        Column(modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Target Multiplier", style = MaterialTheme.typography.labelLarge)
                Text(
                    "Potential: ${formatPoints((bet * targetRounded).roundToLong())} pts",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Slider(
                value = targetMult,
                onValueChange = { targetMult = it },
                valueRange = 1.2f..25f,
                enabled = !launching
            )
        }

        BetChipBar(bet, user.points, !launching, { bet = it })
        GameStatusBanner(status, isWin)

        Button(
            onClick = {
                if (launching) return@Button
                if (user.points < bet) {
                    status = "Insufficient points."
                    isWin = false
                    return@Button
                }
                launching = true
                isWin = null
                scope.launch {
                    val roll = Random.nextDouble(0.01, 1.0)
                    val rocketPoint = (0.96 / roll).coerceIn(1.0, 100.0)
                    repeat(10) {
                        resultMult = 1.0 + Random.nextDouble(0.1, targetRounded * 1.4)
                        delay(55)
                    }
                    resultMult = rocketPoint
                    val won = rocketPoint >= targetRounded
                    val payout = if (won) (bet * targetRounded).roundToLong() else 0L
                    val detail = if (won) {
                        "Hit ${CasinoDeck.formatMult(rocketPoint)}, won $payout pts"
                    } else {
                        "Crashed at ${CasinoDeck.formatMult(rocketPoint)}"
                    }
                    actions.settleInstant("Limbo Rocket", bet, payout, detail) { res ->
                        when (res) {
                            is RepoResult.Success -> {
                                isWin = won
                                status = if (won) {
                                    "🚀 Hit ${CasinoDeck.formatMult(rocketPoint)}! Won ${formatPoints(payout)} pts!"
                                } else {
                                    "Crashed at ${CasinoDeck.formatMult(rocketPoint)} (below ${CasinoDeck.formatMult(targetRounded)})."
                                }
                                if (won) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                            is RepoResult.Error -> {
                                isWin = false
                                status = res.message
                            }
                        }
                        launching = false
                    }
                }
            },
            enabled = !launching,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("limbo_launch_button")
        ) {
            Text(if (launching) "Launching..." else "Launch Rocket (${formatPoints(bet)} pts)")
        }
    }
}
