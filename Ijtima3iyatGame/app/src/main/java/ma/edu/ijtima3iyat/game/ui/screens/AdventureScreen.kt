package ma.edu.ijtima3iyat.game.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import ma.edu.ijtima3iyat.game.audio.SoundManager
import ma.edu.ijtima3iyat.game.data.*
import ma.edu.ijtima3iyat.game.ui.*

/**
 * نمط المغامرة v1.5 — هيكلة جديدة:
 * 35 مرحلة (كل مرحلة = درس) × 3 مستويات لكل مرحلة، كل مستوى 10 أسئلة.
 * أنواع الأسئلة داخل المستوى: QCM + صح/خطأ + إكمال الفراغ + سحب وإفلات (ترتيب/تصنيف).
 */

const val LEVELS_PER_STAGE = 6
const val QUESTIONS_PER_LEVEL = 10

/** مستوى مطلق (1..210) حسب المرحلة والمستوى */
fun levelIndex(stage: Int, level: Int): Int = (stage - 1) * LEVELS_PER_STAGE + level
fun totalLevels(): Int = QuestionBank.lessons.size * LEVELS_PER_STAGE

/** اسم وصفي لكل مستوى (1..6) — يظهر في بطاقة المستوى */
fun levelTitle(lv: Int): String = when (lv) {
    1 -> "المستوى 1 — تشخيص: QCM وصح/خطأ"
    2 -> "المستوى 2 — تعميق: + إكمال الفراغ"
    3 -> "المستوى 3 — ترتيب زمني بالسحب"
    4 -> "المستوى 4 — تصنيف بالسحب والإفلات"
    5 -> "المستوى 5 — تحدي شامل"
    else -> "المستوى 6 — إتقان كامل"
}

/** غلاف لسؤال قابل للتعديل (تتبع الجواب) */
class QuizItem(val question: Question) {
    var answeredCorrectly: Boolean = false
}

