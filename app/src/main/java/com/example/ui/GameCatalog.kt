package com.example.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.DonutLarge
import androidx.compose.material.icons.rounded.FlightTakeoff
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Paid
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Stairs
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.ui.graphics.vector.ImageVector

enum class GameCategory(val label: String) {
    ALL("All (18)"),
    FEATURED("Featured"),
    CRASH_GRID("Crash & Grid"),
    CARDS("Cards"),
    CLASSIC("Classic")
}

enum class GameId(
    val title: String,
    val subtitle: String,
    val badge: String,
    val category: GameCategory,
    val icon: ImageVector,
    val accentHex: Long,
    val isHot: Boolean = false
) {
    // 3 Original Games
    SPIN_WHEEL(
        title = "Spin Wheel",
        subtitle = "Daily lucky spins",
        badge = "100 pts",
        category = GameCategory.FEATURED,
        icon = Icons.Rounded.Refresh,
        accentHex = 0xFF1E5EFF,
        isHot = true
    ),
    SLOT_MACHINE(
        title = "Slot Machine",
        subtitle = "3-reel jackpot",
        badge = "500 pts",
        category = GameCategory.FEATURED,
        icon = Icons.Rounded.Casino,
        accentHex = 0xFFE53935,
        isHot = true
    ),
    SCRATCH_CARD(
        title = "Scratch Card",
        subtitle = "Scratch & reveal",
        badge = "100 pts",
        category = GameCategory.FEATURED,
        icon = Icons.Rounded.ConfirmationNumber,
        accentHex = 0xFFF5A623
    ),

    // 15 New Viral Casino-Style Arcade Games
    CRASH(
        title = "Crash Aviator",
        subtitle = "Cash out before crash",
        badge = "Up to 25×",
        category = GameCategory.CRASH_GRID,
        icon = Icons.Rounded.FlightTakeoff,
        accentHex = 0xFFDC2626,
        isHot = true
    ),
    MINES(
        title = "Mines",
        subtitle = "Pick gems, dodge bombs",
        badge = "Up to 20×",
        category = GameCategory.CRASH_GRID,
        icon = Icons.Rounded.Diamond,
        accentHex = 0xFF0EA5E9,
        isHot = true
    ),
    PLINKO(
        title = "Plinko",
        subtitle = "Drop ball through pegs",
        badge = "Up to 10×",
        category = GameCategory.CRASH_GRID,
        icon = Icons.Rounded.TrendingUp,
        accentHex = 0xFF7C3AED,
        isHot = true
    ),
    DICE_ROLL(
        title = "Dice Over/Under",
        subtitle = "Slide odds & roll 1-100",
        badge = "Up to 6.5×",
        category = GameCategory.CLASSIC,
        icon = Icons.Rounded.Bolt,
        accentHex = 0xFF059669
    ),
    COIN_FLIP(
        title = "Coin Flip",
        subtitle = "Heads or tails instant",
        badge = "1.95×",
        category = GameCategory.CLASSIC,
        icon = Icons.Rounded.Paid,
        accentHex = 0xFFD97706
    ),
    HI_LO(
        title = "Hi-Lo Cards",
        subtitle = "Streak higher or lower",
        badge = "Streak ×",
        category = GameCategory.CARDS,
        icon = Icons.Rounded.SwapVert,
        accentHex = 0xFF4F46E5
    ),
    BLACKJACK(
        title = "Blackjack 21",
        subtitle = "Beat the dealer to 21",
        badge = "2.5× BJ",
        category = GameCategory.CARDS,
        icon = Icons.Rounded.Style,
        accentHex = 0xFF15803D,
        isHot = true
    ),
    ROULETTE(
        title = "Roulette",
        subtitle = "European wheel 0–36",
        badge = "Up to 36×",
        category = GameCategory.CLASSIC,
        icon = Icons.Rounded.DonutLarge,
        accentHex = 0xFFB91C1C,
        isHot = true
    ),
    DRAGON_TIGER(
        title = "Dragon vs Tiger",
        subtitle = "Fast 2-card showdown",
        badge = "Tie 8×",
        category = GameCategory.CARDS,
        icon = Icons.Rounded.Whatshot,
        accentHex = 0xFFEA580C,
        isHot = true
    ),
    ANDAR_BAHAR(
        title = "Andar Bahar",
        subtitle = "Match the joker card",
        badge = "1.95×",
        category = GameCategory.CARDS,
        icon = Icons.Rounded.Layers,
        accentHex = 0xFF9333EA
    ),
    SEVEN_UP_DOWN(
        title = "7 Up 7 Down",
        subtitle = "2-dice classic bet",
        badge = "Lucky 5×",
        category = GameCategory.CLASSIC,
        icon = Icons.Rounded.Visibility,
        accentHex = 0xFF0284C7
    ),
    KENO(
        title = "Keno Draw",
        subtitle = "Pick 3–5 lucky numbers",
        badge = "Up to 25×",
        category = GameCategory.CLASSIC,
        icon = Icons.Rounded.GridOn,
        accentHex = 0xFF0D9488
    ),
    TOWER(
        title = "Tower Climb",
        subtitle = "6 floors, dodge traps",
        badge = "Up to 11×",
        category = GameCategory.CRASH_GRID,
        icon = Icons.Rounded.Stairs,
        accentHex = 0xFFC026D3
    ),
    COLOR_PREDICTION(
        title = "Color Prediction",
        subtitle = "Red, Green or Violet",
        badge = "Up to 4.5×",
        category = GameCategory.CLASSIC,
        icon = Icons.Rounded.Palette,
        accentHex = 0xFFE11D48,
        isHot = true
    ),
    LIMBO(
        title = "Limbo Rocket",
        subtitle = "Target multiplier blast",
        badge = "Up to 50×",
        category = GameCategory.CRASH_GRID,
        icon = Icons.Rounded.RocketLaunch,
        accentHex = 0xFF2563EB
    )
}
