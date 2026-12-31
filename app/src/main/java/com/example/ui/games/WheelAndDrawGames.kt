package com.example.ui.games

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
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

// 6) EUROPEAN ROULETTE
@Composable
fun RouletteGame(user: UserEntity, actions: CasinoGameActions) {
    val redNumbers = remember { setOf(1, 3, 5, 7, 9, 12, 14, 16, 18, 19, 21, 23, 25, 27, 30, 32, 34, 36) }
    val wheelOrder = remember {
        listOf(0, 32, 15, 19, 4, 21, 2, 25, 17, 34, 6, 27, 13, 36, 11, 30, 8, 23, 10, 5, 24, 16, 33, 1, 20, 14, 31, 9, 22, 18, 29, 7, 28, 12, 35, 3, 26)
    }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val audio = LocalGameAudio.current
    val rotation = remember { Animatable(0f) }
    val ballAngle = remember { Animatable(270f) }

    var bet by remember { mutableLongStateOf(25L) }
    var selectedBet by remember { mutableStateOf("red") }
    var spinning by remember { mutableStateOf(false) }
    var landedNum by remember { mutableIntStateOf(0) }
    var status by remember { mutableStateOf("Place your chips on the felt & spin the wheel!") }
    var isWin by remember { mutableStateOf<Boolean?>(null) }
    val history = remember { mutableStateListOf<HistoryBead>() }

    GameStageCard(
        title = "European Roulette",
        subtitle = "Mahogany & brass wheel • Green 0 pays 36×",
        badge = "0 = 36×",
        accent = Color(0xFFDC2626)
    ) {
        HistoryBeadRow(beads = history, emptyHint = "RECENT WINNING NUMBERS")

        // Luxury Mahogany Wheel Stage with Orbiting Ivory Ball
        Box(modifier = Modifier.size(262.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.size(252.dp)) {
                val radius = size.minDimension / 2f
                val center = Offset(size.width / 2f, size.height / 2f)
                val sweep = 360f / wheelOrder.size

                // Outer shadow & polished mahogany rim
                drawCircle(color = Color.Black.copy(alpha = 0.55f), radius = radius, center = Offset(center.x, center.y + 4f))
                drawCircle(
                    brush = Brush.sweepGradient(
                        listOf(Color(0xFF451A03), Color(0xFF78350F), Color(0xFF3F1D0B), Color(0xFF92400E), Color(0xFF451A03))
                    ),
                    radius = radius,
                    center = center
                )
                drawCircle(color = CasinoPalette.GoldMid, radius = radius - 3f, center = center, style = Stroke(2.5f))

                val pocketR = radius - 18f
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
                            topLeft = Offset(center.x - pocketR, center.y - pocketR),
                            size = Size(pocketR * 2f, pocketR * 2f)
                        )
                        drawArc(
                            color = CasinoPalette.GoldLight.copy(alpha = 0.5f),
                            startAngle = idx * sweep,
                            sweepAngle = sweep,
                            useCenter = true,
                            topLeft = Offset(center.x - pocketR, center.y - pocketR),
                            size = Size(pocketR * 2f, pocketR * 2f),
                            style = Stroke(1.2f)
                        )

                        // crisp pocket number labels around rim
                        val midDeg = idx * sweep + sweep / 2f
                        val midRad = midDeg * PI / 180.0
                        val nr = pocketR * 0.85f
                        val tx = center.x + (nr * cos(midRad)).toFloat()
                        val ty = center.y + (nr * sin(midRad)).toFloat()
                        drawContext.canvas.nativeCanvas.apply {
                            save()
                            translate(tx, ty)
                            rotate(midDeg + 90f)
                            val paint = Paint().apply {
                                this.color = android.graphics.Color.WHITE
                                textAlign = Paint.Align.CENTER
                                textSize = 15f
                                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                                isAntiAlias = true
                            }
                            drawText(num.toString(), 0f, 5f, paint)
                            restore()
                        }
                    }

                    // Inner brass cross turret spinner
                    val turretR = pocketR * 0.55f
                    drawCircle(
                        brush = Brush.radialGradient(listOf(Color(0xFF78350F), Color(0xFF291205))),
                        radius = turretR,
                        center = center
                    )
                    drawCircle(color = CasinoPalette.GoldMid, radius = turretR, center = center, style = Stroke(3f))
                    for (arm in 0 until 4) {
                        val aRad = (arm * 90.0) * PI / 180.0
                        drawLine(
                            color = CasinoPalette.GoldLight,
                            start = center,
                            end = Offset(center.x + (turretR * 0.85f * cos(aRad)).toFloat(), center.y + (turretR * 0.85f * sin(aRad)).toFloat()),
                            strokeWidth = 6f,
                            cap = StrokeCap.Round
                        )
                    }
                }

                // Orbiting Ivory Ball on outer brass track
                val ballRad = ballAngle.value * PI / 180.0
                val ballTrackR = if (spinning) radius - 12f else pocketR * 0.72f
                val bx = center.x + (ballTrackR * cos(ballRad)).toFloat()
                val by = center.y + (ballTrackR * sin(ballRad)).toFloat()
                drawCircle(color = Color.Black.copy(alpha = 0.5f), radius = 7f, center = Offset(bx + 1f, by + 2f))
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color.White, Color(0xFFE2E8F0), Color(0xFF94A3B8))),
                    radius = 6.5f,
                    center = Offset(bx, by)
                )

                // Center result bezel
                drawCircle(color = Color(0xFF0F172A), radius = 38f, center = center)
                drawCircle(color = CasinoPalette.GoldLight, radius = 38f, center = center, style = Stroke(3f))
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = landedNum.toString(),
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Black),
                    color = when {
                        landedNum == 0 -> Color(0xFF4ADE80)
                        landedNum in redNumbers -> Color(0xFFFCA5A5)
                        else -> Color.White
                    }
                )
                Text("HIT", fontSize = 8.sp, letterSpacing = 1.2.sp, fontWeight = FontWeight.Bold, color = CasinoPalette.GoldLight)
            }

            // Gold marker diamond at 12 o'clock
            Canvas(modifier = Modifier.size(width = 20.dp, height = 20.dp).align(Alignment.TopCenter)) {
                val p = Path().apply {
                    moveTo(size.width / 2f, size.height)
                    lineTo(0f, 2f)
                    lineTo(size.width, 2f)
                    close()
                }
                drawPath(p, color = CasinoPalette.GoldLight)
                drawPath(p, color = Color(0xFF451A03), style = Stroke(2.5f))
            }
        }

        // Authentic Felt Betting Bays
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("red" to ("RED" to Color(0xFFDC2626)), "black" to ("BLACK" to Color(0xFF1F2937))).forEach { (k, info) ->
                    val (label, bg) = info
                    val sel = selectedBet == k
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (sel) bg else bg.copy(alpha = 0.25f),
                        border = BorderStroke(if (sel) 2.dp else 1.dp, if (sel) CasinoPalette.GoldLight else Color.White.copy(alpha = 0.14f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(enabled = !spinning) {
                                audio?.playTap()
                                selectedBet = k
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("$label  (2×)", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black), color = Color.White)
                        }
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("even" to "EVEN 2×", "odd" to "ODD 2×", "zero" to "0  •  36×").forEach { (k, label) ->
                    val sel = selectedBet == k
                    val col = if (k == "zero") Color(0xFF15803D) else Color(0xFF334155)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (sel) col else Color(0xFF131B31),
                        border = BorderStroke(if (sel) 2.dp else 1.dp, if (sel) CasinoPalette.GoldLight else Color.White.copy(alpha = 0.12f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(enabled = !spinning) {
                                audio?.playTap()
                                selectedBet = k
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(label, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold), color = Color.White)
                        }
                    }
                }
            }
        }

        BetChipBar(bet, user.points, !spinning, { bet = it })
        GameStatusBanner(status, isWin)

        CasinoActionButton(
            text = if (spinning) "WHEEL SPINNING..." else "SPIN ROULETTE  •  ${formatPoints(bet)} PTS",
            accent = Color(0xFFB91C1C),
            enabled = !spinning,
            testTag = "roulette_spin_button",
            onClick = {
                if (spinning) return@CasinoActionButton
                if (user.points < bet) {
                    status = "Insufficient points."
                    isWin = false
                    return@CasinoActionButton
                }
                spinning = true
                isWin = null
                status = "Ball orbiting roulette wheel..."
                val winIdx = Random.nextInt(wheelOrder.size)
                val winNum = wheelOrder[winIdx]
                val sweep = 360f / wheelOrder.size
                val segCenter = winIdx * sweep + sweep / 2f
                val targetMod = ((270f - segCenter) % 360f + 360f) % 360f
                val curMod = ((rotation.value % 360f) + 360f) % 360f
                val target = rotation.value + 360f * 5f + ((targetMod - curMod + 360f) % 360f)

                scope.launch {
                    val tickJob = launch {
                        repeat(18) { step ->
                            audio?.playRouletteSpinTick()
                            delay((75L + step * 14L).coerceAtMost(260L))
                        }
                    }
                    val ballJob = launch {
                        ballAngle.snapTo(270f)
                        ballAngle.animateTo(270f - 360f * 7f, tween(2800, easing = CubicBezierEasing(0.18f, 0.85f, 0.25f, 1f)))
                    }
                    rotation.animateTo(target, tween(2800, easing = CubicBezierEasing(0.18f, 0.85f, 0.25f, 1f)))
                    tickJob.cancel()
                    ballJob.join()
                    ballAngle.snapTo(270f)
                    audio?.playRouletteBallBounce()
                    landedNum = winNum
                    val isRed = winNum in redNumbers
                    val beadColor = if (winNum == 0) Color(0xFF16A34A) else if (isRed) Color(0xFFDC2626) else Color(0xFF334155)
                    history.add(0, HistoryBead("$winNum", beadColor))
                    if (history.size > 10) history.removeAt(history.lastIndex)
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
            }
        )
    }
}

