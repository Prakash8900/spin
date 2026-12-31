package com.example.ui.games

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.GameAudioManager
import com.example.data.RepoResult
import com.example.ui.formatPoints
import com.example.ui.theme.SpinEarnTokens
import java.security.SecureRandom
import java.util.Locale

val LocalGameAudio = staticCompositionLocalOf<GameAudioManager?> { null }
val LocalConfettiTrigger = staticCompositionLocalOf<() -> Unit> { {} }

// Shared luxury obsidian casino palette tokens for consistent real-game depth
object CasinoPalette {
    val CabinetTop = Color(0xFF0E1426)
    val CabinetBottom = Color(0xFF070A14)
    val PanelDark = Color(0xFF131B31)
    val PanelBorder = Color(0xFF283559)
    val GoldLight = Color(0xFFFFE58F)
    val GoldMid = Color(0xFFF5A623)
    val GoldDark = Color(0xFFB45309)
    val EmeraldFeltLight = Color(0xFF0E5C42)
    val EmeraldFeltDark = Color(0xFF062E22)
    val RubyRed = Color(0xFFEF4444)
    val NeonGreen = Color(0xFF22C55E)
    val NeonCyan = Color(0xFF38BDF8)
    val MutedText = Color(0xFF94A3B8)
}

data class CasinoGameActions(
    val startWager: (gameTitle: String, bet: Long, onResult: (RepoResult<Long>) -> Unit) -> Unit,
    val creditWin: (gameTitle: String, winPoints: Long, detail: String, onResult: (RepoResult<Long>) -> Unit) -> Unit,
    val settleInstant: (gameTitle: String, bet: Long, payout: Long, detail: String, onResult: (RepoResult<Long>) -> Unit) -> Unit
)

data class PlayingCard(
    val rank: Int, // 2..14 (14 = Ace)
    val suit: String // ♠ ♥ ♦ ♣
) {
    val isRed: Boolean get() = suit == "♥" || suit == "♦"
    val rankLabel: String
        get() = when (rank) {
            11 -> "J"
            12 -> "Q"
            13 -> "K"
            14 -> "A"
            else -> rank.toString()
        }
    val blackjackValue: Int
        get() = when {
            rank in 11..13 -> 10
            rank == 14 -> 11
            else -> rank
        }
}

object CasinoDeck {
    private val suits = listOf("♠", "♥", "♦", "♣")
    private val rng = SecureRandom()

    fun drawCard(): PlayingCard {
        val rank = 2 + rng.nextInt(13)
        val suit = suits[rng.nextInt(4)]
        return PlayingCard(rank, suit)
    }

    fun handValue(cards: List<PlayingCard>): Int {
        var total = cards.sumOf { it.blackjackValue }
        var aces = cards.count { it.rank == 14 }
        while (total > 21 && aces > 0) {
            total -= 10
            aces--
        }
        return total
    }

    fun formatMult(m: Double): String = String.format(Locale.US, "%.2f×", m)
}

data class HistoryBead(
    val label: String,
    val color: Color,
    val textColor: Color = Color.White
)

@Composable
fun HistoryBeadRow(
    beads: List<HistoryBead>,
    modifier: Modifier = Modifier,
    emptyHint: String = "LIVE HISTORY"
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color.Black.copy(alpha = 0.28f))
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(CasinoPalette.NeonGreen)
        )
        if (beads.isEmpty()) {
            Text(
                text = emptyHint,
                style = MaterialTheme.typography.labelSmall.copy(
                    letterSpacing = 1.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = CasinoPalette.MutedText.copy(alpha = 0.7f)
            )
        } else {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                contentPadding = PaddingValues(end = 4.dp)
            ) {
                items(beads) { bead ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(bead.color.copy(alpha = 0.24f))
                            .border(1.dp, bead.color.copy(alpha = 0.75f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = bead.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 10.sp
                            ),
                            color = bead.textColor
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CasinoActionButton(
    text: String,
    onClick: () -> Unit,
    accent: Color,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentColor: Color = Color.White,
    testTag: String? = null
) {
    val audio = LocalGameAudio.current
    val darker = Color(
        red = (accent.red * 0.68f).coerceIn(0f, 1f),
        green = (accent.green * 0.68f).coerceIn(0f, 1f),
        blue = (accent.blue * 0.68f).coerceIn(0f, 1f),
        alpha = 1f
    )
    val baseModifier = modifier
        .fillMaxWidth()
        .height(54.dp)
        .let { if (testTag != null) it.testTag(testTag) else it }

    Box(
        modifier = baseModifier
            .shadow(
                elevation = if (enabled) 10.dp else 0.dp,
                shape = RoundedCornerShape(16.dp),
                ambientColor = accent.copy(alpha = 0.45f),
                spotColor = accent.copy(alpha = 0.55f)
            )
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (enabled) {
                    Brush.verticalGradient(listOf(accent, darker))
                } else {
                    Brush.verticalGradient(listOf(Color(0xFF334155), Color(0xFF1E293B)))
                }
            )
            .border(
                width = 1.2.dp,
                color = if (enabled) Color.White.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.08f),
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(enabled = enabled) {
                audio?.playTap()
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        // Glossy top lip highlight
        if (enabled) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(22.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.24f), Color.Transparent)
                        )
                    )
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.5.sp,
                fontSize = 15.sp
            ),
            color = if (enabled) contentColor else Color.White.copy(alpha = 0.45f)
        )
    }
}

