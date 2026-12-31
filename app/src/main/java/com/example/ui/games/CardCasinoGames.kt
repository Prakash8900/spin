package com.example.ui.games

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
import androidx.compose.runtime.mutableDoubleStateOf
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
import androidx.compose.ui.graphics.drawscope.Stroke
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
import kotlin.math.roundToLong

// 9) DRAGON VS TIGER
@Composable
fun DragonTigerGame(user: UserEntity, actions: CasinoGameActions) {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val audio = LocalGameAudio.current

    var bet by remember { mutableLongStateOf(25L) }
    var choice by remember { mutableStateOf("dragon") }
    var dragonCard by remember { mutableStateOf<PlayingCard?>(null) }
    var tigerCard by remember { mutableStateOf<PlayingCard?>(null) }
    var winnerSide by remember { mutableStateOf<String?>(null) }
    var dealing by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Pick Dragon, Tiger, or Tie for the showdown!") }
    var isWin by remember { mutableStateOf<Boolean?>(null) }
    val history = remember { mutableStateListOf<HistoryBead>() }

    GameStageCard(
        title = "Dragon vs Tiger",
        subtitle = "High card showdown • Tie pays 8×!",
        badge = "TIE 8×",
        accent = Color(0xFFEA580C)
    ) {
        HistoryBeadRow(beads = history, emptyHint = "BEAD ROAD (D / T / TIE)")

        // Crimson-Obsidian Felt Showdown Arena
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(
                    Brush.horizontalGradient(listOf(Color(0xFF450A0A), Color(0xFF111827), Color(0xFF451A03)))
                )
                .border(2.dp, CasinoPalette.GoldMid.copy(alpha = 0.6f), RoundedCornerShape(22.dp))
                .padding(vertical = 20.dp, horizontal = 14.dp)
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                drawCircle(
                    color = CasinoPalette.GoldMid.copy(alpha = 0.16f),
                    radius = size.minDimension * 0.42f,
                    center = Offset(size.width / 2f, size.height / 2f),
                    style = Stroke(2f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xFFDC2626).copy(alpha = 0.25f),
                        border = BorderStroke(1.dp, Color(0xFFF97316).copy(alpha = 0.7f))
                    ) {
                        Text(
                            "🐉 DRAGON",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFFFED7AA),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    CasinoCardView(
                        card = dragonCard,
                        width = 78.dp,
                        height = 112.dp,
                        highlightBorder = if (winnerSide == "dragon") CasinoPalette.GoldLight else null
                    )
                }

                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Brush.radialGradient(listOf(CasinoPalette.GoldLight, CasinoPalette.GoldDark)))
                        .border(2.dp, Color.White, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text("VS", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black), color = Color(0xFF2B1500))
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xFFD97706).copy(alpha = 0.25f),
                        border = BorderStroke(1.dp, CasinoPalette.GoldLight.copy(alpha = 0.7f))
                    ) {
                        Text(
                            "🐅 TIGER",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFFFDE68A),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    CasinoCardView(
                        card = tigerCard,
                        width = 78.dp,
                        height = 112.dp,
                        highlightBorder = if (winnerSide == "tiger") CasinoPalette.GoldLight else null
                    )
                }
            }
        }

        // 3 Gold-Trimmed Betting Bays
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                Triple("dragon", "DRAGON", "2×") to Color(0xFFEA580C),
                Triple("tie", "TIE", "8×") to Color(0xFF16A34A),
                Triple("tiger", "TIGER", "2×") to Color(0xFFD97706)
            ).forEach { (info, col) ->
                val (key, label, mult) = info
                val sel = choice == key
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (sel) col.copy(alpha = 0.28f) else Color(0xFF131B31),
                    border = BorderStroke(if (sel) 2.dp else 1.dp, if (sel) col else Color.White.copy(alpha = 0.12f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(58.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(enabled = !dealing) {
                            audio?.playTap()
                            choice = key
                        }
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(label, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black), color = Color.White)
                        Text(mult, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (sel) CasinoPalette.GoldLight else col)
                    }
                }
            }
        }

        BetChipBar(bet, user.points, !dealing, { bet = it })
        GameStatusBanner(status, isWin)

        CasinoActionButton(
            text = if (dealing) "DEALING SHOWDOWN..." else "DEAL CARDS  •  ${formatPoints(bet)} PTS",
            accent = Color(0xFFEA580C),
            enabled = !dealing,
            testTag = "dragon_tiger_deal_button",
            onClick = {
                if (dealing) return@CasinoActionButton
                if (user.points < bet) {
                    status = "Insufficient points."
                    isWin = false
                    return@CasinoActionButton
                }
                dealing = true
                isWin = null
                winnerSide = null
                dragonCard = null
                tigerCard = null
                status = "Dealing showdown..."
                scope.launch {
                    delay(300)
                    val d = CasinoDeck.drawCard()
                    dragonCard = d
                    audio?.playCardSlide()
                    delay(420)
                    val t = CasinoDeck.drawCard()
                    tigerCard = t
                    audio?.playCardSlide()
                    val winner = when {
                        d.rank > t.rank -> "dragon"
                        t.rank > d.rank -> "tiger"
                        else -> "tie"
                    }
                    winnerSide = winner
                    val beadCol = when (winner) {
                        "dragon" -> Color(0xFFEA580C)
                        "tiger" -> Color(0xFFF59E0B)
                        else -> Color(0xFF22C55E)
                    }
                    history.add(0, HistoryBead(if (winner == "tie") "TIE" else winner.first().uppercase(), beadCol))
                    if (history.size > 10) history.removeAt(history.lastIndex)
                    val won = winner == choice
                    val mult = if (winner == "tie") 8L else 2L
                    val payout = if (won) bet * mult else 0L
                    val detail = "D:${d.rankLabel} vs T:${t.rankLabel} -> ${winner.uppercase()}"
                    actions.settleInstant("Dragon vs Tiger", bet, payout, detail) { res ->
                        when (res) {
                            is RepoResult.Success -> {
                                isWin = won
                                status = if (won) "🔥 ${winner.uppercase()} wins! +${formatPoints(payout)} pts!" else "${winner.uppercase()} wins. Next deal!"
                                if (won) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                            is RepoResult.Error -> {
                                isWin = false
                                status = res.message
                            }
                        }
                        dealing = false
                    }
                }
            }
        )
    }
}

