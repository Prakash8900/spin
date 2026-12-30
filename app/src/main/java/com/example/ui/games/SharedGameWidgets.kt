package com.example.ui.games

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.RepoResult
import com.example.ui.formatPoints
import com.example.ui.theme.SpinEarnTokens
import java.security.SecureRandom
import java.util.Locale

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
                val bg = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                val fg = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(bg)
                        .clickable(enabled = enabled) { onBetChange(amount) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "$amount",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = fg
                    )
                }
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(SpinEarnTokens.extras.goldContainer)
                    .clickable(enabled = enabled && userPoints >= 10L) {
                        onBetChange((userPoints / 2L).coerceAtLeast(10L))
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "½",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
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
    val bg = when (isWin) {
        true -> extras.successContainer
        false -> extras.dangerContainer
        null -> MaterialTheme.colorScheme.surfaceVariant
    }
    val fg = when (isWin) {
        true -> extras.success
        false -> extras.danger
        null -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bg,
        modifier = modifier.fillMaxWidth()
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
                .clip(RoundedCornerShape(12.dp))
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF1E3A8A), Color(0xFF4338CA))
                    )
                )
                .border(2.dp, Color.White.copy(alpha = 0.7f), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "★",
                fontSize = 26.sp,
                color = SpinEarnTokens.extras.gold
            )
        }
    } else {
        val textColor = if (card.isRed) Color(0xFFDC2626) else Color(0xFF111827)
        Box(
            modifier = modifier
                .size(width = width, height = height)
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White)
                .border(2.dp, Color(0xFFE2E8F0), RoundedCornerShape(12.dp))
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
                fontSize = 28.sp,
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
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .border(2.dp, SpinEarnTokens.extras.gold, RoundedCornerShape(16.dp)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 46.sp,
            color = Color(0xFF111827)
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
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        shadowElevation = 3.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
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
