package com.example.ui.games

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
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
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.random.Random

// 6) EUROPEAN ROULETTE
@Composable
fun RouletteGame(user: UserEntity, actions: CasinoGameActions) {
    val redNumbers = remember { setOf(1, 3, 5, 7, 9, 12, 14, 16, 18, 19, 21, 23, 25, 27, 30, 32, 34, 36) }
    val wheelOrder = remember {
        listOf(0, 32, 15, 19, 4, 21, 2, 25, 17, 34, 6, 27, 13, 36, 11, 30, 8, 23, 10, 5, 24, 16, 33, 1, 20, 14, 31, 9, 22, 18, 29, 7, 28, 12, 35, 3, 26)
    }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val rotation = remember { Animatable(0f) }

    var bet by remember { mutableLongStateOf(25L) }
    var selectedBet by remember { mutableStateOf("red") } // red | black | even | odd | zero
    var spinning by remember { mutableStateOf(false) }
    var landedNum by remember { mutableIntStateOf(0) }
    var status by remember { mutableStateOf("Pick a bet type and spin the wheel!") }
    var isWin by remember { mutableStateOf<Boolean?>(null) }

    GameStageCard(
        title = "European Roulette",
        subtitle = "0–36 classic wheel • Green 0 pays 36×",
        badge = "36× on 0",
        accent = Color(0xFFB91C1C)
    ) {
        Box(modifier = Modifier.size(230.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.size(214.dp)) {
                val radius = size.minDimension / 2f
                val center = Offset(size.width / 2f, size.height / 2f)
                val sweep = 360f / wheelOrder.size

                drawCircle(color = Color(0xFF451A03), radius = radius, center = center)
                rotate(rotation.value, pivot = center) {
                    wheelOrder.forEachIndexed { idx, num ->
                        val color = when {
                            num == 0 -> Color(0xFF15803D)
                            num in redNumbers -> Color(0xFFDC2626)
                            else -> Color(0xFF111827)
                        }
                        drawArc(
                            color = color,
                            startAngle = idx * sweep,
                            sweepAngle = sweep,
                            useCenter = true,
                            topLeft = Offset(10f, 10f),
                            size = androidx.compose.ui.geometry.Size(size.width - 20f, size.height - 20f)
                        )
                    }
                }
                drawCircle(color = Color(0xFFD97706), radius = radius - 10f, center = center, style = Stroke(4f))
                drawCircle(color = Color(0xFF1E293B), radius = 48f, center = center)
                drawCircle(color = Color(0xFFF5A623), radius = 48f, center = center, style = Stroke(3f))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = landedNum.toString(),
                    style = MaterialTheme.typography.headlineLarge,
                    color = when {
                        landedNum == 0 -> Color(0xFF4ADE80)
                        landedNum in redNumbers -> Color(0xFFFCA5A5)
                        else -> Color.White
                    }
                )
                Text("RESULT", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.7f))
            }
            Canvas(
                modifier = Modifier
                    .size(width = 24.dp, height = 22.dp)
                    .align(Alignment.TopCenter)
            ) {
                val p = Path().apply {
                    moveTo(size.width / 2f, size.height)
                    lineTo(0f, 0f)
                    lineTo(size.width, 0f)
                    close()
                }
                drawPath(p, color = Color(0xFFF5A623))
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("red" to "Red (2×)", "black" to "Black (2×)").forEach { (k, label) ->
                    val sel = selectedBet == k
                    val bg = if (k == "red") Color(0xFFDC2626) else Color(0xFF1F2937)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (sel) bg else bg.copy(alpha = 0.16f),
                        modifier = Modifier
                            .weight(1f)
                            .clickable(enabled = !spinning) { selectedBet = k }
                    ) {
                        Box(modifier = Modifier.padding(vertical = 11.dp), contentAlignment = Alignment.Center) {
                            Text(label, style = MaterialTheme.typography.labelLarge, color = if (sel) Color.White else MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("even" to "Even (2×)", "odd" to "Odd (2×)", "zero" to "0 (36×)").forEach { (k, label) ->
                    val sel = selectedBet == k
                    val col = if (k == "zero") Color(0xFF15803D) else MaterialTheme.colorScheme.primary
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (sel) col else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .weight(1f)
                            .clickable(enabled = !spinning) { selectedBet = k }
                    ) {
                        Box(modifier = Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                            Text(label, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = if (sel) Color.White else MaterialTheme.colorScheme.onSurface)
                        }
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
                status = "Wheel spinning..."
                val winIdx = Random.nextInt(wheelOrder.size)
                val winNum = wheelOrder[winIdx]
                val sweep = 360f / wheelOrder.size
                val segCenter = winIdx * sweep + sweep / 2f
                val targetMod = ((270f - segCenter) % 360f + 360f) % 360f
                val curMod = ((rotation.value % 360f) + 360f) % 360f
                val target = rotation.value + 360f * 5f + ((targetMod - curMod + 360f) % 360f)

                scope.launch {
                    rotation.animateTo(target, tween(2800, easing = CubicBezierEasing(0.18f, 0.85f, 0.25f, 1f)))
                    landedNum = winNum
                    val isRed = winNum in redNumbers
                    val won = when (selectedBet) {
                        "red" -> isRed
                        "black" -> winNum != 0 && !isRed
                        "even" -> winNum != 0 && winNum % 2 == 0
                        "odd" -> winNum % 2 == 1
                        "zero" -> winNum == 0
                        else -> false
                    }
                    val mult = if (selectedBet == "zero") 36L else 2L
                    val payout = if (won) bet * mult else 0L
                    val colName = if (winNum == 0) "Green" else if (isRed) "Red" else "Black"
                    val detail = if (won) "$colName $winNum, won $payout pts" else "$colName $winNum, lost $bet pts"
                    actions.settleInstant("Roulette", bet, payout, detail) { res ->
                        when (res) {
                            is RepoResult.Success -> {
                                isWin = won
                                status = if (won) "🎉 $colName $winNum! Won ${formatPoints(payout)} pts!" else "Landed $colName $winNum."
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
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB91C1C)),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("roulette_spin_button")
        ) {
            Text(if (spinning) "Spinning..." else "Spin Roulette (${formatPoints(bet)} pts)")
        }
    }
}

// 7) PLINKO
@Composable
fun PlinkoGame(user: UserEntity, actions: CasinoGameActions) {
    val buckets = remember { listOf(10.0, 2.0, 1.5, 0.5, 1.0, 0.5, 1.5, 2.0, 10.0) }
    val extras = SpinEarnTokens.extras
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    var bet by remember { mutableLongStateOf(25L) }
    var dropping by remember { mutableStateOf(false) }
    var ballXNorm by remember { mutableFloatStateOf(0.5f) }
    var ballYNorm by remember { mutableFloatStateOf(0.05f) }
    var landedBucket by remember { mutableIntStateOf(-1) }
    var status by remember { mutableStateOf("Drop the ball through the pegs!") }
    var isWin by remember { mutableStateOf<Boolean?>(null) }

    GameStageCard(
        title = "Plinko",
        subtitle = "Watch the ball bounce to multipliers",
        badge = "Up to 10×",
        accent = extras.plum
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF1E1B4B), Color(0xFF312E81))))
        ) {
            val rows = 7
            val topPad = 24f
            val bottomPad = 42f
            val usableH = size.height - topPad - bottomPad

            for (r in 0 until rows) {
                val pegsInRow = r + 3
                val y = topPad + (r.toFloat() / (rows - 1)) * usableH
                val rowWidth = size.width * (0.28f + 0.62f * (r.toFloat() / (rows - 1)))
                val startX = (size.width - rowWidth) / 2f
                for (c in 0 until pegsInRow) {
                    val x = if (pegsInRow == 1) size.width / 2f else startX + (c.toFloat() / (pegsInRow - 1)) * rowWidth
                    drawCircle(color = Color.White.copy(alpha = 0.85f), radius = 6f, center = Offset(x, y))
                }
            }

            // Ball
            if (dropping || landedBucket >= 0) {
                drawCircle(
                    color = Color(0xFFF5A623),
                    radius = 12f,
                    center = Offset(ballXNorm * size.width, ballYNorm * size.height)
                )
                drawCircle(
                    color = Color.White,
                    radius = 4f,
                    center = Offset(ballXNorm * size.width - 3f, ballYNorm * size.height - 3f)
                )
            }
        }

        // Multiplier buckets
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            buckets.forEachIndexed { idx, m ->
                val isHit = idx == landedBucket
                val col = when {
                    m >= 10.0 -> Color(0xFFDC2626)
                    m >= 2.0 -> Color(0xFFEA580C)
                    m >= 1.5 -> Color(0xFFD97706)
                    m >= 1.0 -> Color(0xFF16A34A)
                    else -> Color(0xFF475569)
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isHit) extras.gold else col),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${m}×",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isHit) Color(0xFF2B1B00) else Color.White
                    )
                }
            }
        }

        BetChipBar(bet, user.points, !dropping, { bet = it })
        GameStatusBanner(status, isWin)

        Button(
            onClick = {
                if (dropping) return@Button
                if (user.points < bet) {
                    status = "Insufficient points."
                    isWin = false
                    return@Button
                }
                dropping = true
                isWin = null
                landedBucket = -1
                scope.launch {
                    var rights = 0
                    val steps = 8
                    ballXNorm = 0.5f
                    ballYNorm = 0.06f
                    for (s in 1..steps) {
                        delay(130)
                        val goRight = Random.nextBoolean()
                        if (goRight) rights++
                        val spread = (rights - s / 2f) * 0.095f
                        ballXNorm = (0.5f + spread).coerceIn(0.08f, 0.92f)
                        ballYNorm = 0.08f + (s.toFloat() / steps) * 0.80f
                    }
                    val bucketIdx = rights.coerceIn(0, buckets.lastIndex)
                    landedBucket = bucketIdx
                    val mult = buckets[bucketIdx]
                    val payout = (bet * mult).roundToLong()
                    val won = payout > bet
                    val detail = "Bucket ${mult}×, payout $payout pts"
                    actions.settleInstant("Plinko", bet, payout, detail) { res ->
                        when (res) {
                            is RepoResult.Success -> {
                                isWin = payout >= bet
                                status = if (won) "🎯 Hit ${mult}×! Won ${formatPoints(payout)} pts!" else "Landed ${mult}× (${formatPoints(payout)} pts)."
                                if (won) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                            is RepoResult.Error -> {
                                isWin = false
                                status = res.message
                            }
                        }
                        dropping = false
                    }
                }
            },
            enabled = !dropping,
            colors = ButtonDefaults.buttonColors(containerColor = extras.plum),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("plinko_drop_button")
        ) {
            Text(if (dropping) "Dropping..." else "Drop Ball (${formatPoints(bet)} pts)")
        }
    }
}