// 10) ANDAR BAHAR
@Composable
fun AndarBaharGame(user: UserEntity, actions: CasinoGameActions) {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val audio = LocalGameAudio.current

    var bet by remember { mutableLongStateOf(25L) }
    var pickAndar by remember { mutableStateOf(true) }
    var jokerCard by remember { mutableStateOf<PlayingCard?>(null) }
    var andarLast by remember { mutableStateOf<PlayingCard?>(null) }
    var baharLast by remember { mutableStateOf<PlayingCard?>(null) }
    var andarCount by remember { mutableIntStateOf(0) }
    var baharCount by remember { mutableIntStateOf(0) }
    var activeDealSide by remember { mutableStateOf<String?>(null) }
    var dealing by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Match the center Joker card on Andar or Bahar!") }
    var isWin by remember { mutableStateOf<Boolean?>(null) }
    val history = remember { mutableStateListOf<HistoryBead>() }

    GameStageCard(
        title = "Andar Bahar",
        subtitle = "Royal Indian classic • First matching rank wins",
        badge = "1.95×",
        accent = Color(0xFFA855F7)
    ) {
        HistoryBeadRow(beads = history, emptyHint = "RECENT WINNING SIDES (A / B)")

        // Royal Purple Velvet Table
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Brush.radialGradient(listOf(Color(0xFF581C87), Color(0xFF2E1065), Color(0xFF140729))))
                .border(2.dp, CasinoPalette.GoldMid.copy(alpha = 0.6f), RoundedCornerShape(22.dp))
                .padding(vertical = 16.dp, horizontal = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("★ JOKER PEDESTAL ★", fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = 1.2.sp, color = CasinoPalette.GoldLight)
                CasinoCardView(jokerCard, width = 68.dp, height = 96.dp, highlightBorder = CasinoPalette.GoldMid)
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "ANDAR ($andarCount)",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFF86EFAC)
                    )
                    CasinoCardView(
                        card = andarLast,
                        width = 68.dp,
                        height = 96.dp,
                        highlightBorder = if (activeDealSide == "andar") Color(0xFF4ADE80) else null
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "BAHAR ($baharCount)",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFFFDE68A)
                    )
                    CasinoCardView(
                        card = baharLast,
                        width = 68.dp,
                        height = 96.dp,
                        highlightBorder = if (activeDealSide == "bahar") CasinoPalette.GoldLight else null
                    )
                }
            }
        }

        // Royal Andar / Bahar Betting Bays
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf(true to "ANDAR", false to "BAHAR").forEach { (isAndar, label) ->
                val sel = pickAndar == isAndar
                val col = if (isAndar) Color(0xFF16A34A) else Color(0xFFD97706)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (sel) col.copy(alpha = 0.28f) else Color(0xFF131B31),
                    border = BorderStroke(if (sel) 2.dp else 1.dp, if (sel) col else Color.White.copy(alpha = 0.12f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(enabled = !dealing) {
                            audio?.playTap()
                            pickAndar = isAndar
                        }
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(label, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black), color = Color.White)
                        Spacer(Modifier.width(6.dp))
                        Text("1.95×", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = col)
                    }
                }
            }
        }

        BetChipBar(bet, user.points, !dealing, { bet = it })
        GameStatusBanner(status, isWin)

        CasinoActionButton(
            text = if (dealing) "DEALING TO MATCH..." else "DEAL CARDS  •  ${formatPoints(bet)} PTS",
            accent = Color(0xFF9333EA),
            enabled = !dealing,
            testTag = "andar_bahar_deal_button",
            onClick = {
                if (dealing) return@CasinoActionButton
                if (user.points < bet) {
                    status = "Insufficient points."
                    isWin = false
                    return@CasinoActionButton
                }
                dealing = true
                isWin = null
                andarLast = null
                baharLast = null
                andarCount = 0
                baharCount = 0
                activeDealSide = null
                val joker = CasinoDeck.drawCard()
                jokerCard = joker
                audio?.playCardSlide()
                status = "Matching Joker rank ${joker.rankLabel}..."

                scope.launch {
                    var step = 0
                    var winnerIsAndar = false
                    while (step < 14) {
                        delay(180)
                        val sideAndar = step % 2 == 0
                        val card = if (step == 13) {
                            PlayingCard(joker.rank, listOf("♠", "♥", "♦", "♣").random())
                        } else {
                            CasinoDeck.drawCard()
                        }
                        if (sideAndar) {
                            andarLast = card
                            andarCount++
                            activeDealSide = "andar"
                        } else {
                            baharLast = card
                            baharCount++
                            activeDealSide = "bahar"
                        }
                        audio?.playCardSlide()
                        if (card.rank == joker.rank) {
                            winnerIsAndar = sideAndar
                            break
                        }
                        step++
                    }
                    val won = winnerIsAndar == pickAndar
                    val payout = if (won) (bet * 1.95).roundToLong() else 0L
                    val sideName = if (winnerIsAndar) "ANDAR" else "BAHAR"
                    history.add(0, HistoryBead(if (winnerIsAndar) "A" else "B", if (winnerIsAndar) Color(0xFF22C55E) else Color(0xFFF59E0B)))
                    if (history.size > 10) history.removeAt(history.lastIndex)
                    val detail = "Joker ${joker.rankLabel} matched on $sideName"
                    actions.settleInstant("Andar Bahar", bet, payout, detail) { res ->
                        when (res) {
                            is RepoResult.Success -> {
                                isWin = won
                                status = if (won) "🎉 Matched on $sideName! Won ${formatPoints(payout)} pts!" else "Matched on $sideName. Next round!"
                                if (won) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                            is RepoResult.Error -> {
                                isWin = false
                                status = res.message
                            }
                        }
                        dealing = false
                    }
                }
            }
        )
    }
}

