package ma.edu.ijtima3iyat.game.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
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
 * v2.6: بطاقات المصطلحات معاد تصميمها (TermCard) بنفس هوية بطاقات اللعبة
 */
/** بطاقة ذاكرة واحدة في الشبكة (مصطلح أو تعريف) — v2.6: خارج الدالة ليراها TermCard */
private data class MemoryCard(val pairId: Int, val text: String, val isTerm: Boolean, val uid: Int)

@Composable
fun MatchTermsScreen(onExit: () -> Unit, onFinished: (matched: Int, attempts: Int, xp: Int, coins: Int) -> Unit) {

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
                Triple("🏛", "التاريخ", Component.HISTORY),
                Triple("🌍", "الجغرافيا", Component.GEOGRAPHY),
                Triple("🤝", "المواطنة", Component.CITIZENSHIP),
                Triple("🎲", "الكل (عشوائي)", null as Component?)
            )
            comps.forEach { (emoji, name, c) ->
                // v2.5: بطاقة اختيار المكون = GameCard الموحّدة (نفس نمط بطاقات الأنماط)
                GameCard(
                    emoji = emoji,
                    title = name,
                    desc = "${
                        if (c != null) curriculumTerms.count { it.component == c }
                        else curriculumTerms.size
                    } مصطلحاً — ${if (c != null) "كل دروس $name" else "المكونات الثلاثة معاً"}",
                    gradient = when (c) {
                        Component.HISTORY -> listOf(Color(0xFF7C4DFF), Color(0xFF3949AB))
                        Component.GEOGRAPHY -> listOf(Color(0xFF00BFA5), Color(0xFF00695C))
                        Component.CITIZENSHIP -> listOf(Color(0xFFAB47BC), Color(0xFF6A1B9A))
                        else -> listOf(Color(0xFFFFD54F), Color(0xFFB388FF))
                    },
                    onClick = { SoundManager.play(SoundManager.Sfx.CLICK); comp = c; started = true }
                )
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
                    MemoryCard(p.id, p.term, isTerm = true, uid = p.id * 2),
                    MemoryCard(p.id, p.definition, isTerm = false, uid = p.id * 2 + 1)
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

    fun tryPick(card: MemoryCard) {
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
            columns = GridCells.Adaptive(minSize = 150.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(cards, key = { it.uid }) { card ->
                val isRevealed = card.uid in revealed
                val isMatched = card.pairId in matchedIds
                val isWrong = card.uid in wrongFlash
                // v2.6: بطاقة مصطلح معاد تصميمها — بطاقة حقيقية بدل زر محشور
                TermCard(
                    card = card,
                    isRevealed = isRevealed,
                    isMatched = isMatched,
                    isWrong = isWrong,
                    onPick = { tryPick(card) }
                )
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

// ============ v2.6: بطاقة المصطلح المعاد تصميمها ============
/**
 * بطاقة ذاكرة في نمط المطابقة — نفس هوية بطاقات اللعبة بدل زر محشور:
 * - Card بزوايا 18dp وتدرّج حسب الحالة داخل البطاقة
 * - الغطاء: خلفية داكنة موحّدة + 🔍 كبير مركزي + شريط «اضغط للكشف»
 * - المكشوف: شارة نوع صغيرة (📐 مصطلح / 💡 تعريف) + النص واضح متوسّط المحاذاة
 * - المطابَقة: أخضر هادئ + ✓؛ الخطأ: أحمر وميض + اهتزاز بصري خفيف
 * - ارتفاع ديناميكي بحد أدنى 128dp فلا قصّ للتعريفات الطويلة (maxLines=5)
 */
@Composable
private fun TermCard(
    card: MemoryCard,          // صنف بطاقة الذاكرة المحلي داخل MatchTermsScreen
    isRevealed: Boolean,
    isMatched: Boolean,
    isWrong: Boolean,
    onPick: () -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    val (bg, borderColor) = when {
        isMatched -> Color(0xFF2E7D32).copy(alpha = 0.35f) to Color(0xFF66BB6A)
        isWrong -> Color(0xFFC62828).copy(alpha = 0.35f) to Color(0xFFEF5350)
        isRevealed -> (if (card.isTerm) Color(0xFF3949AB).copy(alpha = 0.85f)
                       else Color(0xFF00897B).copy(alpha = 0.85f)) to
                      (if (card.isTerm) Color(0xFF9FA8DA) else Color(0xFF80CBC4))
        else -> Color(0xFF1C2640) to Color(0xFF3A4A6B)     // الغطاء
    }
    Card(
        onClick = { if (!isMatched) onPick() },
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp, pressedElevation = 1.dp),
        border = androidx.compose.foundation.BorderStroke(
            if (isMatched || isWrong) 2.5.dp else 1.5.dp, borderColor
        ),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 128.dp)
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        if (isMatched || isWrong || isRevealed)
                            listOf(bg, Color(0xFF0B0F1A))
                        else listOf(Color(0xFF26304E), Color(0xFF161D33))   // الغطاء داكن
                    )
                )
                .padding(12.dp)
                .heightIn(min = 128.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (isMatched) {
                // مطابَق: علامة إنجاز + النص خافتاً (البطاقة تبقى في مكانها)
                Text("✓", color = Color(0xFF66BB6A), fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.height(4.dp))
                Text(
                    card.text, color = Color(0xFFB0BEC5), fontSize = 12.sp,
                    textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis
                )
            } else if (isRevealed) {
                // مكشوف: شارة نوع + النص واضح
                Text(
                    if (card.isTerm) "📐 مصطلح" else "💡 تعريف",
                    color = Color(0xFFFFD54F), fontSize = 10.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .background(Color.Black.copy(alpha = 0.30f), RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    card.text, color = Color.White, fontSize = 13.sp,
                    fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                    lineHeight = 19.sp, maxLines = 5, overflow = TextOverflow.Ellipsis
                )
            } else {
                // الغطاء: رمز بحث كبير + تلميح
                Text("🔍", fontSize = 30.sp)
                Spacer(Modifier.height(6.dp))
                Text(
                    "اضغط للكشف",
                    color = Color(0xFF9FA8DA), fontSize = 10.5.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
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
