package com.example.ui.screens

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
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
import com.example.ui.games.CasinoActionButton
import com.example.ui.games.CasinoGameActions
import com.example.ui.games.CasinoPalette
import com.example.ui.games.CoinFlipGame
import com.example.ui.games.GameStageCard
import com.example.ui.games.GameStatusBanner
import com.example.ui.games.HistoryBead
import com.example.ui.games.HistoryBeadRow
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
    val audio = LocalGameAudio.current
    val triggerConfetti = LocalConfettiTrigger.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val rotation = remember { Animatable(0f) }
    val pointerBounce = remember { Animatable(0f) }
    var isSpinning by remember { mutableStateOf(false) }
    var resultText by remember { mutableStateOf("Tap SPIN to test your fortune!") }
    var lastPrize by remember { mutableStateOf<Long?>(null) }
    val spinHistory = remember { mutableStateListOf<HistoryBead>() }

    val bulbTransition = rememberInfiniteTransition(label = "wheel_bulbs")
    val bulbPhase by bulbTransition.animateFloat(
        initialValue = 0f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isSpinning) 260 else 900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "bulb_phase"
    )

    val segments = GameRules.wheelSegments
    val sweepAngle = 360f / segments.size

    GameStageCard(
        title = "Fortune Wheel",
        subtitle = "Daily lucky spin • Up to 100 pts jackpot",
        badge = "${user.spinsLeft} SPINS",
        accent = CasinoPalette.GoldMid
    ) {
        HistoryBeadRow(
            beads = spinHistory,
            emptyHint = "RECENT WHEEL WINS"
        )

        // Wheel Cabinet Stage with Chasing Bulbs
        Box(
            modifier = Modifier
                .size(298.dp)
                .padding(top = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            // Ambient outer spotlight glow
            Canvas(modifier = Modifier.size(296.dp)) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            CasinoPalette.GoldMid.copy(alpha = if (isSpinning) 0.40f else 0.20f),
                            Color.Transparent
                        )
                    ),
                    radius = size.minDimension / 2f
                )
            }

            Canvas(
                modifier = Modifier
                    .size(274.dp)
                    .testTag("spin_wheel_canvas")
            ) {
                val diameter = size.minDimension
                val radius = diameter / 2f
                val center = Offset(size.width / 2f, size.height / 2f)

                // Deep drop shadow ring
                drawCircle(color = Color.Black.copy(alpha = 0.55f), radius = radius, center = Offset(center.x, center.y + 5f))

                // Outer brushed-gold metallic bezel
                drawCircle(
                    brush = Brush.sweepGradient(
                        listOf(
                            Color(0xFFB45309),
                            Color(0xFFFFE58F),
                            Color(0xFFD97706),
                            Color(0xFFFFF3C4),
                            Color(0xFF92400E),
                            Color(0xFFB45309)
                        )
                    ),
                    radius = radius,
                    center = center
                )
                drawCircle(color = Color(0xFF14182D), radius = radius - 6f, center = center)

                val wheelRadius = radius - 22f
                val topLeft = Offset(center.x - wheelRadius, center.y - wheelRadius)
                val arcSize = Size(wheelRadius * 2f, wheelRadius * 2f)

                rotate(degrees = rotation.value, pivot = center) {
                    segments.forEachIndexed { idx, seg ->
                        val startAngle = idx * sweepAngle
                        val baseColor = Color(seg.colorHex)
                        val lighter = Color(
                            red = (baseColor.red * 1.25f).coerceAtMost(1f),
                            green = (baseColor.green * 1.25f).coerceAtMost(1f),
                            blue = (baseColor.blue * 1.25f).coerceAtMost(1f),
                            alpha = 1f
                        )
                        drawArc(
                            brush = Brush.radialGradient(
                                colors = listOf(lighter, baseColor),
                                center = center,
                                radius = wheelRadius
                            ),
                            startAngle = startAngle,
                            sweepAngle = sweepAngle,
                            useCenter = true,
                            topLeft = topLeft,
                            size = arcSize
                        )
                        drawArc(
                            color = CasinoPalette.GoldLight.copy(alpha = 0.65f),
                            startAngle = startAngle,
                            sweepAngle = sweepAngle,
                            useCenter = true,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = 3f)
                        )

                        // Segment prize label
                        val midAngleDeg = startAngle + sweepAngle / 2f
                        val midAngleRad = midAngleDeg * PI / 180.0
                        val textDist = wheelRadius * 0.66f
                        val tx = center.x + (textDist * cos(midAngleRad)).toFloat()
                        val ty = center.y + (textDist * sin(midAngleRad)).toFloat()

                        drawContext.canvas.nativeCanvas.apply {
                            save()
                            translate(tx, ty)
                            rotate(midAngleDeg + 90f)
                            val paint = Paint().apply {
                                color = android.graphics.Color.WHITE
                                textAlign = Paint.Align.CENTER
                                textSize = 39f
                                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                                isAntiAlias = true
                                setShadowLayer(6f, 0f, 3f, android.graphics.Color.argb(180, 0, 0, 0))
                            }
                            drawText(seg.label, 0f, 13f, paint)
                            restore()
                        }

                        // Brass peg pin on each divider
                        val divRad = startAngle * PI / 180.0
                        val px = center.x + ((wheelRadius - 4f) * cos(divRad)).toFloat()
                        val py = center.y + ((wheelRadius - 4f) * sin(divRad)).toFloat()
                        drawCircle(color = Color(0xFF451A03), radius = 5.5f, center = Offset(px, py))
                        drawCircle(color = CasinoPalette.GoldLight, radius = 3.5f, center = Offset(px - 0.8f, py - 0.8f))
                    }
                }

                // Inner brass bevel ring separating wheel from bezel
                drawCircle(color = CasinoPalette.GoldMid, radius = wheelRadius, center = center, style = Stroke(width = 3.5f))

                // 24 animated chasing marquee bulbs
                val litIndex = bulbPhase.toInt() % 2
                for (i in 0 until 24) {
                    val angleRad = (i * 15.0) * PI / 180.0
                    val bx = center.x + ((radius - 14f) * cos(angleRad)).toFloat()
                    val by = center.y + ((radius - 14f) * sin(angleRad)).toFloat()
                    val isLit = (i % 2) == litIndex
                    drawCircle(
                        color = if (isLit) Color(0xFFFFE58F).copy(alpha = 0.45f) else Color.Transparent,
                        radius = 7.5f,
                        center = Offset(bx, by)
                    )
                    drawCircle(
                        color = if (isLit) Color(0xFFFFF7D6) else Color(0xFFD97706).copy(alpha = 0.55f),
                        radius = 4f,
                        center = Offset(bx, by)
                    )
                }

                // Glossy top-left dome reflection
                drawArc(
                    brush = Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.14f), Color.Transparent)
                    ),
                    startAngle = 195f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(center.x - wheelRadius, center.y - wheelRadius),
                    size = Size(wheelRadius * 2f, wheelRadius * 2f),
                    style = Stroke(width = 16f, cap = StrokeCap.Round)
                )
            }

            // Sculpted Center SPIN Hub Medallion
            Box(
                modifier = Modifier
                    .size(66.dp)
                    .shadow(10.dp, CircleShape)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(Color(0xFFFFF3C4), CasinoPalette.GoldMid, Color(0xFF92400E))
                        )
                    )
                    .border(2.5.dp, Color.White, CircleShape)
                    .clickable(enabled = !isSpinning && user.spinsLeft > 0) {
                        // Direct tap on center hub spins too!
                        if (isSpinning || user.spinsLeft <= 0) return@clickable
                        isSpinning = true
                        lastPrize = null
                        resultText = "Spinning fortune wheel..."
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSpinWheel { outcome ->
                            when (outcome) {
                                is RepoResult.Success -> {
                                    val data = outcome.data
                                    scope.launch {
                                        val segCenter = data.winningIndex * sweepAngle + sweepAngle / 2f
                                        val desiredMod = ((270f - segCenter) % 360f + 360f) % 360f
                                        val currentMod = ((rotation.value % 360f) + 360f) % 360f
                                        val deltaMod = ((desiredMod - currentMod) + 360f) % 360f
                                        val target = rotation.value + (360f * 6f) + deltaMod
                                        val tickJob = launch {
                                            repeat(16) { step ->
                                                audio?.playWheelPegTick()
                                                pointerBounce.snapTo(-18f)
                                                pointerBounce.animateTo(0f, tween(70))
                                                delay((90L + step * 15L).coerceAtMost(290L))
                                            }
                                        }
                                        rotation.animateTo(
                                            targetValue = target,
                                            animationSpec = tween(3600, easing = CubicBezierEasing(0.18f, 0.85f, 0.25f, 1f))
                                        )
                                        tickJob.cancel()
                                        pointerBounce.snapTo(0f)
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        if (data.prizeWon >= 50L) audio?.playBigWin() else audio?.playWin()
                                        triggerConfetti()
                                        lastPrize = data.prizeWon
                                        resultText = data.message
                                        spinHistory.add(0, HistoryBead("+${data.prizeWon}", if (data.prizeWon >= 50L) CasinoPalette.GoldMid else CasinoPalette.NeonGreen))
                                        if (spinHistory.size > 8) spinHistory.removeAt(spinHistory.lastIndex)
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
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(Brush.verticalGradient(listOf(Color(0xFF1E293B), Color(0xFF0B1020))))
                        .border(1.dp, CasinoPalette.GoldLight.copy(alpha = 0.7f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isSpinning) "★" else "SPIN",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp
                        ),
                        color = CasinoPalette.GoldLight
                    )
                }
            }

            // Spring-loaded Metallic Flapper Pointer at 12 o'clock
            Canvas(
                modifier = Modifier
                    .size(width = 38.dp, height = 38.dp)
                    .align(Alignment.TopCenter)
                    .graphicsLayer {
                        rotationZ = pointerBounce.value
                        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 0.15f)
                    }
            ) {
                val p = Path().apply {
                    moveTo(size.width / 2f, size.height)
                    lineTo(size.width * 0.12f, 4f)
                    lineTo(size.width * 0.88f, 4f)
                    close()
                }
                drawPath(p, color = Color.Black.copy(alpha = 0.45f))
                drawPath(
                    p,
                    brush = Brush.verticalGradient(listOf(Color(0xFFFFE58F), Color(0xFFDC2626)))
                )
                drawPath(p, color = Color.White, style = Stroke(width = 3f))
                drawCircle(color = CasinoPalette.GoldLight, radius = 6.5f, center = Offset(size.width / 2f, 9f))
            }
        }

        GameStatusBanner(
            text = resultText,
            isWin = if (lastPrize != null) true else null,
            playDefaultAudio = false
        )

        CasinoActionButton(
            text = when {
                isSpinning -> "SPINNING..."
                user.spinsLeft > 0 -> "SPIN WHEEL (${user.spinsLeft} LEFT)"
                else -> "NO SPINS LEFT TODAY"
            },
            accent = CasinoPalette.GoldMid,
            contentColor = Color(0xFF2B1500),
            enabled = !isSpinning && user.spinsLeft > 0,
            testTag = "spin_now_button",
            onClick = {
                if (isSpinning || user.spinsLeft <= 0) return@CasinoActionButton
                isSpinning = true
                lastPrize = null
                resultText = "Spinning fortune wheel..."
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onSpinWheel { outcome ->
                    when (outcome) {
                        is RepoResult.Success -> {
                            val data = outcome.data
                            scope.launch {
                                val segCenter = data.winningIndex * sweepAngle + sweepAngle / 2f
                                val desiredMod = ((270f - segCenter) % 360f + 360f) % 360f
                                val currentMod = ((rotation.value % 360f) + 360f) % 360f
                                val deltaMod = ((desiredMod - currentMod) + 360f) % 360f
                                val target = rotation.value + (360f * 6f) + deltaMod

                                val tickJob = launch {
                                    repeat(16) { step ->
                                        audio?.playWheelPegTick()
                                        pointerBounce.snapTo(-18f)
                                        pointerBounce.animateTo(0f, tween(70))
                                        delay((90L + step * 15L).coerceAtMost(290L))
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
                                pointerBounce.snapTo(0f)
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                if (data.prizeWon >= 50L) audio?.playBigWin() else audio?.playWin()
                                triggerConfetti()
                                lastPrize = data.prizeWon
                                resultText = data.message
                                spinHistory.add(0, HistoryBead("+${data.prizeWon}", if (data.prizeWon >= 50L) CasinoPalette.GoldMid else CasinoPalette.NeonGreen))
                                if (spinHistory.size > 8) spinHistory.removeAt(spinHistory.lastIndex)
                                isSpinning = false
                            }
                        }
                        is RepoResult.Error -> {
                            resultText = outcome.message
                            isSpinning = false
                        }
                    }
                }
            }
        )
    }
}