// 11) BLACKJACK 21
@Composable
fun BlackjackGame(user: UserEntity, actions: CasinoGameActions) {
    val haptic = LocalHapticFeedback.current
    val audio = LocalGameAudio.current
    val playerHand = remember { mutableStateListOf<PlayingCard>() }
    val dealerHand = remember { mutableStateListOf<PlayingCard>() }
    var bet by remember { mutableLongStateOf(25L) }
    var activeBet by remember { mutableLongStateOf(0L) }
    var inRound by remember { mutableStateOf(false) }
    var dealerRevealed by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Hit to draw, Stand to hold — beat Dealer to 21!") }
    var isWin by remember { mutableStateOf<Boolean?>(null) }

    val playerTotal = CasinoDeck.handValue(playerHand)
    val dealerTotal = if (dealerRevealed) CasinoDeck.handValue(dealerHand) else dealerHand.firstOrNull()?.blackjackValue ?: 0

    fun finishRound(winPoints: Long, message: String, winFlag: Boolean?) {
        inRound = false
        dealerRevealed = true
        actions.creditWin("Blackjack 21", winPoints, message) {
            status = message
            isWin = winFlag
            if (winFlag == true) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    GameStageCard(
        title = "Blackjack 21",
        subtitle = "Authentic emerald felt • Natural BJ pays 2.5×",
        badge = "BJ 2.5×",
        accent = Color(0xFF10B981)
    ) {
        // Real Emerald Casino Felt Table
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.radialGradient(listOf(CasinoPalette.EmeraldFeltLight, CasinoPalette.EmeraldFeltDark, Color(0xFF041C14)))
                )
                .border(2.5.dp, CasinoPalette.GoldMid.copy(alpha = 0.65f), RoundedCornerShape(24.dp))
                .padding(vertical = 18.dp, horizontal = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("DEALER", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black, letterSpacing = 1.sp), color = Color(0xFFA7F3D0))
                Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.45f), border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f))) {
                    Text(
                        text = if (dealerHand.isEmpty()) "0" else "$dealerTotal",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp)
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy((-14).dp)) {
                if (dealerHand.isEmpty()) {
                    CasinoCardView(null, width = 64.dp, height = 92.dp)
                } else {
                    dealerHand.forEachIndexed { i, c ->
                        CasinoCardView(if (i == 1 && !dealerRevealed) null else c, width = 64.dp, height = 92.dp)
                    }
                }
            }

            // Classic gold felt arc label
            Text(
                text = "BLACKJACK PAYS 2.5×  •  DEALER STANDS ON 17",
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                color = CasinoPalette.GoldLight.copy(alpha = 0.65f)
            )

            Row(horizontalArrangement = Arrangement.spacedBy((-14).dp)) {
                if (playerHand.isEmpty()) {
                    CasinoCardView(null, width = 64.dp, height = 92.dp)
                } else {
                    playerHand.forEach { c ->
                        CasinoCardView(
                            card = c,
                            width = 64.dp,
                            height = 92.dp,
                            highlightBorder = if (isWin == true && !inRound) CasinoPalette.GoldLight else null
                        )
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("YOUR HAND", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black, letterSpacing = 1.sp), color = CasinoPalette.GoldLight)
                Surface(shape = CircleShape, color = CasinoPalette.GoldMid.copy(alpha = 0.25f), border = BorderStroke(1.dp, CasinoPalette.GoldLight)) {
                    Text(
                        text = "$playerTotal",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        color = CasinoPalette.GoldLight,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp)
                    )
                }
            }
        }

        if (!inRound) {
            BetChipBar(bet, user.points, true, { bet = it })
        }
        GameStatusBanner(status, isWin)

        if (!inRound) {
            CasinoActionButton(
                text = "DEAL HAND  •  ${formatPoints(bet)} PTS",
                accent = Color(0xFF16A34A),
                testTag = "blackjack_deal_button",
                onClick = {
                    actions.startWager("Blackjack 21", bet) { res ->
                        if (res is RepoResult.Success) {
                            activeBet = bet
                            playerHand.clear()
                            dealerHand.clear()
                            playerHand.add(CasinoDeck.drawCard())
                            playerHand.add(CasinoDeck.drawCard())
                            dealerHand.add(CasinoDeck.drawCard())
                            dealerHand.add(CasinoDeck.drawCard())
                            dealerRevealed = false
                            inRound = true
                            isWin = null
                            audio?.playCardSlide()
                            if (CasinoDeck.handValue(playerHand) == 21) {
                                val payout = (activeBet * 2.5).roundToLong()
                                finishRound(payout, "🃏 BLACKJACK! Won ${formatPoints(payout)} pts!", true)
                            } else {
                                status = "Your move: HIT or STAND?"
                            }
                        } else if (res is RepoResult.Error) {
                            status = res.message
                            isWin = false
                        }
                    }
                }
            )
        } else {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CasinoActionButton(
                    text = "HIT CARD",
                    accent = Color(0xFF16A34A),
                    modifier = Modifier.weight(1f),
                    onClick = {
                        playerHand.add(CasinoDeck.drawCard())
                        audio?.playCardSlide()
                        val total = CasinoDeck.handValue(playerHand)
                        if (total > 21) {
                            finishRound(0L, "Bust ($total)! Dealer wins.", false)
                        } else if (total == 21) {
                            dealerRevealed = true
                            while (CasinoDeck.handValue(dealerHand) < 17) dealerHand.add(CasinoDeck.drawCard())
                            val dVal = CasinoDeck.handValue(dealerHand)
                            if (dVal == 21) finishRound(activeBet, "Push at 21! Bet refunded.", null)
                            else finishRound(activeBet * 2, "21! Won ${formatPoints(activeBet * 2)} pts!", true)
                        }
                    }
                )
                CasinoActionButton(
                    text = "STAND ($playerTotal)",
                    accent = Color(0xFF475569),
                    modifier = Modifier.weight(1f),
                    onClick = {
                        dealerRevealed = true
                        audio?.playCardSlide()
                        while (CasinoDeck.handValue(dealerHand) < 17) {
                            dealerHand.add(CasinoDeck.drawCard())
                        }
                        val pVal = CasinoDeck.handValue(playerHand)
                        val dVal = CasinoDeck.handValue(dealerHand)
                        when {
                            dVal > 21 || pVal > dVal -> finishRound(activeBet * 2, "Beat Dealer ($pVal vs $dVal)! +${formatPoints(activeBet * 2)} pts!", true)
                            pVal == dVal -> finishRound(activeBet, "Push ($pVal vs $dVal). Bet returned!", null)
                            else -> finishRound(0L, "Dealer wins ($dVal vs $pVal).", false)
                        }
                    }
                )
            }
        }
    }
}