@Composable
fun AdventureScreen(
    player: PlayerState,
    onExit: () -> Unit,
    onFinishedStage: (stage: Int, xpGained: Int, coinsGained: Int, bestStreak: Int) -> Unit
) {
    var phase by remember { mutableStateOf("map") }        // map | levels | play | result
    var currentStage by remember(player.adventureStage) { mutableIntStateOf(player.adventureStage.coerceIn(1, QuestionBank.lessons.size)) }
    var quiz by remember { mutableStateOf(listOf<QuizItem>()) }
    var fillTasks by remember { mutableStateOf(listOf<FillBlank>()) }
    var orderTasks by remember { mutableStateOf(listOf<OrderItem>()) }
    var sortTasks by remember { mutableStateOf(listOf<SortItem>()) }
    var qIndex by remember { mutableIntStateOf(0) }
    var hearts by remember { mutableIntStateOf(3) }
    var score by remember { mutableIntStateOf(0) }
    var selected by remember { mutableStateOf(-1) }
    var confettiTrigger by remember { mutableIntStateOf(0) }
    var timeLeft by remember { mutableIntStateOf(30) }
    var shakeFlag by remember { mutableStateOf(false) }
    var bestStreak by remember { mutableIntStateOf(0) }
    var runStreak by remember { mutableIntStateOf(0) }
    var playingStage by remember { mutableIntStateOf(1) }
    var playingLevel by remember { mutableIntStateOf(1) }
    // حالة إجابة الأسئلة التفاعلية (فراغ/ترتيب/تصنيف): معرّف العنصر المجاب
    var answeredFill by remember { mutableStateOf(-1) }
    var answeredOrder by remember { mutableStateOf(-1) }
    var answeredSort by remember { mutableStateOf(-1) }

    val lesson = QuestionBank.lessons.getOrNull(currentStage - 1)

    /** تجهيز أسئلة المستوى: مزج الأنواع حسب درجة المستوى */
    fun startLevel(stage: Int, level: Int) {
        val stLesson = QuestionBank.lessons[stage - 1]
        playingStage = stage
        playingLevel = level
        // مصدر الأسئلة: درس المرحلة أولاً ثم المكون كله لضمان 10 أسئلة
        val mcqPool = QuestionBank.allQuestions.filter {
            it.component == stLesson.component &&
            (it.lessonName.contains(stLesson.title.substringBefore(':'), ignoreCase = true) || it.lessonName == stLesson.title)
        }.ifEmpty { QuestionBank.allQuestions.filter { it.component == stLesson.component } }
        // صح/خطأ من نفس المكون
        val tfPool = mcqPool.filter { it.type == QuestionType.TRUE_FALSE }
        val mcqOnly = mcqPool.filter { it.type == QuestionType.MCQ }.withShuffledChoices()
        // v1.6: توزيع الأنواع عبر 6 مستويات — QCM/صح-خطأ دائماً، والأنواع التفاعلية تتزايد
        val nFill = when (level) { 1 -> 0; 2 -> 2; 3 -> 0; 4 -> 1; 5 -> 2; else -> 1 }
        val nOrder = when (level) { 1 -> 0; 2 -> 0; 3 -> 1; 4 -> 0; 5 -> 1; else -> 1 }
        val nSort = when (level) { 1 -> 0; 2 -> 0; 3 -> 0; 4 -> 1; 5 -> 0; else -> 1 }
        val chosenMcq = mcqOnly.shuffled().take(QUESTIONS_PER_LEVEL - nFill - nOrder - nSort - 2)
        val chosenTf = tfPool.shuffled().take(2)
        quiz = (chosenMcq + chosenTf).shuffled().map { QuizItem(it) }
        qIndex = 0; hearts = 3; score = 0; runStreak = 0; bestStreak = 0
        selected = -1; shakeFlag = false
        answeredFill = -1; answeredOrder = -1; answeredSort = -1
        // أسئلة الفراغ والسحب والإفلات من نفس المكون
        val comp = stLesson.component
        fillTasks = QuestionBankExtra.fillBlanks.filter { it.component == comp }.shuffled().take(nFill)
        orderTasks = QuestionBankExtra.orderItems.filter { it.component == comp }.shuffled().take(nOrder)
        sortTasks = QuestionBankExtra.sortItems.filter { it.component == comp }.shuffled().take(nSort)
        phase = "play"
    }

    /** إجابة سؤال تفاعلي (فراغ/ترتيب/تصنيف): احتساب النقاط والقلوب */
    fun answerInteractive(correct: Boolean, xp: Int) {
        if (correct) {
            score += xp
            runStreak++
            bestStreak = maxOf(bestStreak, runStreak)
            SoundManager.play(SoundManager.Sfx.CORRECT)
            confettiTrigger++
        } else {
            hearts--
            runStreak = 0
            shakeFlag = true
            SoundManager.play(SoundManager.Sfx.WRONG)
            SoundManager.vibrate(60)
        }
    }

    // ============ مشهد الخريطة: اختيار المرحلة ============
    if (phase == "map") {
        Column(
            Modifier.fillMaxSize().animatedGameBackground().verticalScroll(rememberScrollState()).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("🗺️ خريطة المغامرة", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Text(
                "35 مرحلة × 6 مستويات — كل مستوى 10 أسئلة\nإتمام أي مستوى يفتح الذي يليه",
                color = Color(0xFFD7DEE8), fontSize = 13.sp, textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(16.dp))
            LazyVerticalGrid(
                columns = GridCells.Fixed(5),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth().height(540.dp)
            ) {
                items(QuestionBank.lessons) { ls ->
                    val clearedAll = levelIndex(ls.id, LEVELS_PER_STAGE) < player.adventureLevel
                    val anyUnlocked = ls.id <= player.adventureStage
                    val isChosen = ls.id == currentStage
                    StageBadge(
                        stage = ls.id,
                        unlocked = anyUnlocked,
                        cleared = clearedAll,
                        modifier = Modifier
                            .pulse(minScale = 1f, maxScale = if (isChosen) 1.12f else 1f, period = if (isChosen) 900 else 6000)
                            .border(
                                width = if (isChosen) 3.dp else 0.dp,
                                color = if (isChosen) Color(0xFFFFD54F) else Color.Transparent,
                                shape = RoundedCornerShape(8.dp)
                            ),
                        onClick = if (anyUnlocked) {
                            {
                                SoundManager.play(SoundManager.Sfx.CLICK)
                                currentStage = ls.id
                            }
                        } else null
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            // زر واحد يحمل اسم المرحلة المختارة (v1.5: الدمج — لا بطاقة معلومات منفصلة)
            val chosenLesson = QuestionBank.lessons.getOrNull(currentStage.coerceIn(1, QuestionBank.lessons.size) - 1)
            if (chosenLesson != null) {
                val statusLabel = when {
                    levelIndex(chosenLesson.id, LEVELS_PER_STAGE) < player.adventureLevel ->
                        "منجزة ✓ — أعد أي مستوى للمراجعة"
                    levelIndex(chosenLesson.id, 1) <= player.adventureLevel -> "أكملت بعض مستوياتها"
                    else -> "متاحة الآن ▶"
                }
                // v1.7: بطاقة كريمية فاتحة بارزة على الخلفية الداكنة — تباين جذري
                Button(
                    onClick = {
                        SoundManager.play(SoundManager.Sfx.START)
                        phase = "levels"
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (levelIndex(chosenLesson.id, LEVELS_PER_STAGE) < player.adventureLevel) Color(0xFFE8F5E9) else Color(0xFFFFF8E1)
                    ),
                    border = androidx.compose.foundation.BorderStroke(2.5.dp, Color(0xFFFFB300)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(72.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            "▶ المرحلة ${chosenLesson.id}: ${chosenLesson.title}",
                            fontSize = 15.5.sp, fontWeight = FontWeight.ExtraBold, maxLines = 2,
                            color = Color(0xFF0D1117), textAlign = TextAlign.Center
                        )
                        Text(statusLabel, fontSize = 10.5.sp, color = Color(0xFF37474F))
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
            TextButton(onClick = onExit) { Text("⬅ رجوع", color = Color(0xFF9FA8DA)) }
        }
        return
    }

    // ============ مشهد المستويات داخل المرحلة ============
    if (phase == "levels") {
        val st = currentStage.coerceIn(1, QuestionBank.lessons.size)
        val stLesson = QuestionBank.lessons[st - 1]
        Column(
            Modifier.fillMaxSize().animatedGameBackground().verticalScroll(rememberScrollState()).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("🗺️ المرحلة $st: ${stLesson.title}", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Text("${stLesson.component.label} — 6 مستويات × 10 أسئلة", color = Color(0xFFD7DEE8), fontSize = 13.sp, textAlign = TextAlign.Center)
            Spacer(Modifier.height(16.dp))

            (1..LEVELS_PER_STAGE).forEach { lv ->
                val unlocked = levelIndex(st, lv) <= player.adventureLevel
                val cleared = levelIndex(st, lv) < player.adventureLevel
                LevelTile(
                    level = lv,
                    title = levelTitle(lv),
                    unlocked = unlocked,
                    cleared = cleared,
                    onClick = if (unlocked) { { startLevel(st, lv) } } else null
                )
                Spacer(Modifier.height(8.dp))
            }

            Spacer(Modifier.height(6.dp))
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1C2640)), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text("📘 ملخص الدرس", color = Color(0xFFFFD54F), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Spacer(Modifier.height(4.dp))
                    Text(stLesson.summary, color = Color.White, fontSize = 12.sp, lineHeight = 19.sp)
                    Spacer(Modifier.height(6.dp))
                    Text("🔑 ${stLesson.keyTerms.joinToString(" • ")}", color = Color(0xFFFFD54F), fontSize = 11.sp)
                }
            }
            Spacer(Modifier.height(10.dp))
            TextButton(onClick = { SoundManager.play(SoundManager.Sfx.WHOOSH); phase = "map" }) {
                Text("⬅ رجوع للخريطة", color = Color(0xFF9FA8DA))
            }
        }
        return
    }

    // ============ مشهد النتيجة ============
    if (phase == "result") {
        val passed = hearts > 0
        val xpGain = score
        val coinsGain = score / 2
        val answeredTotal = quiz.size
        LaunchedEffect(Unit) {
            if (passed) {
                SoundManager.play(SoundManager.Sfx.WIN)
                SoundManager.vibrateVictory()
                onFinishedStage(playingStage, xpGain, coinsGain, bestStreak)
            } else {
                SoundManager.play(SoundManager.Sfx.LOSE)
                SoundManager.vibrate(120)
            }
        }
        Box(Modifier.fillMaxSize().animatedGameBackground()) {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                val stLesson = QuestionBank.lessons.getOrNull(playingStage - 1)
                ResultBoard(
                    emoji = if (passed) "🎉" else "💪",
                    title = if (passed) "أنجزت المستوى $playingLevel من المرحلة $playingStage" else "استنفدت القلوب",
                    subtitle = stLesson?.title ?: "",
                    stars = if (passed && answeredTotal > 0) ((quiz.count { it.answeredCorrectly } + fillTasks.size + orderTasks.size + sortTasks.size) * 5 / (answeredTotal + fillTasks.size + orderTasks.size + sortTasks.size)).coerceIn(0, 5) else 0,
                    stats = listOf(
                        "$score" to "النقاط المكتسبة",
                        "$xpGain" to "مكسب الخبرة XP",
                        "${hearts.coerceAtLeast(0)}/3" to "القلوب المتبقية",
                        "$bestStreak" to "أفضل متتالية"
                    ),
                    success = passed,
                    extraContent = {
                        if (passed) {
                            Spacer(Modifier.height(8.dp))
                            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF26304E))) {
                                Column(Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("📘 ملخص الدرس", color = Color(0xFFFFD54F), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Spacer(Modifier.height(6.dp))
                                    Text(stLesson?.summary ?: "", color = Color.White, fontSize = 13.sp, lineHeight = 21.sp, textAlign = TextAlign.Center)
                                    Spacer(Modifier.height(8.dp))
                                    Text("🔑 ${stLesson?.keyTerms?.joinToString(" • ") ?: ""}", color = Color(0xFFFFD54F), fontSize = 11.sp, textAlign = TextAlign.Center)
                                }
                            }
                        }
                    },
                    primaryLabel = "↩ رجوع إلى المستويات",
                    onPrimary = {
                        SoundManager.play(SoundManager.Sfx.CLICK)
                        phase = "levels"
                    },
                    shareText = "🎓 مغامرة الاجتماعيات\n" +
                        (if (passed) "🎉 أنجزت المستوى $playingLevel من المرحلة $playingStage" else "💪 جاّد في المستوى $playingLevel من المرحلة $playingStage") +
                        "\n📋 الدرس: " + (stLesson?.title ?: "") +
                        "\n⭐ النقاط: $score | 🔥 أفضل متتالية: $bestStreak" +
                        "\n🗺️ مستوياتي المنجزة: ${player.adventureLevel}/210" +
                        "\n📱 جرّب التطبيق: مغامرة الاجتماعيات — السنة الثالثة إعدادي"
                )
            }
            ConfettiOverlay(trigger = if (passed) 1 else 0)
        }
        return
    }

    // ============ مشهد اللعب ============
    // تسلسل موحد: QCM/TF أولاً ثم الفراغ ثم الترتيب ثم التصنيف
    val totalItems = quiz.size + fillTasks.size + orderTasks.size + sortTasks.size
    val currentFill = fillTasks.getOrNull(qIndex - quiz.size)
    val currentOrder = orderTasks.getOrNull(qIndex - quiz.size - fillTasks.size)
    val currentSort = sortTasks.getOrNull(qIndex - quiz.size - fillTasks.size - orderTasks.size)
    val q = quiz.getOrNull(qIndex)
    if (qIndex >= totalItems) {
        phase = "result"
        return
    }

    // مؤقت الأسئلة الاختيارية فقط
    val isChoiceQ = q != null
    if (isChoiceQ) {
        LaunchedEffect(qIndex) {
            timeLeft = 30
            while (timeLeft > 0 && selected == -1 && phase == "play") {
                delay(1000)
                timeLeft--
                if (timeLeft in 1..5) SoundManager.play(SoundManager.Sfx.TICK)
            }
            if (timeLeft == 0 && selected == -1 && phase == "play") {
                selected = -2
                hearts--
                shakeFlag = true
                SoundManager.play(SoundManager.Sfx.WRONG)
                SoundManager.vibrate(60)
            }
        }
    }

    Box(Modifier.fillMaxSize().animatedGameBackground()) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // شريط أعلى
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("❤️".repeat(hearts.coerceAtLeast(0)), fontSize = 16.sp)
                Spacer(Modifier.weight(1f))
                Text("م$playingLevel • سؤال ${qIndex + 1}/$totalItems", color = Color.White, fontSize = 13.sp)
                Spacer(Modifier.weight(1f))
                Text("⭐ $score", color = Color(0xFFFFD54F), fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(10.dp))
            if (isChoiceQ) TimerBar(timeLeft, 30)
            Spacer(Modifier.height(14.dp))

            // ===== سؤال QCM / صح-خطأ =====
            if (q != null) {
                QuestionCard(
                    text = q.question.prompt,
                    tag = "${q.question.component.label} • ${q.question.difficulty.label} • ${lesson?.title ?: ""}"
                )
                Spacer(Modifier.height(16.dp))
                q.question.choices.forEachIndexed { i, choice ->
                    val isCorrect = i == q.question.correctIndex
                    val bg = when {
                        selected == -1 || selected == -2 -> Color(0xFF283593)
                        i == selected && isCorrect -> Color(0xFF2E7D32)
                        i == selected && !isCorrect -> Color(0xFFC62828)
                        isCorrect -> Color(0xFF2E7D32)
                        else -> Color(0xFF283593)
                    }
                    Button(
                        onClick = {
                            if (selected != -1) return@Button
                            selected = i
                            q.answeredCorrectly = (i == q.question.correctIndex)
                            if (q.answeredCorrectly) {
                                score += q.question.difficulty.xp
                                runStreak++
                                bestStreak = maxOf(bestStreak, runStreak)
                                SoundManager.play(SoundManager.Sfx.CORRECT)
                                confettiTrigger++
                            } else {
                                hearts--
                                runStreak = 0
                                shakeFlag = true
                                SoundManager.play(SoundManager.Sfx.WRONG)
                                SoundManager.vibrate(60)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = bg),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 5.dp)
                            .height(56.dp)
                            .shake(shakeFlag && selected == i && i != q.question.correctIndex)
                    ) {
                        Text(choice, color = Color.White, fontSize = 16.sp, textAlign = TextAlign.Center)
                    }
                }
            }

            // ===== إكمال الفراغ =====
            if (currentFill != null) {
                FillBlankCard(
                    fill = currentFill,
                    answered = answeredFill == currentFill.id,
                    onAnswered = { correct ->
                        answeredFill = currentFill.id
                        answerInteractive(correct, currentFill.difficulty.xp)
                    }
                )
            }

            // ===== ترتيب زمني (سحب وإفلات) =====
            if (currentOrder != null) {
                OrderCard(
                    order = currentOrder,
                    answered = answeredOrder == currentOrder.id,
                    onAnswered = { correct ->
                        answeredOrder = currentOrder.id
                        answerInteractive(correct, 30)
                    }
                )
            }

            // ===== تصنيف (سحب وإفلات) =====
            if (currentSort != null) {
                SortCard(
                    sort = currentSort,
                    answered = answeredSort == currentSort.id,
                    onAnswered = { correct ->
                        answeredSort = currentSort.id
                        answerInteractive(correct, 30)
                    }
                )
            }

            // زر «التالي» بعد إجابة أي نوع
            val answeredNow = (q != null && (selected != -1)) || (currentFill != null && answeredFill == currentFill.id) ||
                    (currentOrder != null && answeredOrder == currentOrder.id) || (currentSort != null && answeredSort == currentSort.id)
            if (answeredNow) {
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        SoundManager.play(SoundManager.Sfx.WHOOSH)
                        selected = -1
                        shakeFlag = false
                        if (hearts <= 0 || qIndex + 1 >= totalItems) {
                            phase = "result"
                        } else {
                            qIndex++
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00BFA5)),
                    modifier = Modifier.fillMaxWidth().height(52.dp)
                ) {
                    Text(
                        if (qIndex + 1 >= totalItems || hearts <= 0) "🏁 النتيجة" else "التالي ➡",
                        fontSize = 16.sp
                    )
                }
            }
        }
        ConfettiOverlay(trigger = confettiTrigger)
    }
}