@Composable
private fun SlotMachineGameView(
    user: UserEntity,
    onPlaySlots: ((RepoResult<SlotOutcome>) -> Unit) -> Unit
) {
    val audio = LocalGameAudio.current
    val triggerConfetti = LocalConfettiTrigger.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    var reelValues by remember { mutableStateOf(listOf("🍒", "７", "⭐")) }
    var isSpinning by remember { mutableStateOf(false) }
    var resultText by remember { mutableStateOf("Match 3 symbols or any 2 🍒 to win!") }
    var wonLast by remember { mutableStateOf<Boolean?>(null) }

    val marqueeAnim = rememberInfiniteTransition(label = "slot_marquee")
    val glowPulse by marqueeAnim.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(if (isSpinning) 220 else 750), RepeatMode.Reverse),
        label = "slot_glow"
    )

    GameStageCard(
        title = "Lucky 777 Slots",
        subtitle = "3-reel Vegas cabinet • Jackpot 500 pts",
        badge = "${user.slotsTokens} TOKENS",
        accent = Color(0xFFE11D48)
    ) {
        // Classic Las Vegas Cabinet Frame
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(12.dp, RoundedCornerShape(22.dp))
                .clip(RoundedCornerShape(22.dp))
                .background(
                    Brush.verticalGradient(listOf(Color(0xFF4C0519), Color(0xFF1F0714), Color(0xFF0F172A)))
                )
                .border(
                    width = 2.5.dp,
                    brush = Brush.verticalGradient(listOf(CasinoPalette.GoldLight, CasinoPalette.GoldDark, CasinoPalette.GoldLight)),
                    shape = RoundedCornerShape(22.dp)
                )
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Flashing Marquee Bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xFF881337), Color(0xFFBE123C), Color(0xFF881337))))
                    .border(1.5.dp, CasinoPalette.GoldLight.copy(alpha = 0.85f), RoundedCornerShape(12.dp))
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "★  JACKPOT  500  PTS  ★",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.6.sp
                    ),
                    color = CasinoPalette.GoldLight.copy(alpha = glowPulse)
                )
            }

            // Reel Window with Brushed-Chrome Frame + Center Payline Laser
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF090D16))
                    .border(2.dp, Color(0xFF94A3B8), RoundedCornerShape(16.dp))
                    .padding(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    reelValues.forEachIndexed { idx, symbol ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(114.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color(0xFFCBD5E1),
                                            Color(0xFFFFFFFF),
                                            Color(0xFFFFFFFF),
                                            Color(0xFF94A3B8)
                                        )
                                    )
                                )
                                .border(
                                    width = if (wonLast == true) 2.5.dp else 1.5.dp,
                                    color = if (wonLast == true) CasinoPalette.GoldMid else Color(0xFF475569),
                                    shape = RoundedCornerShape(12.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = symbol,
                                fontSize = 46.sp
                            )
                            // Cylindrical glass sheen top & bottom
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .fillMaxWidth()
                                    .height(22.dp)
                                    .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.22f), Color.Transparent)))
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .height(22.dp)
                                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.28f))))
                            )
                        }
                    }
                }

                // Glowing Center Payline Laser
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(
                            if (wonLast == true) CasinoPalette.GoldLight else Color(0xFFEF4444).copy(alpha = 0.55f)
                        )
                )
            }
        }

        GameStatusBanner(
            text = resultText,
            isWin = wonLast,
            playDefaultAudio = false
        )

        CasinoActionButton(
            text = when {
                isSpinning -> "REELS SPINNING..."
                user.slotsTokens > 0 -> "SPIN SLOTS (1 TOKEN)"
                else -> "NO TOKENS LEFT"
            },
            accent = Color(0xFFE11D48),
            enabled = !isSpinning && user.slotsTokens > 0,
            testTag = "play_slots_button",
            onClick = {
                if (isSpinning || user.slotsTokens < 1) return@CasinoActionButton
                isSpinning = true
                wonLast = null
                resultText = "Spinning reels..."
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)

                onPlaySlots { outcome ->
                    when (outcome) {
                        is RepoResult.Success -> {
                            val data = outcome.data
                            scope.launch {
                                // Staggered 3-reel mechanical stop for authentic Vegas feel
                                repeat(14) { step ->
                                    val r0 = if (step >= 6) data.reels[0] else GameRules.slotSymbols.random()
                                    val r1 = if (step >= 10) data.reels[1] else GameRules.slotSymbols.random()
                                    val r2 = GameRules.slotSymbols.random()
                                    reelValues = listOf(r0, r1, r2)
                                    if (step == 6 || step == 10 || step % 2 == 0) audio?.playSlotReelTick()
                                    delay(75)
                                }
                                reelValues = data.reels
                                audio?.playSlotReelTick()
                                wonLast = data.winPoints > 0
                                resultText = data.message
                                if (data.winPoints > 0) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    if (data.winPoints >= 100L) audio?.playSlotJackpot() else audio?.playWin()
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
            }
        )

        // Compact Icon-Chip Payout Table
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color.Black.copy(alpha = 0.30f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    "PAYOUT TABLE  •  ANY 2 🍒 WIN 10 PTS",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = 0.6.sp),
                    color = CasinoPalette.GoldLight,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    listOf("🍒×3" to "25", "🍋×3" to "50", "🍊×3" to "75", "🍉×3" to "125").forEach { (k, v) ->
                        PayoutBadge(k, v)
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    listOf("⭐×3" to "250", "🔔×3" to "375", "７×3" to "500").forEach { (k, v) ->
                        PayoutBadge(k, v, highlight = k.startsWith("７"))
                    }
                }
            }
        }
    }
}