@Composable
fun BetChipBar(
    betPoints: Long,
    userPoints: Long,
    enabled: Boolean,
    onBetChange: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val audio = LocalGameAudio.current
    val presets = listOf(
        10L to Color(0xFF0EA5E9),
        25L to Color(0xFF16A34A),
        50L to Color(0xFF9333EA),
        100L to Color(0xFFDC2626),
        250L to Color(0xFFD97706)
    )
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.Black.copy(alpha = 0.30f))
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "WAGER",
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 1.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = CasinoPalette.MutedText
                )
                Text(
                    text = "${formatPoints(betPoints)} pts",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = CasinoPalette.GoldLight
                )
            }
            Text(
                text = "BAL: ${formatPoints(userPoints)}",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.4.sp
                ),
                color = Color(0xFFCBD5E1)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            presets.forEach { (amount, chipColor) ->
                val selected = betPoints == amount
                val scale by animateFloatAsState(
                    targetValue = if (selected) 1.06f else 1f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                    label = "chip_scale"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .scale(scale)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (selected) {
                                Brush.verticalGradient(listOf(chipColor, chipColor.copy(alpha = 0.72f)))
                            } else {
                                Brush.verticalGradient(listOf(Color(0xFF1E293B), Color(0xFF0F172A)))
                            }
                        )
                        .border(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) CasinoPalette.GoldLight else chipColor.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable(enabled = enabled) {
                            audio?.playTap()
                            onBetChange(amount)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    // Inner dashed ring mimicking real poker chip
                    Canvas(modifier = Modifier.fillMaxSize().padding(3.dp)) {
                        drawRoundRect(
                            color = if (selected) Color.White.copy(alpha = 0.65f) else chipColor.copy(alpha = 0.25f),
                            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                            style = Stroke(
                                width = 1.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 5f), 0f)
                            )
                        )
                    }
                    Text(
                        text = "$amount",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.sp
                        ),
                        color = if (selected) Color.White else Color(0xFFE2E8F0)
                    )
                }
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        Brush.verticalGradient(listOf(CasinoPalette.GoldMid, CasinoPalette.GoldDark))
                    )
                    .border(1.5.dp, CasinoPalette.GoldLight, RoundedCornerShape(12.dp))
                    .clickable(enabled = enabled && userPoints >= 10L) {
                        audio?.playTap()
                        onBetChange((userPoints / 2L).coerceAtLeast(10L))
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "½",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = Color(0xFF2B1500)
                )
            }
        }
    }
}

@Composable
fun GameStatusBanner(
    text: String,
    isWin: Boolean?,
    modifier: Modifier = Modifier,
    playDefaultAudio: Boolean = true
) {
    val audio = LocalGameAudio.current
    val confetti = LocalConfettiTrigger.current
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(isWin, text) {
        when (isWin) {
            true -> {
                if (playDefaultAudio) audio?.playWin()
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                confetti()
            }
            false -> {
                if (playDefaultAudio) audio?.playLoss()
            }
            null -> Unit
        }
    }

    val scale by animateFloatAsState(
        targetValue = if (isWin == true) 1.02f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "status_pop"
    )
    val bg by animateColorAsState(
        when (isWin) {
            true -> Color(0xFF064E3B).copy(alpha = 0.85f)
            false -> Color(0xFF7F1D1D).copy(alpha = 0.80f)
            null -> Color.Black.copy(alpha = 0.36f)
        },
        label = "status_bg"
    )
    val fg = when (isWin) {
        true -> Color(0xFF86EFAC)
        false -> Color(0xFFFCA5A5)
        null -> Color(0xFFE2E8F0)
    }
    val borderColor = when (isWin) {
        true -> Color(0xFF4ADE80).copy(alpha = 0.7f)
        false -> Color(0xFFF87171).copy(alpha = 0.6f)
        null -> Color.White.copy(alpha = 0.12f)
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bg,
        border = BorderStroke(1.2.dp, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .scale(scale)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            ),
            color = fg,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp)
        )
    }
}

