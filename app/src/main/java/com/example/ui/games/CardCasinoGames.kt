package com.example.ui.games

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.RepoResult
import com.example.data.UserEntity
import com.example.ui.formatPoints
import com.example.ui.theme.SpinEarnTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToLong

// 9) DRAGON VS TIGER
@Composable
fun DragonTigerGame(user: UserEntity, actions: CasinoGameActions) {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    var bet by remember { mutableLongStateOf(25L) }
    var choice by remember { mutableStateOf("dragon") } // dragon | tie | tiger
    var dragonCard by remember { mutableStateOf<PlayingCard?>(null) }
    var tigerCard by remember { mutableStateOf<PlayingCard?>(null) }
    var dealing by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Pick Dragon, Tiger, or Tie!") }
    var isWin by remember { mutableStateOf<Boolean?>(null) }

    GameStageCard(
        title = "Dragon vs Tiger",
        subtitle = "Higher card wins • Tie pays 8×!",
        badge = "Tie 8×",
        accent = Color(0xFFEA580C)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Brush.horizontalGradient(listOf(Color(0xFF7C2D12), Color(0xFF1E293B), Color(0xFF78350F))))
                .padding(vertical = 18.dp, horizontal = 12.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("🐉 DRAGON", style = MaterialTheme.typography.labelLarge, color = Color(0xFFFED7AA))
                Spacer(Modifier.height(8.dp))
                CasinoCardView(dragonCard)
            }
            Text("VS", style = MaterialTheme.typography.headlineMedium, color = SpinEarnTokens.extras.gold)
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("🐅 TIGER", style = MaterialTheme.typography.labelLarge, color = Color(0xFFFDE68A))
                Spacer(Modifier.height(8.dp))
                CasinoCardView(tigerCard)
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                Triple("dragon", "Dragon", "2×"),
                Triple("tie", "Tie", "8×"),
                Triple("tiger", "Tiger", "2×")
            ).forEach { (key, label, mult) ->
                val sel = choice == key
                val col = when (key) {
                    "dragon" -> Color(0xFFEA580C)
                    "tiger" -> Color(0xFFD97706)
                    else -> Color(0xFF16A34A)
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (sel) col else col.copy(alpha = 0.16f),
                    modifier = Modifier
                        .weight(1f)
                        .clickable(enabled = !dealing) { choice = key }
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 11.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(label, style = MaterialTheme.typography.titleSmall, color = if (sel) Color.White else col)
                        Text(mult, style = MaterialTheme.typography.labelSmall, color = if (sel) Color.White.copy(alpha = 0.9f) else col)
                    }
                }
            }
        }

        BetChipBar(bet, user.points, !dealing, { bet = it })
        GameStatusBanner(status, isWin)

        Button(
            onClick = {
                if (dealing) return@Button
                if (user.points < bet) {
                    status = "Insufficient points."
                    isWin = false
                    return@Button
                }
                dealing = true
                isWin = null
                dragonCard = null
                tigerCard = null
                status = "Dealing cards..."
                scope.launch {
                    delay(350)
                    val d = CasinoDeck.drawCard()
                    dragonCard = d
                    delay(400)
                    val t = CasinoDeck.drawCard()
                    tigerCard = t
                    val winner = when {
                        d.rank > t.rank -> "dragon"
                        t.rank > d.rank -> "tiger"
                        else -> "tie"
                    }
                    val won = winner == choice
                    val mult = if (winner == "tie") 8L else 2L
                    val payout = if (won) bet * mult else 0L
                    val detail = "D:${d.rankLabel} vs T:${t.rankLabel} -> ${winner.uppercase()}"
                    actions.settleInstant("Dragon vs Tiger", bet, payout, detail) { res ->
                        when (res) {
                            is RepoResult.Success -> {
                                isWin = won
                                status = if (won) "🔥 ${winner.uppercase()} wins! +${formatPoints(payout)} pts!" else "${winner.uppercase()} wins. Better luck next deal!"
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
            },
            enabled = !dealing,
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEA580C)),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("dragon_tiger_deal_button")
        ) {
            Text(if (dealing) "Dealing..." else "Deal Showdown (${formatPoints(bet)} pts)")
        }
    }
}