// 7) PLINKO
@Composable
fun PlinkoGame(user: UserEntity, actions: CasinoGameActions) {
    val buckets = remember { listOf(10.0, 2.0, 1.5, 0.5, 1.0, 0.5, 1.5, 2.0, 10.0) }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val audio = LocalGameAudio.current

    var bet by remember { mutableLongStateOf(25L) }
    var dropping by remember { mutableStateOf(false) }
    var ballXNorm by remember { mutableFloatStateOf(0.5f) }
    var ballYNorm by remember { mutableFloatStateOf(0.05f) }
    val trail = remember { mutableStateListOf<Offset>() }
    var landedBucket by remember { mutableIntStateOf(-1) }
    var status by remember { mutableStateOf("Drop the glowing gold ball through the pegs!") }
    var isWin by remember { mutableStateOf<Boolean?>(null) }
    val history = remember { mutableStateListOf<HistoryBead>() }

    GameStageCard(
        title = "Neon Plinko",
        subtitle = "Peg pyramid drop • Corner pockets pay 10×!",
        badge = "UP TO 10×",
        accent = Color(0xFF9333EA)
    ) {
        HistoryBeadRow(beads = history, emptyHint = "RECENT BUCKET HITS")

        // Glowing Pyramid Peg Board
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(234.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF0F1029), Color(0xFF1E1B4B), Color(0xFF0A0A1E))))
                .border(1.5.dp, Color(0xFF8B5CF6).copy(alpha = 0.5f), RoundedCornerShape(20.dp))
        ) {
            val rows = 7
            val topPad = 24f
            val bottomPad = 26f
            val usableH = size.height - topPad - bottomPad

            // Ambient center spotlight
            drawCircle(
                brush = Brush.radialGradient(listOf(Color(0xFF8B5CF6).copy(alpha = 0.22f), Color.Transparent)),
                radius = size.minDimension * 0.7f,
                center = Offset(size.width / 2f, size.height * 0.45f)
            )

            // Metallic glowing pegs
            for (r in 0 until rows) {
                val pegsInRow = r + 3
                val y = topPad + (r.toFloat() / (rows - 1)) * usableH
                val rowWidth = size.width * (0.28f + 0.64f * (r.toFloat() / (rows - 1)))
                val startX = (size.width - rowWidth) / 2f
                for (c in 0 until pegsInRow) {
                    val x = startX + (c.toFloat() / (pegsInRow - 1)) * rowWidth
                    drawCircle(color = Color(0xFF8B5CF6).copy(alpha = 0.28f), radius = 10f, center = Offset(x, y))
                    drawCircle(
                        brush = Brush.radialGradient(listOf(Color.White, Color(0xFFCBD5E1))),
                        radius = 5.5f,
                        center = Offset(x, y)
                    )
                }
            }

            // Motion trail dots behind golden ball
            trail.forEachIndexed { idx, pt ->
                val alpha = (1f - (idx + 1).toFloat() / (trail.size + 1)).coerceIn(0.1f, 0.55f)
                drawCircle(
                    color = CasinoPalette.GoldMid.copy(alpha = alpha),
                    radius = (11f - idx * 1.4f).coerceAtLeast(3f),
                    center = Offset(pt.x * size.width, pt.y * size.height)
                )
            }

            // Glowing Golden Ball
            if (dropping || landedBucket >= 0) {
                val bx = ballXNorm * size.width
                val by = ballYNorm * size.height
                drawCircle(color = CasinoPalette.GoldMid.copy(alpha = 0.42f), radius = 20f, center = Offset(bx, by))
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color.White, CasinoPalette.GoldLight, CasinoPalette.GoldMid)),
                    radius = 12f,
                    center = Offset(bx, by)
                )
            }
        }

        // Vibrant 3D Multiplier Buckets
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
                        .height(38.dp)
                        .shadow(if (isHit) 10.dp else 0.dp, RoundedCornerShape(8.dp))
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isHit) CasinoPalette.GoldLight else col)
                        .border(if (isHit) 2.dp else 0.dp, Color.White, RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${m}×",
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Black,
                        color = if (isHit) Color(0xFF2B1500) else Color.White
                    )
                }
            }
        }

        BetChipBar(bet, user.points, !dropping, { bet = it })
        GameStatusBanner(status, isWin)

        CasinoActionButton(
            text = if (dropping) "BALL DROPPING..." else "DROP BALL  •  ${formatPoints(bet)} PTS",
            accent = Color(0xFF9333EA),
            enabled = !dropping,
            testTag = "plinko_drop_button",
            onClick = {
                if (dropping) return@CasinoActionButton
                if (user.points < bet) {
                    status = "Insufficient points."
                    isWin = false
                    return@CasinoActionButton
                }
                dropping = true
                isWin = null
                landedBucket = -1
                trail.clear()
                scope.launch {
                    var rights = 0
                    val steps = 8
                    ballXNorm = 0.5f
                    ballYNorm = 0.06f
                    for (s in 1..steps) {
                        delay(130)
                        trail.add(0, Offset(ballXNorm, ballYNorm))
                        if (trail.size > 5) trail.removeAt(trail.lastIndex)
                        val goRight = Random.nextBoolean()
                        if (goRight) rights++
                        val spread = (rights - s / 2f) * 0.095f
                        ballXNorm = (0.5f + spread).coerceIn(0.08f, 0.92f)
                        ballYNorm = 0.08f + (s.toFloat() / steps) * 0.84f
                        audio?.playPlinkoPeg(s - 1)
                    }
                    val bucketIdx = rights.coerceIn(0, buckets.lastIndex)
                    landedBucket = bucketIdx
                    val mult = buckets[bucketIdx]
                    val payout = (bet * mult).roundToLong()
                    val won = payout > bet
                    val bCol = if (mult >= 2.0) CasinoPalette.GoldMid else if (mult >= 1.0) Color(0xFF22C55E) else Color(0xFF64748B)
                    history.add(0, HistoryBead("${mult}×", bCol))
                    if (history.size > 10) history.removeAt(history.lastIndex)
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
            }
        )
    }
}