@Composable
fun CasinoCardView(
    card: PlayingCard?,
    width: Dp = 74.dp,
    height: Dp = 108.dp,
    modifier: Modifier = Modifier,
    highlightBorder: Color? = null
) {
    val borderCol = highlightBorder ?: if (card == null) CasinoPalette.GoldMid else Color(0xFFD6DBE3)
    if (card == null) {
        Box(
            modifier = modifier
                .size(width = width, height = height)
                .shadow(10.dp, RoundedCornerShape(12.dp), ambientColor = Color.Black)
                .clip(RoundedCornerShape(12.dp))
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF1E1B4B), Color(0xFF312E81), Color(0xFF172554))
                    )
                )
                .border(2.dp, borderCol, RoundedCornerShape(12.dp))
                .padding(5.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                // Ornate diamond cross-hatch card back
                drawRoundRect(
                    color = CasinoPalette.GoldMid.copy(alpha = 0.55f),
                    cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx()),
                    style = Stroke(width = 1.2.dp.toPx())
                )
                val step = 10.dp.toPx()
                var x = -size.height
                while (x < size.width + size.height) {
                    drawLine(
                        color = CasinoPalette.GoldLight.copy(alpha = 0.16f),
                        start = Offset(x, 0f),
                        end = Offset(x + size.height, size.height),
                        strokeWidth = 1f
                    )
                    drawLine(
                        color = CasinoPalette.GoldLight.copy(alpha = 0.16f),
                        start = Offset(x + size.height, 0f),
                        end = Offset(x, size.height),
                        strokeWidth = 1f
                    )
                    x += step
                }
            }
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF0F172A))
                    .border(1.5.dp, CasinoPalette.GoldMid, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "★",
                    fontSize = 14.sp,
                    color = CasinoPalette.GoldLight
                )
            }
        }
    } else {
        val textColor = if (card.isRed) Color(0xFFDC2626) else Color(0xFF0F172A)
        Box(
            modifier = modifier
                .size(width = width, height = height)
                .shadow(10.dp, RoundedCornerShape(12.dp), ambientColor = Color.Black)
                .clip(RoundedCornerShape(12.dp))
                .background(
                    Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFF1F5F9)))
                )
                .border(
                    width = if (highlightBorder != null) 2.5.dp else 1.2.dp,
                    color = borderCol,
                    shape = RoundedCornerShape(12.dp)
                )
                .padding(horizontal = 6.dp, vertical = 5.dp)
        ) {
            // Subtle inner linen frame
            Canvas(modifier = Modifier.fillMaxSize().padding(1.dp)) {
                drawRoundRect(
                    color = textColor.copy(alpha = 0.08f),
                    cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx()),
                    style = Stroke(width = 1f)
                )
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.align(Alignment.TopStart)
            ) {
                Text(
                    text = card.rankLabel,
                    fontSize = if (width < 66.dp) 13.sp else 16.sp,
                    fontWeight = FontWeight.Black,
                    lineHeight = 15.sp,
                    color = textColor
                )
                Text(
                    text = card.suit,
                    fontSize = if (width < 66.dp) 9.sp else 11.sp,
                    lineHeight = 10.sp,
                    color = textColor
                )
            }
            Text(
                text = card.suit,
                fontSize = if (width < 66.dp) 22.sp else 30.sp,
                color = textColor,
                modifier = Modifier.align(Alignment.Center)
            )
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .rotate(180f)
            ) {
                Text(
                    text = card.rankLabel,
                    fontSize = if (width < 66.dp) 12.sp else 14.sp,
                    fontWeight = FontWeight.Black,
                    lineHeight = 14.sp,
                    color = textColor
                )
                Text(
                    text = card.suit,
                    fontSize = if (width < 66.dp) 8.sp else 10.sp,
                    lineHeight = 9.sp,
                    color = textColor
                )
            }
        }
    }
}

