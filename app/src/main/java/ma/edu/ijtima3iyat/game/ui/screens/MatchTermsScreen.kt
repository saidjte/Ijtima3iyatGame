package ma.edu.ijtima3iyat.game.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ma.edu.ijtima3iyat.game.audio.SoundManager
import ma.edu.ijtima3iyat.game.data.*
import ma.edu.ijtima3iyat.game.ui.*

/**
 * نمط مطابقة المصطلحات: بطاقات ذاكرة - صل كل مصطلح بتعريفه
 * 6 أزواج (مصطلح + تعريف) تُقلب وتُطابق
 */
@Composable
fun MatchTermsScreen(onExit: () -> Unit, onFinished: (matched: Int, attempts: Int, xp: Int, coins: Int) -> Unit) {
    data class Card(val pairId: Int, val text: String, val isTerm: Boolean, val uid: Int)

    // 6 أزواج عشوائية من المصطلحات
    val pairs by remember {
        mutableStateOf(QuestionBank.termPairs.shuffled().take(6))
    }
    val cards by remember {
        mutableStateOf(
            pairs.flatMapIndexed { i, p ->
                listOf(
                    Card(p.id, p.term, isTerm = true, uid = p.id * 2),
                    Card(p.id, p.definition, isTerm = false, uid = p.id * 2 + 1)
                )
            }.shuffled()
        )
    }

    var revealed by remember { mutableStateOf(setOf<Int>()) }      // uids المكشوفة
    var matchedIds by remember { mutableStateOf(setOf<Int>()) }   // pairIds المطابقة
    var firstPick by remember { mutableStateOf<Int?>(null) }      // uid أول بطاقة مختارة
    var attempts by remember { mutableIntStateOf(0) }
    var wrongFlash by remember { mutableStateOf(setOf<Int>()) }
    var confettiTrigger by remember { mutableIntStateOf(0) }
    var finished by remember { mutableStateOf(false) }

    val matched = matchedIds.size

    fun tryPick(card: Card) {
        if (finished) return
        if (card.uid in revealed) return
        if (firstPick == null) {
            firstPick = card.uid
            revealed = revealed + card.uid
            SoundManager.play(SoundManager.Sfx.CLICK)
        } else {
            val firstUid = firstPick!!
            val firstCard = cards.first { it.uid == firstUid }
            revealed = revealed + card.uid
            attempts++
            if (firstCard.pairId == card.pairId && firstCard.isTerm != card.isTerm) {
                // تطابق صحيح
                matchedIds = matchedIds + card.pairId
                firstPick = null
                SoundManager.play(SoundManager.Sfx.CORRECT)
                SoundManager.play(SoundManager.Sfx.COIN)
                confettiTrigger++
                if (matchedIds.size == pairs.size) {
                    finished = true
                }
            } else {
                // خطأ: وميض ثم إخفاء
                SoundManager.play(SoundManager.Sfx.WRONG)
                wrongFlash = setOf(firstUid, card.uid)
                firstPick = null
                // سيُخفى بعد لحظة عبر LaunchedEffect
            }
        }
    }

    LaunchedEffect(wrongFlash, attempts) {
        if (wrongFlash.isNotEmpty()) {
            kotlinx.coroutines.delay(900)
            revealed = revealed - wrongFlash
            wrongFlash = emptySet()
        }
    }

    if (finished) {
        val perfect = attempts <= 8
        LaunchedEffect(Unit) {
            SoundManager.play(if (perfect) SoundManager.Sfx.WIN else SoundManager.Sfx.LEVELUP)
            SoundManager.vibrateVictory()
        }
        val xpGain = 60 + (12 - attempts).coerceAtLeast(0) * 5
        Box(Modifier.fillMaxSize().animatedGameBackground()) {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                ResultBoard(
                    emoji = "🧠",
                    title = "أتقنت المصطلحات!",
                    subtitle = "أكملت ${pairs.size} أزواج في $attempts محاولة",
                    stars = when {
                        attempts <= 8 -> 5
                        attempts <= 10 -> 4
                        attempts <= 12 -> 3
                        else -> 2
                    },
                    stats = listOf(
                        "${pairs.size}" to "أزواج مطابقة",
                        "$attempts" to "محاولات",
                        "$xpGain" to "مكسب الخبرة XP",
                        "${xpGain / 2}" to "عملات مكتسبة"
                    ),
                    success = true,
                    extraContent = {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            if (perfect) "ذاكرة حديدية!" else if (attempts <= 12) "أداء جيد جداً" else "أداء جيد",
                            color = Color(0xFFFFD54F), fontSize = 15.sp, fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    },
                    primaryLabel = "💾 احتسب النتائج والرجوع",
                    onPrimary = {
                        SoundManager.play(SoundManager.Sfx.CLICK)
                        onFinished(pairs.size, attempts, xpGain, xpGain / 2)
                    },
                    shareText = "🧠 مغامرة الاجتماعيات — مطابقة المصطلحات\n" +
                        "طابقت ${pairs.size} أزواجاً من ${pairs.size + attempts} محاولة\n" +
                        (if (perfect) "ذاكرة حديدية! 🔥" else "أداء جيد 👏") +
                        "\nجرّب التطبيق: مغامرة الاجتماعيات — السنة الثالثة إعدادي"
                )
            }
            ConfettiOverlay(trigger = 1)
        }
        return
    }

    Column(Modifier.fillMaxSize().animatedGameBackground().padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("🧠 مطابقة المصطلحات", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Text("صل كل مصطلح بتعريفه الصحيح", color = Color(0xFFB0BEC5), fontSize = 13.sp)
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("✅ $matched/${pairs.size}", color = Color(0xFF81C784), fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(20.dp))
            Text("🔄 $attempts محاولة", color = Color(0xFFFFB74D), fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(12.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(cards, key = { it.uid }) { card ->
                val isRevealed = card.uid in revealed
                val isMatched = card.pairId in matchedIds
                val isWrong = card.uid in wrongFlash
                val bg = when {
                    isMatched -> Color(0xFF2E7D32)
                    isWrong -> Color(0xFFC62828)
                    isRevealed -> if (card.isTerm) Color(0xFF7C4DFF) else Color(0xFF00897B)
                    else -> Color(0xFF3949AB)
                }
                Button(
                    onClick = { tryPick(card) },
                    colors = ButtonDefaults.buttonColors(containerColor = bg),
                    modifier = Modifier.height(110.dp).fillMaxWidth()
                ) {                    Text(
                        card.text,   // المصطلح/التعريف يظهران عند الكشف وتبقيان ظاهرين (تعليمياً: معلومة الجواب لا تختفي)
                        color = Color.White,
                        fontSize = if (!card.isTerm) 11.sp else 14.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        TextButton(onClick = onExit) { Text("⬅ رجوع", color = Color(0xFF9FA8DA)) }
    }
    Box(Modifier.fillMaxSize()) { ConfettiOverlay(trigger = confettiTrigger) }
}