// 8) KENO DRAW
@Composable
fun KenoGame(user: UserEntity, actions: CasinoGameActions) {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val audio = LocalGameAudio.current
    val selected = remember { mutableStateListOf<Int>() }
    val drawnOrder = remember { mutableStateListOf<Int>() }
    var bet by remember { mutableLongStateOf(25L) }
    var drawing by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Pick 3–5 lucky numbers or tap Quick Pick!") }
    var isWin by remember { mutableStateOf<Boolean?>(null) }

    val drawnSet = drawnOrder.toSet()

    GameStageCard(
        title = "Keno Draw",
        subtitle = "Electronic lottery draw • 5/5 pays 25×!",
        badge = "UP TO 25×",
        accent = Color(0xFF14B8A6)
    ) {
        // Golden 3D Lottery Ball Draw Tray
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Brush.horizontalGradient(listOf(Color(0xFF042F2E), Color(0xFF0F172A), Color(0xFF042F2E))))
                .border(1.5.dp, Color(0xFF14B8A6).copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                .padding(vertical = 10.dp, horizontal = 12.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (slot in 0 until 5) {
                val num = drawnOrder.getOrNull(slot)
                val isMatch = num != null && num in selected
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .shadow(if (num != null) 8.dp else 0.dp, CircleShape)
                        .clip(CircleShape)
                        .background(
                            when {
                                num == null -> Brush.radialGradient(listOf(Color(0xFF1E293B), Color(0xFF0F172A)))
                                isMatch -> Brush.radialGradient(listOf(Color(0xFF86EFAC), Color(0xFF16A34A), Color(0xFF14532D)))
                                else -> Brush.radialGradient(listOf(Color(0xFFFFF3C4), CasinoPalette.GoldMid, Color(0xFF92400E)))
                            }
                        )
                        .border(1.5.dp, if (num != null) Color.White else Color.White.copy(alpha = 0.14f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = num?.toString() ?: "?",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                        color = if (num == null) CasinoPalette.MutedText else if (isMatch) Color.White else Color(0xFF2B1500)
                    )
                }
            }
        }

        // Quick Pick & Clear Controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "SELECTED: ${selected.size}/5",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = 0.6.sp),
                color = Color(0xFF5EEAD4)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF14B8A6).copy(alpha = 0.2f),
                    border = BorderStroke(1.dp, Color(0xFF14B8A6).copy(alpha = 0.6f)),
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(enabled = !drawing) {
                            audio?.playTap()
                            selected.clear()
                            selected.addAll((1..20).shuffled(Random).take(5).sorted())
                        }
                ) {
                    Box(modifier = Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                        Text("⚡ QUICK 5", fontSize = 11.sp, fontWeight = FontWeight.Black, color = Color(0xFF99F6E4))
                    }
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color.White.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(enabled = !drawing && selected.isNotEmpty()) {
                            audio?.playTap()
                            selected.clear()
                        }
                ) {
                    Box(modifier = Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                        Text("CLEAR", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = CasinoPalette.MutedText)
                    }
                }
            }
        }

        // Tactile 4x5 Glass Tile Board
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFF060B12))
                .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(18.dp))
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            for (row in 0 until 4) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    for (col in 1..5) {
                        val num = row * 5 + col
                        val isPicked = num in selected
                        val isDrawn = num in drawnSet
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(
                                    when {
                                        isPicked && isDrawn -> Brush.verticalGradient(listOf(Color(0xFF22C55E), Color(0xFF15803D)))
                                        isDrawn -> Brush.verticalGradient(listOf(CasinoPalette.GoldMid, CasinoPalette.GoldDark))
                                        isPicked -> Brush.verticalGradient(listOf(Color(0xFF14B8A6), Color(0xFF0F766E)))
                                        else -> Brush.verticalGradient(listOf(Color(0xFF1E293B), Color(0xFF0F172A)))
                                    }
                                )
                                .border(
                                    width = if (isPicked || isDrawn) 1.8.dp else 1.dp,
                                    color = when {
                                        isPicked && isDrawn -> Color(0xFF86EFAC)
                                        isDrawn -> CasinoPalette.GoldLight
                                        isPicked -> Color(0xFF5EEAD4)
                                        else -> Color.White.copy(alpha = 0.1f)
                                    },
                                    shape = RoundedCornerShape(11.dp)
                                )
                                .clickable(enabled = !drawing) {
                                    audio?.playTap()
                                    if (isPicked) selected.remove(num)
                                    else if (selected.size < 5) selected.add(num)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = num.toString(),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                                color = if (isDrawn && !isPicked) Color(0xFF2B1500) else Color.White
                            )
                        }
                    }
                }
            }
        }

        BetChipBar(bet, user.points, !drawing, { bet = it })
        GameStatusBanner(status, isWin)

        CasinoActionButton(
            text = if (drawing) "DRAWING BALLS..." else "DRAW 5 BALLS  •  ${formatPoints(bet)} PTS",
            accent = Color(0xFF0D9488),
            enabled = !drawing,
            testTag = "keno_draw_button",
            onClick = {
                if (drawing) return@CasinoActionButton
                if (selected.size < 3) {
                    status = "Please select at least 3 numbers."
                    isWin = false
                    return@CasinoActionButton
                }
                if (user.points < bet) {
                    status = "Insufficient points."
                    isWin = false
                    return@CasinoActionButton
                }
                drawing = true
                isWin = null
                drawnOrder.clear()
                val picks = selected.toSet()
                val drawList = (1..20).shuffled(Random).take(5)

                scope.launch {
                    drawList.forEachIndexed { idx, n ->
                        delay(220)
                        drawnOrder.add(n)
                        audio?.playKenoBallPop(idx)
                    }
                    val hits = picks.intersect(drawnOrder.toSet()).size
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
            }
        )
    }
}