/**
 * بطاقة مستوى داخل المرحلة (v1.6: تباين عالٍ — بطاقة داكنة قارية على الخلفية الزرقاء،
 * شارة رقمية ذهبية، نص أبيض ساطع للاسم، والقفل رمادي باهت)
 */
@Composable
private fun LevelTile(
    level: Int,
    title: String,
    unlocked: Boolean,
    cleared: Boolean,
    onClick: (() -> Unit)?
) {
    // v1.7: تباين جذري — بطاقة فاتحة على الخلفية الزرقاء الداكنة (عكس كامل للاتجاه)
    // المشكلة السابقة: بطاقات داكنة على خلفية داكنة = تذوّب بصري
    val bg = when {
        cleared -> Color(0xFFE8F5E9)      // أخضر فاتح (منجز)
        unlocked -> Color(0xFFFFF8E1)     // كريمي ذهبي فاتح (متاح)
        else -> Color(0xFFECEFF4)         // رمادي فاتح (مقفل)
    }
    val accent = when {
        cleared -> Color(0xFF1B5E20)      // أخضر غامق
        unlocked -> Color(0xFFB8860B)     // ذهبي غامق
        else -> Color(0xFF607D8B)         // رمادي غامق
    }
    Card(
        onClick = { onClick?.invoke() },
        enabled = onClick != null,
        colors = CardDefaults.cardColors(containerColor = bg),
        shape = RoundedCornerShape(14.dp),
        elevation = CardDefaults.cardElevation(6.dp),
        border = androidx.compose.foundation.BorderStroke(2.dp, accent.copy(alpha = 0.65f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // شارة رقمية كبيرة: خلفية مشبعة + رقم أبيض (تباين أقصى)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .background(
                        when {
                            cleared -> Color(0xFF2E7D32)
                            unlocked -> Color(0xFFFFB300)
                            else -> Color(0xFF90A4AE)
                        },
                        RoundedCornerShape(10.dp)
                    )
            ) {
                Text(
                    if (cleared) "✓" else if (unlocked) "$level" else "🔒",
                    color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = Color(0xFF0D1117), fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 19.sp)
                Text(
                    if (cleared) "منجز ✓ — أعده للمراجعة" else "10 أسئلة • 3 قلوب",
                    color = Color(0xFF37474F), fontSize = 11.sp, fontWeight = FontWeight.Medium
                )
            }
            if (unlocked && !cleared) Text("▶", color = Color(0xFFB8860B), fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
    }
}
