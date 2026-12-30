package com.example.ui.games

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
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
            rank >= 11 && rank <= 13 -> 10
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

@Composable
fun BetChipBar(
    betPoints: Long,
    userPoints: Long,
    enabled: Boolean,
    onBetChange: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val audio = LocalGameAudio.current
    val presets = listOf(10L, 25L, 50L, 100L, 250L)
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Bet: ${formatPoints(betPoints)} pts",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Balance: ${formatPoints(userPoints)} pts",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            presets.forEach { amount ->
                val selected = betPoints == amount
                val bg by animateColorAsState(
                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                    label = "bet_chip_bg"
                )
                val fg = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(bg)
                        .border(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) SpinEarnTokens.extras.gold else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable(enabled = enabled) {
                            audio?.playTap()
                            onBetChange(amount)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "$amount",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = fg
                    )
                }
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(SpinEarnTokens.extras.goldContainer)
                    .border(1.dp, SpinEarnTokens.extras.gold.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                    .clickable(enabled = enabled && userPoints >= 10L) {
                        audio?.playTap()
                        onBetChange((userPoints / 2L).coerceAtLeast(10L))
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "½",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = SpinEarnTokens.extras.onGoldContainer
                )
            }
        }
    }
}

@Composable
fun GameStatusBanner(
    text: String,
    isWin: Boolean?,
    modifier: Modifier = Modifier
) {
    val extras = SpinEarnTokens.extras
    val audio = LocalGameAudio.current
    val confetti = LocalConfettiTrigger.current
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(isWin, text) {
        when (isWin) {
            true -> {
                audio?.playWin()
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                confetti()
            }
            false -> {
                audio?.playLoss()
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
            true -> extras.successContainer
            false -> extras.dangerContainer
            null -> MaterialTheme.colorScheme.surfaceVariant
        },
        label = "status_bg"
    )
    val fg = when (isWin) {
        true -> extras.success
        false -> extras.danger
        null -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val borderColor = when (isWin) {
        true -> extras.success.copy(alpha = 0.45f)
        false -> extras.danger.copy(alpha = 0.35f)
        null -> Color.Transparent
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = bg,
        modifier = modifier
            .fillMaxWidth()
            .scale(scale)
            .border(1.2.dp, borderColor, RoundedCornerShape(16.dp))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = fg,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
        )
    }
}

@Composable
fun CasinoCardView(
    card: PlayingCard?,
    width: Dp = 74.dp,
    height: Dp = 108.dp,
    modifier: Modifier = Modifier
) {
    if (card == null) {
        Box(
            modifier = modifier
                .size(width = width, height = height)
                .shadow(6.dp, RoundedCornerShape(14.dp))
                .clip(RoundedCornerShape(14.dp))
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF172554), Color(0xFF312E81), Color(0xFF4338CA))
                    )
                )
                .border(2.dp, SpinEarnTokens.extras.gold.copy(alpha = 0.75f), RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "★",
                fontSize = 28.sp,
                color = SpinEarnTokens.extras.gold
            )
        }
    } else {
        val textColor = if (card.isRed) Color(0xFFDC2626) else Color(0xFF111827)
        Box(
            modifier = modifier
                .size(width = width, height = height)
                .shadow(6.dp, RoundedCornerShape(14.dp))
                .clip(RoundedCornerShape(14.dp))
                .background(
                    Brush.verticalGradient(listOf(Color.White, Color(0xFFF8FAFC)))
                )
                .border(1.5.dp, Color(0xFFCBD5E1), RoundedCornerShape(14.dp))
                .padding(8.dp)
        ) {
            Text(
                text = card.rankLabel,
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                color = textColor,
                modifier = Modifier.align(Alignment.TopStart)
            )
            Text(
                text = card.suit,
                fontSize = 29.sp,
                color = textColor,
                modifier = Modifier.align(Alignment.Center)
            )
            Text(
                text = card.suit,
                fontSize = 12.sp,
                color = textColor,
                modifier = Modifier.align(Alignment.BottomEnd)
            )
        }
    }
}

@Composable
fun DiceBoxView(
    value: Int,
    size: Dp = 68.dp,
    modifier: Modifier = Modifier
) {
    val label = when (value) {
        1 -> "⚀"
        2 -> "⚁"
        3 -> "⚂"
        4 -> "⚃"
        5 -> "⚄"
        6 -> "⚅"
        else -> "?"
    }
    Box(
        modifier = modifier
            .size(size)
            .shadow(6.dp, RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
            .background(Brush.verticalGradient(listOf(Color.White, Color(0xFFF1F5F9))))
            .border(2.dp, SpinEarnTokens.extras.gold, RoundedCornerShape(18.dp)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 46.sp,
            color = Color(0xFF0F172A)
        )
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
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        shadowElevation = 6.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, accent.copy(alpha = 0.22f), RoundedCornerShape(26.dp))
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Sleek gradient top accent strip
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(accent, accent.copy(alpha = 0.45f), SpinEarnTokens.extras.gold)
                        )
                    )
            )
            Column(
                modifier = Modifier.padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(title, style = MaterialTheme.typography.headlineMedium)
                        Text(
                            subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = accent.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = accent,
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