@Composable
private fun PayoutBadge(combo: String, pts: String, highlight: Boolean = false) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (highlight) CasinoPalette.GoldMid.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.06f))
            .border(1.dp, if (highlight) CasinoPalette.GoldLight.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.1f), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(combo, fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.Bold)
        Text(pts, fontSize = 11.sp, color = CasinoPalette.GoldLight, fontWeight = FontWeight.Black)
    }
}

@Composable
private fun ScratchCardGameView(
    user: UserEntity,
    onScratchCard: ((RepoResult<ScratchOutcome>) -> Unit) -> Unit
) {
    val audio = LocalGameAudio.current
    val triggerConfetti = LocalConfettiTrigger.current
    val haptic = LocalHapticFeedback.current
    val scratchPoints = remember { mutableStateListOf<Offset>() }
    var isLoading by remember { mutableStateOf(false) }
    var currentPrize by remember { mutableStateOf<Long?>(null) }
    var revealed by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf("Drag across the metallic foil or tap Reveal!") }
    var scratchDragCount by remember { mutableIntStateOf(0) }
    var canvasWidth by remember { mutableFloatStateOf(1f) }

    val shimmerAnim = rememberInfiniteTransition(label = "foil_shimmer")
    val shimmerX by shimmerAnim.animateFloat(
        initialValue = -0.3f,
        targetValue = 1.4f,
        animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Restart),
        label = "shimmer_x"
    )

    val scratchProgress = if (revealed) 1f else (scratchDragCount / 18f).coerceIn(0f, 1f)

    fun triggerScratch() {
        if (isLoading || revealed || user.scratchCardsLeft <= 0) return
        audio?.playScratchFoil()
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
        statusText = "Scratch the golden foil to reveal your prize!"
    }

    GameStageCard(
        title = "Gold Scratcher",
        subtitle = "Instant foil ticket • Win up to 100 pts",
        badge = "${user.scratchCardsLeft} TICKETS",
        accent = Color(0xFFF59E0B)
    ) {
        // Scratch Progress Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "FOIL CLEARED",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp),
                color = CasinoPalette.MutedText
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.12f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(scratchProgress)
                        .height(6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Brush.horizontalGradient(listOf(CasinoPalette.GoldMid, CasinoPalette.GoldLight)))
                )
            }
            Text(
                text = "${(scratchProgress * 100).toInt()}%",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = CasinoPalette.GoldLight
            )
        }

        // Authentic Perforated Ticket Surface
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(194.dp)
                .shadow(12.dp, RoundedCornerShape(22.dp))
                .clip(RoundedCornerShape(22.dp))
                .background(
                    Brush.linearGradient(
                        if (revealed && (currentPrize ?: 0L) > 0L) {
                            listOf(Color(0xFF78350F), Color(0xFFB45309), Color(0xFF78350F))
                        } else {
                            listOf(Color(0xFF1E293B), Color(0xFF0F172A))
                        }
                    )
                )
                .border(2.5.dp, CasinoPalette.GoldMid, RoundedCornerShape(22.dp))
                .testTag("scratch_card_area"),
            contentAlignment = Alignment.Center
        ) {
            // Revealed prize vault background
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = when {
                        !revealed -> "✦"
                        (currentPrize ?: 0L) > 0L -> "🏆"
                        else -> "✦"
                    },
                    fontSize = 38.sp
                )
                Text(
                    text = when {
                        !revealed -> "HIDDEN PRIZE"
                        (currentPrize ?: 0L) > 0L -> "+${currentPrize} PTS"
                        else -> "NO WIN"
                    },
                    style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Black, letterSpacing = 1.sp),
                    color = if (revealed && (currentPrize ?: 0L) > 0L) CasinoPalette.GoldLight else Color.White
                )
                if (revealed && (currentPrize ?: 0L) > 0L) {
                    Text(
                        text = "INSTANT TICKET WINNER!",
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp, fontWeight = FontWeight.Bold),
                        color = Color(0xFF86EFAC)
                    )
                }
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
                                    if (scratchDragCount % 4 == 1) audio?.playScratchFoil()
                                    if (scratchDragCount >= 18) {
                                        triggerScratch()
                                    }
                                }
                            )
                        }
                ) {
                    // Rich holographic silver-platinum foil
                    drawRect(
                        brush = Brush.linearGradient(
                            listOf(Color(0xFF64748B), Color(0xFFE2E8F0), Color(0xFF94A3B8), Color(0xFFCBD5E1), Color(0xFF475569))
                        )
                    )
                    // Moving metallic glint band
                    val glintCenter = shimmerX * size.width
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.55f), Color.Transparent),
                            start = Offset(glintCenter - 90f, 0f),
                            end = Offset(glintCenter + 90f, size.height)
                        )
                    )
                    // Subtle embossed inner ticket frame
                    drawRoundRect(
                        color = Color(0xFF334155).copy(alpha = 0.35f),
                        topLeft = Offset(14f, 14f),
                        size = Size(size.width - 28f, size.height - 28f),
                        cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                        style = Stroke(width = 2f)
                    )
                    // Erase dragged strokes
                    scratchPoints.forEach { pt ->
                        drawCircle(
                            color = Color.Transparent,
                            radius = 42f,
                            center = pt,
                            blendMode = BlendMode.Clear
                        )
                    }
                }

                if (scratchPoints.isEmpty()) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF0F172A).copy(alpha = 0.72f))
                            .border(1.5.dp, CasinoPalette.GoldLight.copy(alpha = 0.8f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 20.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = if (user.scratchCardsLeft > 0) "SCRATCH HERE" else "NO TICKETS LEFT",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.6.sp
                            ),
                            color = CasinoPalette.GoldLight
                        )
                        if (user.scratchCardsLeft > 0) {
                            Text(
                                text = "WIN UP TO 100 PTS",
                                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }

            // Left & Right ticket notch cutouts
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .size(20.dp)
                    .graphicsLayer { translationX = -10.dp.toPx() }
                    .clip(CircleShape)
                    .background(CasinoPalette.CabinetBottom)
                    .border(2.dp, CasinoPalette.GoldMid, CircleShape)
            )
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .size(20.dp)
                    .graphicsLayer { translationX = 10.dp.toPx() }
                    .clip(CircleShape)
                    .background(CasinoPalette.CabinetBottom)
                    .border(2.dp, CasinoPalette.GoldMid, CircleShape)
            )
        }

        GameStatusBanner(
            text = statusText,
            isWin = if (revealed) (currentPrize ?: 0L) > 0L else null,
            playDefaultAudio = false
        )

        if (revealed) {
            CasinoActionButton(
                text = if (user.scratchCardsLeft > 0) "NEXT SCRATCH TICKET" else "COME BACK TOMORROW",
                accent = CasinoPalette.GoldMid,
                contentColor = Color(0xFF2B1500),
                enabled = user.scratchCardsLeft > 0,
                testTag = "scratch_next_card_button",
                onClick = ::resetCard
            )
        } else {
            CasinoActionButton(
                text = if (user.scratchCardsLeft > 0) "REVEAL TICKET NOW" else "NO TICKETS LEFT",
                accent = Color(0xFFF59E0B),
                contentColor = Color(0xFF2B1500),
                enabled = !isLoading && user.scratchCardsLeft > 0,
                testTag = "scratch_reveal_button",
                onClick = ::triggerScratch
            )
        }
    }
}

