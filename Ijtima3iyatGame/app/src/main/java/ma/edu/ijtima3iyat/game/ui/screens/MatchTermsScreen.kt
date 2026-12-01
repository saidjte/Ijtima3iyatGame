package ma.edu.ijtima3iyat.game.ui.screens

import androidx.compose.foundation.background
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
import kotlinx.coroutines.delay
import ma.edu.ijtima3iyat.game.audio.SoundManager
import ma.edu.ijtima3iyat.game.data.*
import ma.edu.ijtima3iyat.game.data.ReviewTerm
import ma.edu.ijtima3iyat.game.ui.*

/**
 * نمط مطابقة المصطلحات v1.7 — تطوير شامل لقيمة تعليمية أكبر:
 * 1) ثلاث مراحل تقدمية: 4 أزواج → 6 أزواج → 8 أزواج
 * 2) بعد كل تطابق صحيح تظهر بطاقة «تعلمتُ» بتعريف المصطلح (تعلّم نشط لا مجرد لعب)
 * 3) اختيار المكون (تاريخ/جغرافيا/مواطنة) لمصطلحات مركزة
 * 4) مؤقت اختياري للتحدي + شريط تقدم المرحلة
 */
@Composable
fun MatchTermsScreen(onExit: () -> Unit, onFinished: (matched: Int, attempts: Int, xp: Int, coins: Int) -> Unit) {
    data class Card(val pairId: Int, val text: String, val isTerm: Boolean, val uid: Int)

    // ===== اختيار المكون =====
    var chosenComp by remember { mutableStateOf<Component?>(null) }

    if (chosenComp == null) {
        // شاشة اختيار المكون
        Column(
            Modifier.fillMaxSize().animatedGameBackground().verticalScroll(rememberScrollState()).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("🧠 مطابقة المصطلحات", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Text("اختر مكون الدروس لمصطلحاته", color = Color(0xFFD7DEE8), fontSize = 13.sp)
            Spacer(Modifier.height(18.dp))
            val comps = listOf(
                Triple("🏛 التاريخ", "مصطلحات من دروس التاريخ", Component.HISTORY),
                Triple("🌍 الجغرافيا", "مصطلحات من دروس الجغرافيا", Component.GEOGRAPHY),
                Triple("🤝 المواطنة", "مصطلحات من دروس المواطنة", Component.CITIZENSHIP)
            )
            comps.forEach { (title, desc, comp) ->
                Button(
                    onClick = { SoundManager.play(SoundManager.Sfx.CLICK); chosenComp = comp },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF26304E)),
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp).height(64.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(title, color = Color(0xFFFFD54F), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text(desc, color = Color(0xFFD7DEE8), fontSize = 11.sp)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            TextButton(onClick = onExit) { Text("⬅ رجوع", color = Color(0xFF9FA8DA)) }
        }
        return
    }

    // ===== حالة اللعب =====
    val comp = chosenComp!!
    // مصادر المصطلحات: أزواج بنك الأسئلة لمصطلحات المكون + مصطلحات ReviewBank معرفة
    val compPairs by remember(comp) {
        mutableStateOf(QuestionBank.termPairs.filter { pairMatchesComponent(it, comp) })
    }

    // المراحل: 4 ثم 6 ثم 8 أزواج
    val stageSizes = listOf(4, 6, 8)
    var stage by remember { mutableIntStateOf(0) }              // 0..2
    var totalMatched by remember { mutableIntStateOf(0) }       // إجمالي عبر المراحل
    var totalAttempts by remember { mutableIntStateOf(0) }
    var finished by remember { mutableStateOf(false) }
    var learnedTerm by remember { mutableStateOf<ReviewTerm?>(null) }  // بطاقة تعلمتُ
    var confettiTrigger by remember { mutableIntStateOf(0) }

    // أزواج المرحلة الحالية
    val pairs by remember(stage, comp) {
        val source = compPairs.ifEmpty { QuestionBank.termPairs }
        mutableStateOf(source.shuffled().take(stageSizes[stage.coerceIn(0, 2)]))
    }
    val cards by remember(pairs) {
        mutableStateOf(
            pairs.flatMapIndexed { i, p ->
                listOf(
                    Card(p.id, p.term, isTerm = true, uid = p.id * 2),
                    Card(p.id, p.definition, isTerm = false, uid = p.id * 2 + 1)
                )
            }.shuffled()
        )
    }

    var revealed by remember(pairs) { mutableStateOf(setOf<Int>()) }
    var matchedIds by remember(pairs) { mutableStateOf(setOf<Int>()) }
    var firstPick by remember(pairs) { mutableStateOf<Int?>(null) }
    var attempts by remember(pairs) { mutableIntStateOf(0) }
    var wrongFlash by remember(pairs) { mutableStateOf(setOf<Int>()) }
    var stagePassed by remember(pairs) { mutableStateOf(false) }

    val matched = matchedIds.size

    fun tryPick(card: Card) {
        if (finished || stagePassed) return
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
            totalAttempts++
            if (firstCard.pairId == card.pairId && firstCard.isTerm != card.isTerm) {
                matchedIds = matchedIds + card.pairId
                totalMatched++
                firstPick = null
                SoundManager.play(SoundManager.Sfx.CORRECT)
                SoundManager.play(SoundManager.Sfx.COIN)
                confettiTrigger++
                // بطاقة تعلمتُ: ابحث عن تعريف ReviewBank للمصطلح
                val term = pairs.first { it.id == card.pairId }.term
                learnedTerm = ReviewTerm(
                    term,
                    pairs.first { it.id == card.pairId }.definition
                )
                if (matchedIds.size == pairs.size) {
                    stagePassed = true
                }
            } else {
                SoundManager.play(SoundManager.Sfx.WRONG)
                wrongFlash = setOf(firstUid, card.uid)
                firstPick = null
            }
        }
    }

    LaunchedEffect(wrongFlash, attempts) {
        if (wrongFlash.isNotEmpty()) {
            delay(900)
            revealed = revealed - wrongFlash
            wrongFlash = emptySet()
        }
    }

    // بطاقة «تعلمتُ» تظهر مؤقتاً بعد كل تطابق
    LaunchedEffect(learnedTerm) {
        if (learnedTerm != null) {
            delay(2600)
            learnedTerm = null
        }
    }

    // ===== النتيجة النهائية (بعد المرحلة الثالثة) =====
    if (finished) {
        val perfect = totalAttempts <= totalMatched + 3
        LaunchedEffect(Unit) {
            SoundManager.play(if (perfect) SoundManager.Sfx.WIN else SoundManager.Sfx.LEVELUP)
            SoundManager.vibrateVictory()
        }
        val xpGain = 80 + (24 - totalAttempts).coerceAtLeast(0) * 6
        Box(Modifier.fillMaxSize().animatedGameBackground()) {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                ResultBoard(
                    emoji = "🧠",
                    title = "أتقنت مصطلحات ${compLabel(comp)}!",
                    subtitle = "أكملت 3 مراحل و $totalMatched زوجاً في $totalAttempts محاولة",
                    stars = when {
                        totalAttempts <= totalMatched + 3 -> 5
                        totalAttempts <= totalMatched + 7 -> 4
                        totalAttempts <= totalMatched + 12 -> 3
                        else -> 2
                    },
                    stats = listOf(
                        "$totalMatched" to "أزواج مطابقة",
                        "$totalAttempts" to "محاولات",
                        "$xpGain" to "مكسب الخبرة XP",
                        "${xpGain / 2}" to "عملات مكتسبة"
                    ),
                    success = true,
                    extraContent = {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            if (perfect) "ذاكرة حديدية! 🔥" else "أداء قوي 👏",
                            color = Color(0xFFFFD54F), fontSize = 15.sp, fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    },
                    primaryLabel = "💾 احتسب النتائج والرجوع",
                    onPrimary = {
                        SoundManager.play(SoundManager.Sfx.CLICK)
                        onFinished(totalMatched, totalAttempts, xpGain, xpGain / 2)
                    },
                    shareText = "🧠 مغامرة الاجتماعيات — مطابقة المصطلحات\n" +
                        "أتقنت $totalMatched مصطلحاً في ${compLabel(comp)} عبر 3 مراحل 🎯\n" +
                        (if (perfect) "ذاكرة حديدية! 🔥" else "أداء قوي 👏") +
                        "\nجرّب التطبيق: مغامرة الاجتماعيات — السنة الثالثة إعدادي"
                )
            }
            ConfettiOverlay(trigger = 1)
        }
        return
    }

    // ===== شاشة اللعب =====
    Column(Modifier.fillMaxSize().animatedGameBackground().padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text("🧠 مطابقة المصطلحات", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            Text(compLabel(comp), color = Color(0xFFFFD54F), fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        // شريط المراحل الثلاث
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            (0..2).forEach { i ->
                val active = i == stage
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .width(74.dp).height(22.dp)
                        .background(
                            if (i < stage) Color(0xFF2E7D32)
                            else if (active) Color(0xFFFFB300)
                            else Color(0xFF3949AB).copy(alpha = 0.5f),
                            androidx.compose.foundation.shape.RoundedCornerShape(6.dp)
                        )
                ) {
                    Text(
                        if (i < stage) "✓" else "مرحلة ${i + 1}",
                        color = if (i < stage || active) Color(0xFF0D1117) else Color(0xFFB0BEC5),
                        fontSize = 11.sp, fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("✅ $matched/${pairs.size}", color = Color(0xFF81C784), fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(16.dp))
            Text("🔄 $attempts", color = Color(0xFFFFB74D), fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(16.dp))
            Text("📦 $totalMatched إجمالي", color = Color(0xFF9FA8DA), fontSize = 12.sp)
        }
        Spacer(Modifier.height(8.dp))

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
                ) {
                    Text(
                        card.text,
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

        // ===== بطاقة «تعلمتُ» التعليمية بعد كل تطابق =====
        if (learnedTerm != null) {
            Spacer(Modifier.height(6.dp))
            Card(
                shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF8E1)),
                border = androidx.compose.foundation.BorderStroke(2.dp, Color(0xFFFFB300)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("🎓 تعلمتُ", color = Color(0xFFB8860B), fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                    Spacer(Modifier.height(3.dp))
                    Text(learnedTerm!!.name, color = Color(0xFF0D1117), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Text(learnedTerm!!.definition, color = Color(0xFF37474F), fontSize = 11.sp, textAlign = TextAlign.Center, lineHeight = 16.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        // ===== زر الانتقال للمرحلة الموالية =====
        if (stagePassed && stage < 2) {
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = {
                    SoundManager.play(SoundManager.Sfx.LEVELUP)
                    stage++
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00897B)),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text("➡ المرحلة الموالية (${stageSizes[stage + 1]} أزواج)", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
        } else if (stagePassed && stage == 2) {
            Spacer(Modifier.height(8.dp))
            LaunchedEffect(Unit) { delay(1200) }
            Button(
                onClick = { finished = true },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32)),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text("🏆 إظهار النتيجة النهائية", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(Modifier.height(6.dp))
        TextButton(onClick = onExit) { Text("⬅ رجوع", color = Color(0xFF9FA8DA), fontSize = 12.sp) }
    }
    Box(Modifier.fillMaxSize()) { ConfettiOverlay(trigger = confettiTrigger) }
}

/** تسمية المكون */
private fun compLabel(c: Component): String = when (c) {
    Component.HISTORY -> "التاريخ"
    Component.GEOGRAPHY -> "الجغرافيا"
    else -> "المواطنة"
}

/** مطابقة زوج المصطلح للمكون — الحقل component في TermPair مباشرة */
private fun pairMatchesComponent(pair: TermPair, comp: Component): Boolean =
    pair.component == comp