// 10) ANDAR BAHAR
@Composable
fun AndarBaharGame(user: UserEntity, actions: CasinoGameActions) {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    var bet by remember { mutableLongStateOf(25L) }
    var pickAndar by remember { mutableStateOf(true) }
    var jokerCard by remember { mutableStateOf<PlayingCard?>(null) }
    var andarLast by remember { mutableStateOf<PlayingCard?>(null) }
    var baharLast by remember { mutableStateOf<PlayingCard?>(null) }
    var dealing by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Choose Andar or Bahar to match the Joker!") }
    var isWin by remember { mutableStateOf<Boolean?>(null) }

    GameStageCard(
        title = "Andar Bahar",
        subtitle = "Which side matches the Joker rank first?",
        badge = "1.95×",
        accent = Color(0xFF9333EA)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF3B0764), Color(0xFF581C87))))
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("JOKER CARD", style = MaterialTheme.typography.labelSmall, color = Color(0xFFE9D5FF))
            CasinoCardView(jokerCard, width = 64.dp, height = 92.dp)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("ANDAR", style = MaterialTheme.typography.labelMedium, color = Color(0xFF86EFAC))
                    Spacer(Modifier.height(6.dp))
                    CasinoCardView(andarLast, width = 64.dp, height = 92.dp)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("BAHAR", style = MaterialTheme.typography.labelMedium, color = Color(0xFFFDE68A))
                    Spacer(Modifier.height(6.dp))
                    CasinoCardView(baharLast, width = 64.dp, height = 92.dp)
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf(true to "ANDAR (1.95×)", false to "BAHAR (1.95×)").forEach { (isAndar, label) ->
                val sel = pickAndar == isAndar
                val col = if (isAndar) Color(0xFF16A34A) else Color(0xFFD97706)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (sel) col else col.copy(alpha = 0.16f),
                    modifier = Modifier
                        .weight(1f)
                        .clickable(enabled = !dealing) { pickAndar = isAndar }
                ) {
                    Box(modifier = Modifier.padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                        Text(label, style = MaterialTheme.typography.labelLarge, color = if (sel) Color.White else col)
                    }
                }
            }
        }

        BetChipBar(bet, user.points, !dealing, { bet = it })
        GameStatusBanner(status, isWin)

        Button(
            onClick = {
                if (dealing) return@Button
                if (user.points < bet) {
                    status = "Insufficient points."
                    isWin = false
                    return@Button
                }
                dealing = true
                isWin = null
                andarLast = null
                baharLast = null
                val joker = CasinoDeck.drawCard()
                jokerCard = joker
                status = "Dealing to match ${joker.rankLabel}..."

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
                        if (sideAndar) andarLast = card else baharLast = card
                        if (card.rank == joker.rank) {
                            winnerIsAndar = sideAndar
                            break
                        }
                        step++
                    }
                    val won = winnerIsAndar == pickAndar
                    val payout = if (won) (bet * 1.95).roundToLong() else 0L
                    val sideName = if (winnerIsAndar) "ANDAR" else "BAHAR"
                    val detail = "Joker ${joker.rankLabel} matched on $sideName"
                    actions.settleInstant("Andar Bahar", bet, payout, detail) { res ->
                        when (res) {
                            is RepoResult.Success -> {
                                isWin = won
                                status = if (won) "🎉 Matched on $sideName! Won ${formatPoints(payout)} pts!" else "Matched on $sideName. Try again!"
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
            },
            enabled = !dealing,
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF9333EA)),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("andar_bahar_deal_button")
        ) {
            Text(if (dealing) "Dealing..." else "Deal Cards (${formatPoints(bet)} pts)")
        }
    }
}

// 11) BLACKJACK 21
@Composable
fun BlackjackGame(user: UserEntity, actions: CasinoGameActions) {
    val haptic = LocalHapticFeedback.current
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
        subtitle = "Beat dealer • Natural 21 pays 2.5×",
        badge = "2.5× BJ",
        accent = Color(0xFF15803D)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF064E3B), Color(0xFF15803D))))
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "DEALER (${if (dealerHand.isEmpty()) 0 else dealerTotal})",
                style = MaterialTheme.typography.labelLarge,
                color = Color(0xFFD1FAE5)
            )
            Row(horizontalArrangement = Arrangement.spacedBy((-14).dp)) {
                if (dealerHand.isEmpty()) {
                    CasinoCardView(null, width = 62.dp, height = 88.dp)
                } else {
                    dealerHand.forEachIndexed { i, c ->
                        CasinoCardView(if (i == 1 && !dealerRevealed) null else c, width = 62.dp, height = 88.dp)
                    }
                }
            }
            Text(
                "YOU ($playerTotal)",
                style = MaterialTheme.typography.labelLarge,
                color = SpinEarnTokens.extras.gold
            )
            Row(horizontalArrangement = Arrangement.spacedBy((-14).dp)) {
                if (playerHand.isEmpty()) {
                    CasinoCardView(null, width = 62.dp, height = 88.dp)
                } else {
                    playerHand.forEach { c ->
                        CasinoCardView(c, width = 62.dp, height = 88.dp)
                    }
                }
            }
        }

        if (!inRound) {
            BetChipBar(bet, user.points, true, { bet = it })
        }
        GameStatusBanner(status, isWin)

        if (!inRound) {
            Button(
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
                            if (CasinoDeck.handValue(playerHand) == 21) {
                                val payout = (activeBet * 2.5).roundToLong()
                                finishRound(payout, "🃏 BLACKJACK! Won ${formatPoints(payout)} pts!", true)
                            } else {
                                status = "Your move: Hit or Stand?"
                            }
                        } else if (res is RepoResult.Error) {
                            status = res.message
                            isWin = false
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF15803D)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("blackjack_deal_button")
            ) {
                Text("Deal Hand (${formatPoints(bet)} pts)")
            }
        } else {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        playerHand.add(CasinoDeck.drawCard())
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
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(50.dp)
                ) { Text("Hit") }
                OutlinedButton(
                    onClick = {
                        dealerRevealed = true
                        while (CasinoDeck.handValue(dealerHand) < 17) {
                            dealerHand.add(CasinoDeck.drawCard())
                        }
                        val pVal = CasinoDeck.handValue(playerHand)
                        val dVal = CasinoDeck.handValue(dealerHand)
                        when {
                            dVal > 21 || pVal > dVal -> finishRound(activeBet * 2, "You beat Dealer ($pVal vs $dVal)! +${formatPoints(activeBet * 2)} pts!", true)
                            pVal == dVal -> finishRound(activeBet, "Push ($pVal vs $dVal). Bet returned!", null)
                            else -> finishRound(0L, "Dealer wins ($dVal vs $pVal).", false)
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(50.dp)
                ) { Text("Stand") }
            }
        }
    }
}

