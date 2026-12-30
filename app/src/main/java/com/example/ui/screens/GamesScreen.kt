package com.example.ui.screens

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.GameConfigEntity
import com.example.data.GameRules
import com.example.data.RepoResult
import com.example.data.ScratchOutcome
import com.example.data.SlotOutcome
import com.example.data.SpinOutcome
import com.example.data.UserEntity
import com.example.ui.GameCategory
import com.example.ui.GameId
import java.util.Locale
import com.example.ui.formatPoints
import com.example.ui.games.AndarBaharGame
import com.example.ui.games.BlackjackGame
import com.example.ui.games.CasinoGameActions
import com.example.ui.games.CoinFlipGame
import com.example.ui.games.ColorPredictionGame
import com.example.ui.games.CrashAviatorGame
import com.example.ui.games.DiceRollGame
import com.example.ui.games.DragonTigerGame
import com.example.ui.games.HiLoGame
import com.example.ui.games.KenoGame
import com.example.ui.games.LimboGame
import com.example.ui.games.LocalConfettiTrigger
import com.example.ui.games.LocalGameAudio
import com.example.ui.games.MinesGame
import com.example.ui.games.PlinkoGame
import com.example.ui.games.RouletteGame
import com.example.ui.games.SevenUpDownGame
import com.example.ui.games.TowerClimbGame
import com.example.ui.theme.SpinEarnTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun GamesScreen(
    user: UserEntity,
    selectedGameId: GameId?,
    gameConfigs: Map<String, GameConfigEntity>,
    onSelectGameId: (GameId?) -> Unit,
    onSpinWheel: ((RepoResult<SpinOutcome>) -> Unit) -> Unit,
    onPlaySlots: ((RepoResult<SlotOutcome>) -> Unit) -> Unit,
    onScratchCard: ((RepoResult<ScratchOutcome>) -> Unit) -> Unit,
    casinoActions: CasinoGameActions,
    modifier: Modifier = Modifier
) {
    AnimatedContent(
        targetState = selectedGameId,
        label = "games_hub_router",
        modifier = modifier.fillMaxSize()
    ) { activeGame ->
        if (activeGame == null) {
            GamesArcadeHub(
                gameConfigs = gameConfigs,
                onLaunchGame = { onSelectGameId(it) }
            )
        } else {
            val activeConfig = gameConfigs[activeGame.name]
            val isEnabled = activeConfig?.enabled ?: true

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(
                        onClick = { onSelectGameId(null) },
                        modifier = Modifier.testTag("back_to_games_hub_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back to all games",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("All 18 Games")
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "${formatPoints(user.points)} pts",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                if (activeConfig != null && activeGame != GameId.SPIN_WHEEL &&
                    activeGame != GameId.SLOT_MACHINE && activeGame != GameId.SCRATCH_CARD
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Bet range: ${activeConfig.minBet}–${activeConfig.maxBet} pts",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Simulated points",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (!isEnabled) {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = SpinEarnTokens.extras.dangerContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = SpinEarnTokens.extras.danger,
                                modifier = Modifier.size(40.dp)
                            )
                            Text(
                                text = "${activeGame.title} Unavailable",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "This game is under maintenance right now. Please try another game from the arcade.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            OutlinedButton(onClick = { onSelectGameId(null) }) {
                                Text("Back to Arcade")
                            }
                        }
                    }
                } else {
                    when (activeGame) {
                        GameId.SPIN_WHEEL -> SpinWheelGameView(user = user, onSpinWheel = onSpinWheel)
                        GameId.SLOT_MACHINE -> SlotMachineGameView(user = user, onPlaySlots = onPlaySlots)
                        GameId.SCRATCH_CARD -> ScratchCardGameView(user = user, onScratchCard = onScratchCard)
                        GameId.CRASH -> CrashAviatorGame(user = user, actions = casinoActions)
                        GameId.MINES -> MinesGame(user = user, actions = casinoActions)
                        GameId.PLINKO -> PlinkoGame(user = user, actions = casinoActions)
                        GameId.DICE_ROLL -> DiceRollGame(user = user, actions = casinoActions)
                        GameId.COIN_FLIP -> CoinFlipGame(user = user, actions = casinoActions)
                        GameId.HI_LO -> HiLoGame(user = user, actions = casinoActions)
                        GameId.BLACKJACK -> BlackjackGame(user = user, actions = casinoActions)
                        GameId.ROULETTE -> RouletteGame(user = user, actions = casinoActions)
                        GameId.DRAGON_TIGER -> DragonTigerGame(user = user, actions = casinoActions)
                        GameId.ANDAR_BAHAR -> AndarBaharGame(user = user, actions = casinoActions)
                        GameId.SEVEN_UP_DOWN -> SevenUpDownGame(user = user, actions = casinoActions)
                        GameId.KENO -> KenoGame(user = user, actions = casinoActions)
                        GameId.TOWER -> TowerClimbGame(user = user, actions = casinoActions)
                        GameId.COLOR_PREDICTION -> ColorPredictionGame(user = user, actions = casinoActions)
                        GameId.LIMBO -> LimboGame(user = user, actions = casinoActions)
                    }
                }

                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun GamesArcadeHub(
    gameConfigs: Map<String, GameConfigEntity>,
    onLaunchGame: (GameId) -> Unit
) {
    var selectedCategory by rememberSaveable { mutableStateOf(GameCategory.ALL) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    val games = remember(selectedCategory, searchQuery) {
        val q = searchQuery.trim().lowercase()
        GameId.entries.filter { game ->
            val catOk = selectedCategory == GameCategory.ALL || game.category == selectedCategory
            val qOk = q.isEmpty() ||
                game.title.lowercase().contains(q) ||
                game.subtitle.lowercase().contains(q)
            catOk && qOk
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Casino Arcade",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = "${GameId.entries.size} playable games • Simulated points only",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = SpinEarnTokens.extras.goldContainer
                ) {
                    Text(
                        text = "18 GAMES",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = SpinEarnTokens.extras.onGoldContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search Aviator, Mines, Roulette...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("games_search_input")
            )
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(GameCategory.entries) { category ->
                FilterChip(
                    selected = selectedCategory == category,
                    onClick = { selectedCategory = category },
                    label = { Text(category.label) },
                    modifier = Modifier.testTag("game_cat_${category.name.lowercase()}")
                )
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(games, key = { it.name }) { game ->
                val audio = LocalGameAudio.current
                val cfg = gameConfigs[game.name]
                val isEnabled = cfg?.enabled ?: true
                val accent = if (isEnabled) Color(game.accentHex) else MaterialTheme.colorScheme.outline
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = if (isEnabled) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    tonalElevation = if (isEnabled) 2.dp else 0.dp,
                    shadowElevation = if (isEnabled) 4.dp else 0.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = if (isEnabled && game.isHot) 1.5.dp else 1.dp,
                            color = if (isEnabled && game.isHot) accent.copy(alpha = 0.45f) else accent.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(22.dp)
                        )
                        .clip(RoundedCornerShape(22.dp))
                        .clickable {
                            audio?.playTap()
                            onLaunchGame(game)
                        }
                        .testTag("game_card_${game.name.lowercase()}")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        Brush.linearGradient(
                                            listOf(accent, accent.copy(alpha = 0.72f))
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isEnabled) game.icon else Icons.Rounded.Lock,
                                    contentDescription = game.title,
                                    tint = Color.White,
                                    modifier = Modifier.size(23.dp)
                                )
                            }
                            if (!isEnabled) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = SpinEarnTokens.extras.dangerContainer
                                ) {
                                    Text(
                                        text = "OFF",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = SpinEarnTokens.extras.danger,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            } else if (game.isHot) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color(0xFFFFE4E6)
                                ) {
                                    Text(
                                        text = "HOT",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFFE11D48),
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = game.title,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isEnabled) game.subtitle else "Under maintenance",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = accent.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = game.badge,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = accent,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            Icon(
                                imageVector = if (isEnabled) Icons.Rounded.PlayArrow else Icons.Rounded.Lock,
                                contentDescription = if (isEnabled) "Play ${game.title}" else "${game.title} disabled",
                                tint = accent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}


@Composable
private fun SpinWheelGameView(
    user: UserEntity,
    onSpinWheel: ((RepoResult<SpinOutcome>) -> Unit) -> Unit
) {
    val extras = SpinEarnTokens.extras
    val audio = LocalGameAudio.current
    val triggerConfetti = LocalConfettiTrigger.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val rotation = remember { Animatable(0f) }
    var isSpinning by remember { mutableStateOf(false) }
    var resultText by remember { mutableStateOf("Tap Spin Now to try your luck!") }
    var lastPrize by remember { mutableStateOf<Long?>(null) }

    val segments = GameRules.wheelSegments
    val sweepAngle = 360f / segments.size

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        shadowElevation = 3.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Spin Wheel", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "Balance: ${formatPoints(user.points)} pts",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "${user.spinsLeft} spins left",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            // Wheel Canvas with Top Pointer
            Box(
                modifier = Modifier
                    .size(286.dp)
                    .padding(top = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(
                    modifier = Modifier
                        .size(264.dp)
                        .testTag("spin_wheel_canvas")
                ) {
                    val diameter = size.minDimension
                    val radius = diameter / 2f
                    val center = Offset(size.width / 2f, size.height / 2f)

                    // Outer dark bezel
                    drawCircle(
                        color = Color(0xFF161D3A),
                        radius = radius,
                        center = center
                    )

                    val wheelRadius = radius - 14f
                    val topLeft = Offset(center.x - wheelRadius, center.y - wheelRadius)
                    val arcSize = Size(wheelRadius * 2f, wheelRadius * 2f)

                    rotate(degrees = rotation.value, pivot = center) {
                        segments.forEachIndexed { idx, seg ->
                            val startAngle = idx * sweepAngle
                            drawArc(
                                color = Color(seg.colorHex),
                                startAngle = startAngle,
                                sweepAngle = sweepAngle,
                                useCenter = true,
                                topLeft = topLeft,
                                size = arcSize
                            )
                            drawArc(
                                color = Color.White,
                                startAngle = startAngle,
                                sweepAngle = sweepAngle,
                                useCenter = true,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = 4f)
                            )

                            // Segment Prize Label
                            val midAngleDeg = startAngle + sweepAngle / 2f
                            val midAngleRad = midAngleDeg * PI / 180.0
                            val textDist = wheelRadius * 0.67f
                            val tx = center.x + (textDist * cos(midAngleRad)).toFloat()
                            val ty = center.y + (textDist * sin(midAngleRad)).toFloat()

                            drawContext.canvas.nativeCanvas.apply {
                                save()
                                translate(tx, ty)
                                rotate(midAngleDeg + 90f)
                                val paint = Paint().apply {
                                    color = android.graphics.Color.WHITE
                                    textAlign = Paint.Align.CENTER
                                    textSize = 40f
                                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                                    isAntiAlias = true
                                    setShadowLayer(4f, 0f, 2f, android.graphics.Color.argb(120, 0, 0, 0))
                                }
                                drawText(seg.label, 0f, 14f, paint)
                                restore()
                            }
                        }
                    }

                    // Rim light bulbs
                    for (i in 0 until 18) {
                        val angleRad = (i * 20.0) * PI / 180.0
                        val bx = center.x + ((radius - 7f) * cos(angleRad)).toFloat()
                        val by = center.y + ((radius - 7f) * sin(angleRad)).toFloat()
                        drawCircle(
                            color = if (i % 2 == 0) Color(0xFFFFD54F) else Color.White,
                            radius = 4.5f,
                            center = Offset(bx, by)
                        )
                    }

                    // Center hub
                    drawCircle(color = Color.White, radius = 34f, center = center)
                    drawCircle(color = Color(0xFF161D3A), radius = 26f, center = center)
                    drawCircle(color = Color(0xFFF5A623), radius = 14f, center = center)
                }

                // Top Pointer Triangle pointing down at 270° (12 o'clock)
                Canvas(
                    modifier = Modifier
                        .size(width = 36.dp, height = 32.dp)
                        .align(Alignment.TopCenter)
                ) {
                    val path = Path().apply {
                        moveTo(size.width / 2f, size.height)
                        lineTo(0f, 0f)
                        lineTo(size.width, 0f)
                        close()
                    }
                    drawPath(path, color = Color(0xFFF5A623))
                    drawPath(path, color = Color(0xFF161D3A), style = Stroke(width = 4f))
                }
            }

            // Result Pill
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (lastPrize != null) extras.successContainer else MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = resultText,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (lastPrize != null) extras.success else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 12.dp, horizontal = 16.dp)
                )
            }

            Button(
                onClick = {
                    if (isSpinning || user.spinsLeft <= 0) return@Button
                    isSpinning = true
                    lastPrize = null
                    resultText = "Spinning..."
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSpinWheel { outcome ->
                        when (outcome) {
                            is RepoResult.Success -> {
                                val data = outcome.data
                                scope.launch {
                                    // Align winning segment center with top pointer (270 degrees)
                                    val segCenter = data.winningIndex * sweepAngle + sweepAngle / 2f
                                    val desiredMod = ((270f - segCenter) % 360f + 360f) % 360f
                                    val currentMod = ((rotation.value % 360f) + 360f) % 360f
                                    val deltaMod = ((desiredMod - currentMod) + 360f) % 360f
                                    val target = rotation.value + (360f * 6f) + deltaMod

                                    val tickJob = launch {
                                        repeat(14) { step ->
                                            audio?.playSpinTick()
                                            delay((120L + step * 16L).coerceAtMost(320L))
                                        }
                                    }
                                    rotation.animateTo(
                                        targetValue = target,
                                        animationSpec = tween(
                                            durationMillis = 3600,
                                            easing = CubicBezierEasing(0.18f, 0.85f, 0.25f, 1f)
                                        )
                                    )
                                    tickJob.cancel()
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    if (data.prizeWon >= 50L) {
                                        audio?.playBigWin()
                                    } else {
                                        audio?.playWin()
                                    }
                                    triggerConfetti()
                                    lastPrize = data.prizeWon
                                    resultText = data.message
                                    isSpinning = false
                                }
                            }
                            is RepoResult.Error -> {
                                resultText = outcome.message
                                isSpinning = false
                            }
                        }
                    }
                },
                enabled = !isSpinning && user.spinsLeft > 0,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("spin_now_button")
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(
                    if (user.spinsLeft > 0) "Spin Now" else "No Spins Left",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}

@Composable
private fun SlotMachineGameView(
    user: UserEntity,
    onPlaySlots: ((RepoResult<SlotOutcome>) -> Unit) -> Unit
) {
    val extras = SpinEarnTokens.extras
    val audio = LocalGameAudio.current
    val triggerConfetti = LocalConfettiTrigger.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    var reelValues by remember { mutableStateOf(listOf("🍒", "⭐", "７")) }
    var isSpinning by remember { mutableStateOf(false) }
    var resultText by remember { mutableStateOf("Match 3 symbols or 2+ cherries to win!") }
    var wonLast by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        shadowElevation = 3.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Slot Machine", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "Cost: 1 token per spin",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = extras.dangerContainer
                ) {
                    Text(
                        text = "${user.slotsTokens} tokens",
                        style = MaterialTheme.typography.labelLarge,
                        color = extras.danger,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            // Reel Frame
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(extras.heroStart, Color(0xFF233063), extras.heroStart)
                        )
                    )
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    reelValues.forEach { symbol ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(104.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color.White)
                                .border(2.dp, extras.gold, RoundedCornerShape(16.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = symbol,
                                fontSize = 44.sp
                            )
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (wonLast) extras.successContainer else MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = resultText,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (wonLast) extras.success else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 12.dp, horizontal = 16.dp)
                )
            }

            Button(
                onClick = {
                    if (isSpinning || user.slotsTokens < 1) return@Button
                    isSpinning = true
                    wonLast = false
                    resultText = "Spinning reels..."
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)

                    onPlaySlots { outcome ->
                        when (outcome) {
                            is RepoResult.Success -> {
                                val data = outcome.data
                                scope.launch {
                                    repeat(12) { idx ->
                                        reelValues = List(3) {
                                            GameRules.slotSymbols[Random.nextInt(GameRules.slotSymbols.size)]
                                        }
                                        if (idx % 2 == 0) audio?.playSpinTick()
                                        delay(75)
                                    }
                                    reelValues = data.reels
                                    wonLast = data.winPoints > 0
                                    resultText = data.message
                                    if (wonLast) {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        if (data.winPoints >= 100L) audio?.playBigWin() else audio?.playWin()
                                        triggerConfetti()
                                    } else {
                                        audio?.playLoss()
                                    }
                                    isSpinning = false
                                }
                            }
                            is RepoResult.Error -> {
                                resultText = outcome.message
                                isSpinning = false
                            }
                        }
                    }
                },
                enabled = !isSpinning && user.slotsTokens > 0,
                colors = ButtonDefaults.buttonColors(containerColor = extras.danger),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("play_slots_button")
            ) {
                Icon(Icons.Rounded.Casino, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(
                    if (user.slotsTokens > 0) "Play Slots (1 Token)" else "No Tokens Left",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
            }

            // Payout Table
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        "Payout Table (fixed: any 2 🍒 win!)",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        "2× 🍒 anywhere = 10 pts   •   3× 🍒 = 25 pts",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "3× 🍋 = 50 pts   •   3× 🍊 = 75 pts   •   3× 🍉 = 125 pts",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "3× ⭐ = 250 pts   •   3× 🔔 = 375 pts   •   3× ７ = 500 pts",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun ScratchCardGameView(
    user: UserEntity,
    onScratchCard: ((RepoResult<ScratchOutcome>) -> Unit) -> Unit
) {
    val extras = SpinEarnTokens.extras
    val audio = LocalGameAudio.current
    val triggerConfetti = LocalConfettiTrigger.current
    val haptic = LocalHapticFeedback.current
    val scratchPoints = remember { mutableStateListOf<Offset>() }
    var isLoading by remember { mutableStateOf(false) }
    var currentPrize by remember { mutableStateOf<Long?>(null) }
    var revealed by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf("Tap Reveal or drag across the silver foil!") }
    var scratchDragCount by remember { mutableIntStateOf(0) }
    var canvasWidth by remember { mutableFloatStateOf(1f) }

    fun triggerScratch() {
        if (isLoading || revealed || user.scratchCardsLeft <= 0) return
        isLoading = true
        onScratchCard { outcome ->
            when (outcome) {
                is RepoResult.Success -> {
                    currentPrize = outcome.data.prizeWon
                    revealed = true
                    statusText = outcome.data.message
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    if (outcome.data.prizeWon > 0L) {
                        audio?.playWin()
                        triggerConfetti()
                    } else {
                        audio?.playLoss()
                    }
                }
                is RepoResult.Error -> {
                    statusText = outcome.message
                }
            }
            isLoading = false
        }
    }

    fun resetCard() {
        revealed = false
        currentPrize = null
        scratchPoints.clear()
        scratchDragCount = 0
        statusText = "Scratch the card above to uncover your prize!"
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        shadowElevation = 3.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Scratch & Win", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "Drag to scratch foil",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = extras.goldContainer
                ) {
                    Text(
                        text = "${user.scratchCardsLeft} left",
                        style = MaterialTheme.typography.labelLarge,
                        color = extras.onGoldContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            // Interactive Scratch Foil Surface
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.linearGradient(
                            if (revealed && (currentPrize ?: 0L) > 0L) {
                                listOf(extras.goldContainer, Color(0xFFFFE599))
                            } else {
                                listOf(
                                    MaterialTheme.colorScheme.surfaceVariant,
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                                )
                            }
                        )
                    )
                    .border(2.dp, extras.gold.copy(alpha = 0.7f), RoundedCornerShape(22.dp))
                    .testTag("scratch_card_area"),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = if (revealed) Icons.Rounded.AutoAwesome else Icons.Rounded.ConfirmationNumber,
                        contentDescription = null,
                        tint = if (revealed && (currentPrize ?: 0L) > 0L) extras.gold else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(34.dp)
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = when {
                            !revealed -> "Prize Hidden"
                            (currentPrize ?: 0L) > 0L -> "+${currentPrize} PTS!"
                            else -> "No Win"
                        },
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                if (!revealed) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                            .pointerInput(user.scratchCardsLeft, revealed) {
                                detectDragGestures(
                                    onDrag = { change, _ ->
                                        change.consume()
                                        canvasWidth = size.width.toFloat().coerceAtLeast(1f)
                                        scratchPoints.add(change.position)
                                        scratchDragCount++
                                        if (scratchDragCount >= 18) {
                                            triggerScratch()
                                        }
                                    }
                                )
                            }
                    ) {
                        // Draw foil layer
                        drawRect(
                            brush = Brush.linearGradient(
                                listOf(Color(0xFF94A3B8), Color(0xFFCBD5E1), Color(0xFF64748B))
                            )
                        )
                        // Subtle shimmer stripes
                        val stripeColor = Color.White.copy(alpha = 0.18f)
                        for (x in -200..size.width.toInt() + 200 step 64) {
                            drawLine(
                                color = stripeColor,
                                start = Offset(x.toFloat(), 0f),
                                end = Offset(x.toFloat() - 80f, size.height),
                                strokeWidth = 18f
                            )
                        }
                        // Erase dragged strokes
                        if (scratchPoints.isNotEmpty()) {
                            scratchPoints.forEach { pt ->
                                drawCircle(
                                    color = Color.Transparent,
                                    radius = 38f,
                                    center = pt,
                                    blendMode = BlendMode.Clear
                                )
                            }
                        }
                    }

                    if (scratchPoints.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.Black.copy(alpha = 0.45f)
                        ) {
                            Text(
                                text = if (user.scratchCardsLeft > 0) "SCRATCH HERE" else "NO CARDS LEFT",
                                style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 1.2.sp),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (revealed && (currentPrize ?: 0L) > 0L) extras.successContainer else MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (revealed && (currentPrize ?: 0L) > 0L) extras.success else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 12.dp, horizontal = 16.dp)
                )
            }

            if (revealed) {
                OutlinedButton(
                    onClick = ::resetCard,
                    enabled = user.scratchCardsLeft > 0,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("scratch_next_card_button")
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (user.scratchCardsLeft > 0) "Next Scratch Card" else "Come Back Tomorrow")
                }
            } else {
                Button(
                    onClick = ::triggerScratch,
                    enabled = !isLoading && user.scratchCardsLeft > 0,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = extras.gold,
                        contentColor = Color(0xFF2B1B00)
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("scratch_reveal_button")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (user.scratchCardsLeft > 0) "Reveal Card" else "No Cards Left",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}