// 8) KENO DRAW
@Composable
fun KenoGame(user: UserEntity, actions: CasinoGameActions) {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val selected = remember { mutableStateListOf<Int>() }
    var drawn by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var bet by remember { mutableLongStateOf(25L) }
    var drawing by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Pick 3 to 5 numbers (1–20) then draw!") }
    var isWin by remember { mutableStateOf<Boolean?>(null) }

    GameStageCard(
        title = "Keno Draw",
        subtitle = "Pick 3–5 numbers • 5 lucky balls drawn",
        badge = "Up to 25×",
        accent = Color(0xFF0D9488)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (row in 0 until 4) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (col in 1..5) {
                        val num = row * 5 + col
                        val isPicked = num in selected
                        val isDrawn = num in drawn
                        val bg = when {
                            isPicked && isDrawn -> Color(0xFF16A34A)
                            isDrawn -> Color(0xFFF5A623)
                            isPicked -> Color(0xFF0D9488)
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        }
                        val fg = if (isPicked || isDrawn) Color.White else MaterialTheme.colorScheme.onSurface
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(bg)
                                .clickable(enabled = !drawing) {
                                    if (isPicked) selected.remove(num)
                                    else if (selected.size < 5) selected.add(num)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = num.toString(),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = fg
                            )
                        }
                    }
                }
            }
        }

        Text(
            text = "Selected: ${selected.size}/5  •  Green = Match, Gold = Drawn",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        BetChipBar(bet, user.points, !drawing, { bet = it })
        GameStatusBanner(status, isWin)

        Button(
            onClick = {
                if (drawing) return@Button
                if (selected.size < 3) {
                    status = "Please select at least 3 numbers."
                    isWin = false
                    return@Button
                }
                if (user.points < bet) {
                    status = "Insufficient points."
                    isWin = false
                    return@Button
                }
                drawing = true
                isWin = null
                drawn = emptySet()
                val picks = selected.toSet()
                val drawList = (1..20).shuffled(Random).take(5)

                scope.launch {
                    val temp = mutableSetOf<Int>()
                    drawList.forEach { n ->
                        delay(220)
                        temp.add(n)
                        drawn = temp.toSet()
                    }
                    val hits = picks.intersect(drawn).size
                    val mult = when (picks.size) {
                        3 -> when (hits) { 3 -> 15.0; 2 -> 2.5; 1 -> 0.5; else -> 0.0 }
                        4 -> when (hits) { 4 -> 20.0; 3 -> 5.0; 2 -> 1.5; else -> 0.0 }
                        else -> when (hits) { 5 -> 25.0; 4 -> 8.0; 3 -> 3.0; 2 -> 1.0; else -> 0.0 }
                    }
                    val payout = (bet * mult).roundToLong()
                    val detail = "$hits match(es), won $payout pts"
                    actions.settleInstant("Keno Draw", bet, payout, detail) { res ->
                        when (res) {
                            is RepoResult.Success -> {
                                isWin = payout > bet
                                status = if (payout > 0) "🎯 $hits match(es) (${mult}×)! Won ${formatPoints(payout)} pts!" else "0 matches. Try another draw!"
                                if (payout > bet) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                            is RepoResult.Error -> {
                                isWin = false
                                status = res.message
                            }
                        }
                        drawing = false
                    }
                }
            },
            enabled = !drawing,
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0D9488)),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("keno_draw_button")
        ) {
            Text(if (drawing) "Drawing..." else "Draw 5 Balls (${formatPoints(bet)} pts)")
        }
    }
}