// 12) HI-LO CARDS
@Composable
fun HiLoGame(user: UserEntity, actions: CasinoGameActions) {
    val haptic = LocalHapticFeedback.current
    var bet by remember { mutableLongStateOf(25L) }
    var activeBet by remember { mutableLongStateOf(0L) }
    var currentCard by remember { mutableStateOf<PlayingCard?>(PlayingCard(7, "♠")) }
    var multiplier by remember { mutableDoubleStateOf(1.0) }
    var streak by remember { mutableIntStateOf(0) }
    var inRound by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Start round & guess Higher or Lower!") }
    var isWin by remember { mutableStateOf<Boolean?>(null) }

    fun makeGuess(guessHigh: Boolean) {
        val prev = currentCard ?: return
        val next = CasinoDeck.drawCard()
        currentCard = next
        val correct = if (guessHigh) next.rank >= prev.rank else next.rank <= prev.rank
        if (correct) {
            streak++
            multiplier *= 1.38
            isWin = true
            status = "Nice! ${next.rankLabel}${next.suit} — Streak $streak (${CasinoDeck.formatMult(multiplier)})"
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        } else {
            inRound = false
            isWin = false
            val lostMsg = "Missed! Drew ${next.rankLabel}${next.suit} after ${prev.rankLabel}${prev.suit}."
            actions.creditWin("Hi-Lo Cards", 0L, lostMsg) {
                status = lostMsg
            }
        }
    }

    GameStageCard(
        title = "Hi-Lo Cards",
        subtitle = "Build streaks & cash out anytime",
        badge = if (inRound) CasinoDeck.formatMult(multiplier) else "Streak ×",
        accent = Color(0xFF4F46E5)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Brush.horizontalGradient(listOf(Color(0xFF312E81), Color(0xFF4F46E5))))
                .padding(vertical = 20.dp, horizontal = 18.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            CasinoCardView(currentCard, width = 82.dp, height = 118.dp)
            Column(horizontalAlignment = Alignment.End) {
                Text("STREAK", style = MaterialTheme.typography.labelSmall, color = Color(0xFFC7D2FE))
                Text("$streak", style = MaterialTheme.typography.displaySmall, color = Color.White)
                Text(
                    "Multiplier: ${CasinoDeck.formatMult(multiplier)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = SpinEarnTokens.extras.gold
                )
                if (inRound) {
                    Text(
                        "Cash out: ${formatPoints((activeBet * multiplier).roundToLong())} pts",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF86EFAC)
                    )
                }
            }
        }

        if (!inRound) {
            BetChipBar(bet, user.points, true, { bet = it })
        }
        GameStatusBanner(status, isWin)

        if (!inRound) {
            Button(
                onClick = {
                    actions.startWager("Hi-Lo Cards", bet) { res ->
                        if (res is RepoResult.Success) {
                            activeBet = bet
                            currentCard = CasinoDeck.drawCard()
                            multiplier = 1.0
                            streak = 0
                            inRound = true
                            isWin = null
                            status = "Current card: ${currentCard?.rankLabel}${currentCard?.suit}. Higher or Lower?"
                        } else if (res is RepoResult.Error) {
                            status = res.message
                            isWin = false
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4F46E5)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text("Start Hi-Lo (${formatPoints(bet)} pts)")
            }
        } else {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { makeGuess(true) },
                    colors = ButtonDefaults.buttonColors(containerColor = SpinEarnTokens.extras.success),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) { Text("▲ Higher") }
                Button(
                    onClick = { makeGuess(false) },
                    colors = ButtonDefaults.buttonColors(containerColor = SpinEarnTokens.extras.danger),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) { Text("▼ Lower") }
            }
            if (streak > 0) {
                OutlinedButton(
                    onClick = {
                        val payout = (activeBet * multiplier).roundToLong()
                        inRound = false
                        actions.creditWin("Hi-Lo Cards", payout, "Cashed out at ${CasinoDeck.formatMult(multiplier)}") {
                            isWin = true
                            status = "💰 Cashed out ${formatPoints(payout)} pts!"
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Cash Out ${formatPoints((activeBet * multiplier).roundToLong())} pts")
                }
            }
        }
    }
}
