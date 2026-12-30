package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.OndemandVideo
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.ActivityLogEntity
import com.example.data.EconomySettingsEntity
import com.example.data.UserEntity
import com.example.ui.GameId
import com.example.ui.GameMode
import com.example.ui.components.ActivityRow
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatTile
import androidx.compose.runtime.remember
import com.example.ui.formatInr
import com.example.ui.formatPoints
import com.example.ui.games.LocalConfettiTrigger
import com.example.ui.games.LocalGameAudio
import com.example.ui.theme.SpinEarnTokens

@Composable
fun UserHomeScreen(
    user: UserEntity,
    recentActivities: List<ActivityLogEntity>,
    economy: EconomySettingsEntity,
    activeAdsCount: Int = 0,
    canClaimBonus: Boolean,
    isBusy: Boolean,
    onClaimDailyBonus: () -> Unit,
    onOpenGame: (GameMode) -> Unit,
    onOpenGameById: (GameId) -> Unit,
    onOpenAllGames: () -> Unit,
    onOpenWatchAds: () -> Unit = {},
    onOpenRefer: () -> Unit,
    onViewAllHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extras = SpinEarnTokens.extras
    val audio = LocalGameAudio.current
    val triggerConfetti = LocalConfettiTrigger.current
    val hotGames = remember { GameId.entries.filter { it.isHot } }
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_hero_banner)
    } else null

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Promo Banner Strip
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Campaign,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.promo_banner_text),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        // Hero Balance Card with Generated Artwork
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 8.8f)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    AsyncImage(
                        model = R.drawable.img_hero_banner,
                        contentDescription = "Rewards Hero Banner",
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        extras.heroStart.copy(alpha = 0.92f),
                                        extras.heroStart.copy(alpha = 0.55f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "Welcome back, ${user.username}",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "${formatPoints(user.points)} pts",
                                style = MaterialTheme.typography.displaySmall,
                                color = Color.White
                            )
                            Text(
                                text = "≈ ${formatInr(user.points)} simulated value",
                                style = MaterialTheme.typography.labelSmall,
                                color = extras.gold
                            )
                        }
                        Button(
                            onClick = {
                                audio?.playTap()
                                onOpenGame(GameMode.SPIN)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = extras.gold,
                                contentColor = Color(0xFF2B1B00)
                            ),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.testTag("hero_spin_now_button")
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Spin & Win", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        // 2x2 Stats Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile(
                        label = "BALANCE",
                        value = "${formatPoints(user.points)}",
                        subtitle = "points",
                        icon = Icons.Rounded.MonetizationOn,
                        accent = extras.gold,
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        label = "SPINS LEFT",
                        value = "${user.spinsLeft} / ${user.spinsTotal}",
                        subtitle = "wheel",
                        icon = Icons.Rounded.Refresh,
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile(
                        label = "SLOT TOKENS",
                        value = "${user.slotsTokens}",
                        subtitle = "1 token/play",
                        icon = Icons.Rounded.Casino,
                        accent = extras.danger,
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        label = "SCRATCH CARDS",
                        value = "${user.scratchCardsLeft}",
                        subtitle = "available",
                        icon = Icons.Rounded.ConfirmationNumber,
                        accent = extras.plum,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Daily Bonus Action Card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = if (canClaimBonus) extras.successContainer else MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(extras.success.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (canClaimBonus) Icons.Rounded.CalendarMonth else Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = extras.success,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Daily Bonus (+${economy.dailyBonusPts} pts)",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (canClaimBonus) "Ready to claim today!" else "Claimed today. Come back tomorrow.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            audio?.playCoin()
                            triggerConfetti()
                            onClaimDailyBonus()
                        },
                        enabled = canClaimBonus && !isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = extras.success),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.testTag("claim_daily_bonus_button")
                    ) {
                        Text(if (canClaimBonus) "Claim" else "Done")
                    }
                }
            }
        }

        // Watch Sponsor Ads Shortcut Card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = extras.goldContainer,
                border = BorderStroke(1.dp, extras.gold.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .clickable {
                        audio?.playTap()
                        onOpenWatchAds()
                    }
                    .testTag("home_watch_ads_card")
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(extras.gold.copy(alpha = 0.25f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.OndemandVideo,
                            contentDescription = null,
                            tint = extras.onGoldContainer,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Watch Ads & Earn",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (activeAdsCount > 0) {
                                "$activeAdsCount sponsor clip${if (activeAdsCount == 1) "" else "s"} live • Instant bonus points"
                            } else {
                                "Watch short clips to earn bonus points"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = "Open Watch Ads",
                        tint = extras.onGoldContainer
                    )
                }
            }
        }

        // Featured Hot Games Carousel
        if (hotGames.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = null,
                                tint = extras.danger,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Trending Now",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        Text(
                            text = "HOT",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = extras.danger
                        )
                    }
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(vertical = 2.dp)
                    ) {
                        items(hotGames, key = { it.name }) { game ->
                            val accent = Color(game.accentHex)
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = Color.Transparent,
                                shadowElevation = 3.dp,
                                modifier = Modifier
                                    .width(142.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable {
                                        audio?.playTap()
                                        onOpenGameById(game)
                                    }
                                    .testTag("home_hot_${game.name.lowercase()}")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .background(
                                            Brush.linearGradient(
                                                listOf(
                                                    accent,
                                                    accent.copy(alpha = 0.78f)
                                                )
                                            )
                                        )
                                        .padding(14.dp)
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(CircleShape)
                                                    .background(Color.White.copy(alpha = 0.22f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = game.icon,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = Color.White.copy(alpha = 0.22f)
                                            ) {
                                                Text(
                                                    text = "HOT",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                    color = Color.White,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Column {
                                            Text(
                                                text = game.title,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = Color.White,
                                                maxLines = 1
                                            )
                                            Text(
                                                text = game.subtitle,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White.copy(alpha = 0.85f),
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Play Zone Cards
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Viral Games (18)",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                TextButton(
                    onClick = {
                        audio?.playTap()
                        onOpenAllGames()
                    },
                    modifier = Modifier.testTag("home_explore_all_games_button")
                ) {
                    Text("Explore All")
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GameShortcutCard(
                        title = "Crash Aviator",
                        subtitle = "Up to 25× • HOT",
                        icon = GameId.CRASH.icon,
                        accent = Color(GameId.CRASH.accentHex),
                        onClick = { onOpenGameById(GameId.CRASH) },
                        modifier = Modifier.weight(1f)
                    )
                    GameShortcutCard(
                        title = "Mines",
                        subtitle = "5×5 Gems • HOT",
                        icon = GameId.MINES.icon,
                        accent = Color(GameId.MINES.accentHex),
                        onClick = { onOpenGameById(GameId.MINES) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GameShortcutCard(
                        title = "Spin Wheel",
                        subtitle = "Up to 100 pts",
                        icon = Icons.Rounded.Refresh,
                        accent = MaterialTheme.colorScheme.primary,
                        onClick = { onOpenGame(GameMode.SPIN) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_spin_card")
                    )
                    GameShortcutCard(
                        title = "Slot Machine",
                        subtitle = "Jackpot 500 pts",
                        icon = Icons.Rounded.Casino,
                        accent = extras.danger,
                        onClick = { onOpenGame(GameMode.SLOTS) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_slots_card")
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GameShortcutCard(
                        title = "Roulette",
                        subtitle = "0–36 • 36× zero",
                        icon = GameId.ROULETTE.icon,
                        accent = Color(GameId.ROULETTE.accentHex),
                        onClick = { onOpenGameById(GameId.ROULETTE) },
                        modifier = Modifier.weight(1f)
                    )
                    GameShortcutCard(
                        title = "Dragon Tiger",
                        subtitle = "Tie 8× • HOT",
                        icon = GameId.DRAGON_TIGER.icon,
                        accent = Color(GameId.DRAGON_TIGER.accentHex),
                        onClick = { onOpenGameById(GameId.DRAGON_TIGER) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GameShortcutCard(
                        title = "Scratch Cards",
                        subtitle = "Instant prizes",
                        icon = Icons.Rounded.ConfirmationNumber,
                        accent = extras.gold,
                        onClick = { onOpenGame(GameMode.SCRATCH) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_scratch_card")
                    )
                    GameShortcutCard(
                        title = "Refer & Earn",
                        subtitle = "+${economy.referralBonusPts} pts each",
                        icon = Icons.Rounded.GroupAdd,
                        accent = extras.plum,
                        onClick = onOpenRefer,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_refer_card")
                    )
                }
            }
        }

        // Recent Activity Section
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Recent Activity",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                TextButton(
                    onClick = onViewAllHistory,
                    modifier = Modifier.testTag("view_all_history_button")
                ) {
                    Text("View All")
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        if (recentActivities.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.History,
                    title = "No activity yet",
                    subtitle = "Spin the wheel, try slots, or claim your daily bonus to start earning!"
                )
            }
        } else {
            items(recentActivities.take(5), key = { it.logId }) { activity ->
                ActivityRow(item = activity)
            }
        }
    }
}

@Composable
private fun GameShortcutCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val audio = LocalGameAudio.current
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable {
                audio?.playTap()
                onClick()
            },
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.2f)),
        tonalElevation = 1.dp,
        shadowElevation = 2.dp
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
