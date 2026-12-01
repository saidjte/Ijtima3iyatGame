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
 * نمط مطابقة المصطلحات v2.3 — تغطية كل مصطلحات المقرر دون استثناء:
 * 1) المصدر الموحد: مصطلحات ReviewBank لكل دروس المقرر + ما انفرد به بنك الأزواج — بلا تكرار
 *    (توحيد «ال» التعريف عند المقارنة كي لا يتكرر المصطلح نفسه بصيغتين)
 * 2) المراحل ديناميكية: خلط واحد ثم تقسيم لمراحل من 8 أزواج — يستمر النمط حتى تغطية
 *    كل مصطلحات المكون (أو كل المكونات معاً بخيار «الكل»)
 * 3) بطاقة «تعلمتُ» بعد كل تطابق صحيح (تعلم نشط) + مؤشر تقدم التغطية
 */
@Composable
fun MatchTermsScreen(onExit: () -> Unit, onFinished: (matched: Int, attempts: Int, xp: Int, coins: Int) -> Unit) {
    data class Card(val pairId: Int, val text: String, val isTerm: Boolean, val uid: Int)

    // ===== اختيار المكون =====
    var started by remember { mutableStateOf(false) }
    var comp by remember { mutableStateOf<Component?>(null) }   // null = كل المكونات

    if (!started) {
        // شاشة اختيار المكون
        Column(
            Modifier.fillMaxSize().animatedGameBackground().verticalScroll(rememberScrollState()).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("🧠 مطابقة المصطلحات", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Text("تغطية كل مصطلحات المقرر (${curriculumTerms.size} مصطلحاً) دون استثناء", color = Color(0xFFD7DEE8), fontSize = 13.sp, textAlign = TextAlign.Center)
            Spacer(Modifier.height(18.dp))
            val comps = listOf(
                Triple("🏛 التاريخ", "${curriculumTerms.count { it.component == Component.HISTORY }} مصطلحاً — كل دروس التاريخ", Component.HISTORY),
                Triple("🌍 الجغرافيا", "${curriculumTerms.count { it.component == Component.GEOGRAPHY }} مصطلحاً — كل دروس الجغرافيا", Component.GEOGRAPHY),
                Triple("🤝 المواطنة", "${curriculumTerms.count { it.component == Component.CITIZENSHIP }} مصطلحاً — كل دروس المواطنة", Component.CITIZENSHIP),
                Triple("🎲 الكل (عشوائي)", "${curriculumTerms.size} مصطلحاً — المكونات الثلاثة معاً", null)
            )
            comps.forEach { (title, desc, c) ->
                Button(
                    onClick = { SoundManager.play(SoundManager.Sfx.CLICK); comp = c; started = true },
                    colors = ButtonDefaults.buttonColors(
                        if (c != null) Color(0xFF26304E) else Color(0xFF3E2C50)
                    ),
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp).height(64.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(title, color = Color(0xFFFFD54F), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text(desc, color = Color(0xFFD7DEE8), fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            TextButton(onClick = onExit) { Text("⬅ رجوع", color = Color(0xFF9FA8DA)) }
        }
        return
    }

    // ===== حالة اللعب =====
    // v2.3: المصدر الموحد لمصطلحات المقرر كاملة — ثم مراحل ديناميكية حتى التغطية الكاملة
    val compSel = comp   // قيمة محلية لصياغة ذكية آمنة (comp خاصية مفوضة)
    val pool by remember(compSel) {
        mutableStateOf(
            if (compSel != null) curriculumTerms.filter { it.component == compSel } else curriculumTerms
        )
    }
    val stageSize = 8
    val stages by remember(pool) {
        mutableStateOf(pool.shuffled().chunked(stageSize))
    }

    var stage by remember { mutableIntStateOf(0) }              // 0..stages.lastIndex
    var totalMatched by remember { mutableIntStateOf(0) }       // إجمالي عبر المراحل
    var totalAttempts by remember { mutableIntStateOf(0) }
    var finished by remember { mutableStateOf(false) }
    var learnedTerm by remember { mutableStateOf<ReviewTerm?>(null) }  // بطاقة تعلمتُ
    var confettiTrigger by remember { mutableIntStateOf(0) }

    // أزواج المرحلة الحالية
    val pairs = stages[stage.coerceIn(0, stages.lastIndex)]
    val cards by remember(pairs) {
        mutableStateOf(
            pairs.flatMapIndexed { _, p ->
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
                // بطاقة تعلمتُ: تعريف المصطلح المطابق
                val pair = pairs.first { it.id == card.pairId }
                learnedTerm = ReviewTerm(pair.term, pair.definition)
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

    // ===== النتيجة النهائية (بعد آخر مرحلة = تغطية كل المصطلحات) =====
    if (finished) {
        val perfect = totalAttempts <= totalMatched + 3
        LaunchedEffect(Unit) {
            SoundManager.play(if (perfect) SoundManager.Sfx.WIN else SoundManager.Sfx.LEVELUP)
            SoundManager.vibrateVictory()
        }
        val xpGain = 60 + totalMatched * 2 + (24 - totalAttempts).coerceAtLeast(0)
        Box(Modifier.fillMaxSize().animatedGameBackground()) {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                ResultBoard(
                    emoji = "🧠",
                    title = "غطيت كل مصطلحات ${if (compSel != null) compLabel(compSel) else "المقرر"}!",
                    subtitle = "$totalMatched مصطلحاً من أصل ${pool.size} في $totalAttempts محاولة عبر ${stages.size} مراحل",
                    stars = when {
                        totalAttempts <= totalMatched + 3 -> 5
                        totalAttempts <= totalMatched + 7 -> 4
                        totalAttempts <= totalMatched + 12 -> 3
                        else -> 2
                    },
                    stats = listOf(
                        "$totalMatched/${pool.size}" to "مصطلحات مغطاة",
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
                        "غطيت $totalMatched/${pool.size} مصطلحاً ${if (compSel != null) "في ${compLabel(compSel)}" else "من المقرر"} 🎯\n" +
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
            Text(if (compSel != null) compLabel(compSel) else "كل المكونات", color = Color(0xFFFFD54F), fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        // v2.3: شريط تقدم التغطية الكلية + رقم المرحلة
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
            Text("المرحلة ${stage + 1}/${stages.size}", color = Color(0xFF81C784), fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            Text("التغطية: $totalMatched/${pool.size}", color = Color(0xFFFFB74D), fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        LinearProgressIndicator(
            progress = { if (pool.isNotEmpty()) totalMatched.toFloat() / pool.size else 0f },
            color = Color(0xFF00BFA5),
            trackColor = Color(0xFF26304E),
            modifier = Modifier.fillMaxWidth().height(7.dp)
        )
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("✅ $matched/${pairs.size}", color = Color(0xFF81C784), fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(16.dp))
            Text("🔄 $attempts", color = Color(0xFFFFB74D), fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(16.dp))
            Text("📦 $totalMatched مغطى", color = Color(0xFF9FA8DA), fontSize = 12.sp)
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

        // ===== زر الانتقال للمرحلة الموالية (حتى تغطية كل المصطلحات) =====
        if (stagePassed && stage < stages.lastIndex) {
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
                val remaining = pool.size - (totalMatched)
                Text("➡ المرحلة الموالية (بقي $remaining مصطلحاً)", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
        } else if (stagePassed && stage == stages.lastIndex) {
            Spacer(Modifier.height(8.dp))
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

/** تطبيع اسم المصطلح للمقارنة: إزالة الفراغات و«ال» التعريف كي لا يتكرر المصطلح بصيغتين */
private fun normalizeTerm(s: String): String {
    var t = s.trim()
    if (t.startsWith("ال") && t.length > 4) t = t.removePrefix("ال")
    return t
}

/**
 * v2.3 — المصدر الموحد لكل مصطلحات المقرر دون استثناء ولا تكرار:
 * 1) مصطلحات ReviewBank لكل دروس المقرر (المصدر المرجعي للدروس).
 * 2) ما انفرد به بنك الأزواج QuestionBank.termPairs.
 * يُبنى مرة واحدة (lazy) ويستعمل في نمط المطابقة وعرض العدد بالرئيسية.
 */
val curriculumTerms: List<TermPair> by lazy {
    val seen = HashSet<String>()
    buildList {
        var nextId = 9001
        // 1) مصطلحات الدروس من المصدر الموحد
        ReviewBank.lessons.forEach { ls ->
            ls.terms.forEach { t ->
                val name = t.name.trim()
                if (name.isNotEmpty() && seen.add(normalizeTerm(name))) {
                    add(TermPair(nextId++, ls.component, name, t.definition.trim()))
                }
            }
        }
        // 2) ما انفرد به بنك الأزواج (بعد توحيد أسماء المتشابهة)
        QuestionBank.termPairs.forEach { p ->
            if (seen.add(normalizeTerm(p.term))) {
                add(TermPair(nextId++, p.component, p.term, p.definition))
            }
        }
    }
}