/**
 * Vector-rendered 3D beveled ivory casino die with glossy specular highlight and crisp pips.
 */
@Composable
fun DiceBoxView(
    value: Int,
    size: Dp = 68.dp,
    modifier: Modifier = Modifier,
    rotationDeg: Float = 0f,
    accentPip: Color = Color(0xFFDC2626)
) {
    Box(
        modifier = modifier
            .size(size)
            .rotate(rotationDeg)
            .shadow(12.dp, RoundedCornerShape(16.dp), ambientColor = Color.Black)
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFFFFFFFF), Color(0xFFE2E8F0), Color(0xFFCBD5E1))
                )
            )
            .border(1.8.dp, Color.White, RoundedCornerShape(16.dp))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Subtle bottom bevel shading
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.08f),
                topLeft = Offset(2.dp.toPx(), 2.dp.toPx()),
                size = Size(this.size.width - 4.dp.toPx(), this.size.height - 4.dp.toPx()),
                cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                style = Stroke(width = 2.dp.toPx())
            )
            val w = this.size.width
            val h = this.size.height
            val pipR = w * 0.095f
            val pipColor = if (value == 1 || value == 4) accentPip else Color(0xFF0F172A)

            fun pip(nx: Float, ny: Float) {
                val c = Offset(w * nx, h * ny)
                drawCircle(color = Color.Black.copy(alpha = 0.25f), radius = pipR * 1.06f, center = Offset(c.x, c.y + 1.5f))
                drawCircle(color = pipColor, radius = pipR, center = c)
                drawCircle(color = Color.White.copy(alpha = 0.35f), radius = pipR * 0.32f, center = Offset(c.x - pipR * 0.28f, c.y - pipR * 0.28f))
            }

            when (value) {
                1 -> pip(0.5f, 0.5f)
                2 -> { pip(0.28f, 0.28f); pip(0.72f, 0.72f) }
                3 -> { pip(0.26f, 0.26f); pip(0.5f, 0.5f); pip(0.74f, 0.74f) }
                4 -> { pip(0.28f, 0.28f); pip(0.72f, 0.28f); pip(0.28f, 0.72f); pip(0.72f, 0.72f) }
                5 -> { pip(0.26f, 0.26f); pip(0.74f, 0.26f); pip(0.5f, 0.5f); pip(0.26f, 0.74f); pip(0.74f, 0.74f) }
                6 -> {
                    pip(0.28f, 0.24f); pip(0.72f, 0.24f)
                    pip(0.28f, 0.50f); pip(0.72f, 0.50f)
                    pip(0.28f, 0.76f); pip(0.72f, 0.76f)
                }
            }
        }
    }
}

@Composable
fun GameStageCard(
    title: String,
    subtitle: String,
    badge: String,
    accent: Color,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(26.dp),
        color = CasinoPalette.CabinetBottom,
        shadowElevation = 12.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.4.dp,
                brush = Brush.verticalGradient(
                    listOf(accent.copy(alpha = 0.75f), CasinoPalette.GoldMid.copy(alpha = 0.35f), accent.copy(alpha = 0.2f))
                ),
                shape = RoundedCornerShape(26.dp)
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(CasinoPalette.CabinetTop, CasinoPalette.CabinetBottom)
                    )
                )
        ) {
            // Subtle ambient top spotlight glow tinted with game accent
            Canvas(modifier = Modifier.fillMaxWidth().height(150.dp)) {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(accent.copy(alpha = 0.24f), Color.Transparent),
                        center = Offset(size.width * 0.5f, -20f),
                        radius = size.width * 0.72f
                    )
                )
            }

            Column(modifier = Modifier.fillMaxWidth()) {
                // Gleaming metallic trim bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color.Transparent, accent, CasinoPalette.GoldLight, accent, Color.Transparent)
                            )
                        )
                )

                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = title.uppercase(),
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 0.8.sp
                                ),
                                color = Color.White
                            )
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = CasinoPalette.MutedText
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = accent.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.65f))
                        ) {
                            Text(
                                text = badge,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.4.sp
                                ),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }

                    content()
                    Spacer(Modifier.height(2.dp))
                }
            }
        }
    }
}