// 12) HI-LO CARDS
@Composable
fun HiLoGame(user: UserEntity, actions: CasinoGameActions) {
    val haptic = LocalHapticFeedback.current
    val audio = LocalGameAudio.current
    var bet by remember { mutableLongStateOf(25L) }
    var activeBet by remember { mutableLongStateOf(0L) }
    var currentCard by remember { mutableStateOf<PlayingCard?>(PlayingCard(7, "♠")) }
    val trailCards = remember { mutableStateListOf<PlayingCard>() }
    var multiplier by remember { mutableDoubleStateOf(1.0) }
    var streak by remember { mutableIntStateOf(0) }
    var inRound by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Predict Higher or Lower to grow your streak!") }
    var isWin by remember { mutableStateOf<Boolean?>(null) }

    val rank = currentCard?.rank ?: 7
    val higherChancePct = (((15 - rank).coerceIn(1, 13)) / 13.0 * 100.0).toInt()
    val lowerChancePct = (((rank - 1).coerceIn(1, 13)) / 13.0 * 100.0).toInt()

    fun makeGuess(guessHigh: Boolean) {
        val prev = currentCard ?: return
        trailCards.add(0, prev)
        if (trailCards.size > 4) trailCards.removeAt(trailCards.lastIndex)
        val next = CasinoDeck.drawCard()
        currentCard = next
        audio?.playCardSlide()
        val correct = if (guessHigh) next.rank >= prev.rank else next.rank <= prev.rank
        if (correct) {
            streak++
            multiplier *= 1.38
            isWin = true
            audio?.playGemDiscover(streak)
            status = "Nice! ${next.rankLabel}${next.suit} — Streak $streak (${CasinoDeck.formatMult(multiplier)})"
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        } else {
            inRound = false
            isWin = false
            audio?.playLoss()
            val lostMsg = "Missed! Drew ${next.rankLabel}${next.suit} after ${prev.rankLabel}${prev.suit}."
            actions.creditWin("Hi-Lo Cards", 0L, lostMsg) {
                status = lostMsg
            }
        }
    }

    GameStageCard(
        title = "Hi-Lo Cards",
        subtitle = "Build streaks • Live card odds indicator",
        badge = if (inRound) CasinoDeck.formatMult(multiplier) else "STREAK ×",
        accent = Color(0xFF6366F1)
    ) {
        // Royal Indigo Table Stage with Card Trail + Live Probability Readout
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Brush.radialGradient(listOf(Color(0xFF3730A3), Color(0xFF1E1B4B), Color(0xFF0B0A1F))))
                .border(2.dp, Color(0xFF818CF8).copy(alpha = 0.55f), RoundedCornerShape(22.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CasinoCardView(currentCard, width = 82.dp, height = 118.dp, highlightBorder = CasinoPalette.GoldMid)
                    if (trailCards.isNotEmpty()) {
                        Row(horizontalArrangement = Arrangement.spacedBy((-18).dp)) {
                            trailCards.take(3).forEach { prev ->
                                CasinoCardView(prev, width = 44.dp, height = 64.dp)
                            }
                        }
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("STREAK", fontSize = 9.sp, letterSpacing = 1.sp, fontWeight = FontWeight.Bold, color = Color(0xFFC7D2FE))
                    Text("$streak", style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Black), color = Color.White)
                    Text(
                        CasinoDeck.formatMult(multiplier),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                        color = CasinoPalette.GoldLight
                    )
                    if (inRound) {
                        Text(
                            "${formatPoints((activeBet * multiplier).roundToLong())} pts",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFF86EFAC)
                        )
                    }
                }
            }

            // Live Higher / Lower Odds Strip
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF16A34A).copy(alpha = 0.2f))
                        .border(1.dp, Color(0xFF22C55E).copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                        .padding(vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("▲ HIGHER  $higherChancePct%", fontSize = 11.sp, fontWeight = FontWeight.Black, color = Color(0xFF86EFAC))
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFDC2626).copy(alpha = 0.2f))
                        .border(1.dp, Color(0xFFEF4444).copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                        .padding(vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("▼ LOWER  $lowerChancePct%", fontSize = 11.sp, fontWeight = FontWeight.Black, color = Color(0xFFFCA5A5))
                }
            }
        }

        if (!inRound) {
            BetChipBar(bet, user.points, true, { bet = it })
        }
        GameStatusBanner(status, isWin, playDefaultAudio = false)

        if (!inRound) {
            CasinoActionButton(
                text = "START HI-LO  •  ${formatPoints(bet)} PTS",
                accent = Color(0xFF4F46E5),
                onClick = {
                    actions.startWager("Hi-Lo Cards", bet) { res ->
                        if (res is RepoResult.Success) {
                            activeBet = bet
                            trailCards.clear()
                            currentCard = CasinoDeck.drawCard()
                            audio?.playCardSlide()
                            multiplier = 1.0
                            streak = 0
                            inRound = true
                            isWin = null
                            status = "Current: ${currentCard?.rankLabel}${currentCard?.suit}. Higher or Lower?"
                        } else if (res is RepoResult.Error) {
                            status = res.message
                            isWin = false
                        }
                    }
                }
            )
        } else {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CasinoActionButton(
                    text = "▲ HIGHER",
                    accent = Color(0xFF16A34A),
                    modifier = Modifier.weight(1f),
                    onClick = { makeGuess(true) }
                )
                CasinoActionButton(
                    text = "▼ LOWER",
                    accent = Color(0xFFDC2626),
                    modifier = Modifier.weight(1f),
                    onClick = { makeGuess(false) }
                )
            }
            if (streak > 0) {
                CasinoActionButton(
                    text = "CASH OUT  ${formatPoints((activeBet * multiplier).roundToLong())} PTS",
                    accent = CasinoPalette.GoldMid,
                    contentColor = Color(0xFF2B1500),
                    onClick = {
                        val payout = (activeBet * multiplier).roundToLong()
                        inRound = false
                        audio?.playCashOut()
                        actions.creditWin("Hi-Lo Cards", payout, "Cashed out at ${CasinoDeck.formatMult(multiplier)}") {
                            isWin = true
                            status = "💰 Cashed out ${formatPoints(payout)} pts!"
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                    }
                )
            }
        }
    }
}
