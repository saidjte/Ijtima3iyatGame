package ma.edu.ijtima3iyat.game.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import ma.edu.ijtima3iyat.game.audio.SoundManager
import ma.edu.ijtima3iyat.game.data.*
import ma.edu.ijtima3iyat.game.ui.*
import ma.edu.ijtima3iyat.game.ui.HeadingStyles

/**
 * نمط المغامرة v2.0 — أرخبيل الجزر:
 *
 * 🏛 جزيرة التاريخ • 🌍 جزيرة الجغرافيا • 🤝 جزيرة التربية على المواطنة • ⚖️ جزيرة التعايش
 * (تجمع تاريخ + جغرافيا + مواطنة في مراحل مركّبة + التحدي الأعظم).
 *
 * كل جزيرة بها مراحل بعدد دروسها؛ كل مرحلة (درس) بها مستويات بعدد محاور الدرس؛
 * كل مستوى به أسئلة الدرس بقدر ما يمكن استخراجه دون تكرار داخل المرحلة.
 */

/** إجمالي مستويات المغامرة عبر كل الجزر (لعرض التقدم في الرئيسية) */
fun totalLevels(): Int = AdventureIslands.totalLevels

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
    var phase by remember { mutableStateOf("islands") }   // islands | stages | levels | play | result
    var currentIsland by remember { mutableIntStateOf(1) }
    var currentStage by remember { mutableIntStateOf(1) }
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
    var playingLevel by remember { mutableIntStateOf(0) }
    // حالة إجابة الأسئلة التفاعلية (فراغ/ترتيب/تصنيف): معرّف العنصر المجاب
    var answeredFill by remember { mutableStateOf(-1) }
    var answeredOrder by remember { mutableStateOf(-1) }
    var answeredSort by remember { mutableStateOf(-1) }

    /**
     * v2.0: تجهيز أسئلة المستوى من باني المحتوى الحتمي — أسئلة الدرس دون تكرار
     * داخل المرحلة (حصص منضبطة بين المستويات) وإكمال تعايشي من المكونات عند اللزوم.
     */
    fun startLevel(stageId: Int, levelInStage: Int) {
        val st = AdventureIslands.stageAt(stageId)
        val lv = st.levels[levelInStage]
        val abs = AdventureIslands.absoluteLevelIndex(stageId, levelInStage)
        val prep = LevelContent.prepare(st, lv, abs)
        playingStage = stageId
        playingLevel = levelInStage
        quiz = prep.quiz.map { QuizItem(it) }
        fillTasks = prep.fills
        orderTasks = prep.orders
        sortTasks = prep.sorts
        qIndex = 0; hearts = 3; score = 0; runStreak = 0; bestStreak = 0
        selected = -1; shakeFlag = false
        answeredFill = -1; answeredOrder = -1; answeredSort = -1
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

    /** مستوى مطلق (0-based) مفتوح؟ */
    fun unlocked(abs: Int): Boolean = abs < player.adventureLevel

    // ============ مشهد الجزر: اختيار الجزيرة ============
    if (phase == "islands") {
        Column(
            Modifier.fillMaxSize().animatedGameBackground().verticalScroll(rememberScrollState()).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("🏝 أرخبيل المغامرة", color = Color.White, style = HeadingStyles.screenTitle, textAlign = TextAlign.Center)
            Text(
                "${AdventureIslands.stageCount} مرحلة (${QuestionBank.lessons.size} درساً) • ${AdventureIslands.totalLevels} مستوى (محوراً)\nأسئلة كل مستوى مستخرجة من درس محوره دون تكرار",
                color = Color(0xFFD7DEE8), fontSize = 12.sp, textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(16.dp))

            AdventureIslands.islands.forEach { island ->
                val firstAbs = AdventureIslands.firstLevelIndexOf(island.stages.first().id)
                val islandUnlocked = unlocked(firstAbs)
                val doneLevels = (0 until island.levelCount).count { unlocked(firstAbs + it + 1) }
                IslandCard(
                    emoji = island.kind.emoji,
                    name = island.kind.label,
                    tagline = island.tagline,
                    stageCount = island.stages.size,
                    levelCount = island.levelCount,
                    doneLevels = doneLevels,
                    color = island.color,
                    unlocked = islandUnlocked,
                    onClick = if (islandUnlocked) {
                        {
                            SoundManager.play(SoundManager.Sfx.CLICK)
                            currentIsland = island.id
                            phase = "stages"
                        }
                    } else null
                )
                Spacer(Modifier.height(12.dp))
            }

            Spacer(Modifier.height(4.dp))
            TextButton(onClick = onExit) { Text("⬅ رجوع", color = Color(0xFF9FA8DA)) }
        }
        return
    }

    // ============ مشهد المراحل داخل الجزيرة ============
    if (phase == "stages") {
        val island = AdventureIslands.islandAt(currentIsland)
        Column(
            Modifier.fillMaxSize().animatedGameBackground().verticalScroll(rememberScrollState()).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "${island.kind.emoji} ${island.kind.label}",
                color = Color.White, style = HeadingStyles.screenTitle, textAlign = TextAlign.Center
            )
            Text(island.tagline, color = Color(0xFFD7DEE8), fontSize = 12.sp, textAlign = TextAlign.Center)
            Spacer(Modifier.height(14.dp))

            island.stages.forEach { st ->
                val firstAbs = AdventureIslands.firstLevelIndexOf(st.id)
                val stUnlocked = unlocked(firstAbs)
                val stDone = st.levels.indices.count { unlocked(firstAbs + it + 1) }
                StageCard(
                    number = st.id,
                    kindLabel = st.kind.label,
                    title = st.title,
                    levelCount = st.levels.size,
                    doneLevels = stDone,
                    color = island.color,
                    unlocked = stUnlocked,
                    onClick = if (stUnlocked) {
                        {
                            SoundManager.play(SoundManager.Sfx.CLICK)
                            currentStage = st.id
                            phase = "levels"
                        }
                    } else null
                )
                Spacer(Modifier.height(9.dp))
            }

            Spacer(Modifier.height(6.dp))
            TextButton(onClick = { SoundManager.play(SoundManager.Sfx.WHOOSH); phase = "islands" }) {
                Text("⬅ رجوع للجزر", color = Color(0xFF9FA8DA))
            }
        }
        return
    }

    // ============ مشهد المستويات داخل المرحلة ============
    if (phase == "levels") {
        val st = AdventureIslands.stageAt(currentStage)
        val firstAbs = AdventureIslands.firstLevelIndexOf(st.id)
        Column(
            Modifier.fillMaxSize().animatedGameBackground().verticalScroll(rememberScrollState()).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "${if (st.kind == StageKind.FINAL) "🏆" else if (st.kind == StageKind.MIXED) "⚖️" else "📘"} ${st.title}",
                color = Color.White, style = HeadingStyles.sectionTitle, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                "${st.kind.label} • ${st.levels.size} مستويات (محاور) — أسئلة كل مستوى من درسه دون تكرار",
                color = Color(0xFFD7DEE8), fontSize = 12.sp, textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(14.dp))

            st.levels.forEachIndexed { i, lv ->
                val abs = firstAbs + i
                val islandTint = AdventureIslands.islandAt(st.islandId).color
                LevelTile(
                    level = i + 1,
                    title = lv.title,
                    subtitle = "${lv.component.label} — محور الدرس",
                    tint = islandTint,
                    unlocked = unlocked(abs),
                    cleared = unlocked(abs + 1),
                    onClick = if (unlocked(abs)) { { startLevel(st.id, i) } } else null
                )
                Spacer(Modifier.height(8.dp))
            }

            Spacer(Modifier.height(6.dp))
            // v2.1: بطاقة ملخص الدرس بخلفية داكنة منسجمة مع بطاقات المستويات
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF0E1526)), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text(
                        "📘 ملخص ${if (st.kind == StageKind.LESSON) "الدرس" else "المرحلة"}",
                        color = Color(0xFFFFD54F), fontWeight = FontWeight.Bold, fontSize = 14.sp
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(st.summary, color = Color.White, fontSize = 12.sp, lineHeight = 19.sp)
                    if (st.keyTerms.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Text("🔑 ${st.keyTerms.joinToString(" • ")}", color = Color(0xFFFFD54F), fontSize = 11.sp)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            TextButton(onClick = { SoundManager.play(SoundManager.Sfx.WHOOSH); phase = "stages" }) {
                Text("⬅ رجوع لمراحل الجزيرة", color = Color(0xFF9FA8DA))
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
                val stg = AdventureIslands.stageAt(playingStage)
                val lv = stg.levels.getOrNull(playingLevel)
                val totalItems = answeredTotal + fillTasks.size + orderTasks.size + sortTasks.size
                ResultBoard(
                    emoji = if (passed) "🎉" else "💪",
                    title = if (passed) "أنجزت «${lv?.title ?: ""}»" else "استنفدت القلوب",
                    subtitle = "${stg.kind.label} ${stg.id}: ${stg.title}",
                    stars = if (passed && totalItems > 0)
                        ((quiz.count { it.answeredCorrectly } + fillTasks.size + orderTasks.size + sortTasks.size) * 5 / totalItems).coerceIn(0, 5)
                    else 0,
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
                            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF101A2C))) {
                                Column(Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        "📘 ملخص ${if (stg.kind == StageKind.LESSON) "الدرس" else "المرحلة"}",
                                        color = Color(0xFFFFD54F), fontWeight = FontWeight.Bold, fontSize = 14.sp
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(stg.summary, color = Color.White, fontSize = 13.sp, lineHeight = 21.sp, textAlign = TextAlign.Center)
                                    if (stg.keyTerms.isNotEmpty()) {
                                        Spacer(Modifier.height(8.dp))
                                        Text("🔑 ${stg.keyTerms.joinToString(" • ")}", color = Color(0xFFFFD54F), fontSize = 11.sp, textAlign = TextAlign.Center)
                                    }
                                }
                            }
                        }
                    },
                    primaryLabel = "↩ رجوع إلى المستويات",
                    onPrimary = {
                        SoundManager.play(SoundManager.Sfx.CLICK)
                        phase = "levels"
                    },
                    shareText = "🎓 مغامرة الاجتماعيات — أرخبيل الجزر\n" +
                        (if (passed) "🎉 أنجزت «${lv?.title ?: ""}»" else "💪 جاّد في «${lv?.title ?: ""}»") +
                        "\n📋 المرحلة: ${stg.title}" +
                        "\n⭐ النقاط: $score | 🔥 أفضل متتالية: $bestStreak" +
                        "\n🏝 مستوياتي المنجزة: ${player.adventureLevel - 1}/${AdventureIslands.totalLevels}" +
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
    if (totalItems == 0 || qIndex >= totalItems) {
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

    val playStg = AdventureIslands.stageAt(playingStage)
    val playLv = playStg.levels.getOrNull(playingLevel)

    Box(Modifier.fillMaxSize().animatedGameBackground()) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // شريط أعلى
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("❤️".repeat(hearts.coerceAtLeast(0)), fontSize = 16.sp)
                Spacer(Modifier.weight(1f))
                Text("م${playingLevel + 1} • سؤال ${qIndex + 1}/$totalItems", color = Color.White, fontSize = 13.sp)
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
                    tag = "${q.question.component.label} • ${q.question.difficulty.label} • ${playStg.title}"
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
                            .heightIn(min = 56.dp)
                            .shake(shakeFlag && selected == i && i != q.question.correctIndex)
                    ) {
                        // النص الطويل يلتف على عدة أسطر بدل الاقتصاد — لا اختفاء بعد الآن
                        Text(
                            choice, color = Color.White, fontSize = 15.5.sp, textAlign = TextAlign.Center,
                            lineHeight = 21.sp, modifier = Modifier.fillMaxWidth()
                        )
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
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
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

// ============ بطاقات المشاهد ============

/** بطاقة جزيرة في الأرخبيل — كبيرة واضحة مع تقدمها وقفلها */
@Composable
private fun IslandCard(
    emoji: String,
    name: String,
    tagline: String,
    stageCount: Int,
    levelCount: Int,
    doneLevels: Int,
    color: Long,
    unlocked: Boolean,
    onClick: (() -> Unit)?
) {
    val pct = if (levelCount > 0) doneLevels.toFloat() / levelCount else 0f
    val tint = Color(color)
    Card(
        onClick = { onClick?.invoke() },
        enabled = onClick != null,
        colors = CardDefaults.cardColors(
            // v2.3: خلفية داكنة مسحوبة بلون هوية الجزيرة — تدرج عميق فاتح على داكن
            containerColor = Color(0xFF0B0F1A),
            disabledContainerColor = Color(0xFF090D16),
            disabledContentColor = Color(0xFF8CA0B3)
        ),
        shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.cardElevation(6.dp),
        border = androidx.compose.foundation.BorderStroke(
            2.5.dp,
            if (unlocked) tint else Color(0xFF3E4C63)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            Modifier.fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            tint.copy(alpha = if (unlocked) 0.32f else 0.10f),
                            Color(0xFF0B0F1A)
                        )
                    )
                )
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(emoji, fontSize = 34.sp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        name, color = if (unlocked) Color.White else Color(0xFF8CA0B3),
                        style = HeadingStyles.sectionTitle
                    )
                    Text(
                        "$stageCount مراحل (دروس) • $levelCount مستويات (محاور)",
                        color = Color(0xFFB0BEC5), fontSize = 11.5.sp
                    )
                }
                Text(
                    if (unlocked) "▶" else "🔒",
                    color = if (unlocked) Color(0xFFFFD54F) else Color(0xFF546E7A),
                    fontSize = 20.sp, fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                tagline, color = Color(0xFFD7DEE8), fontSize = 11.sp, lineHeight = 15.sp,
                maxLines = 2, overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                LinearProgressIndicator(
                    progress = { pct },
                    color = if (unlocked) Color(color) else Color(0xFF546E7A),
                    trackColor = Color(0xFF1A2438),
                    modifier = Modifier.weight(1f).height(8.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    if (!unlocked) "🔒 أكمِل الجزيرة السابقة"
                    else if (doneLevels >= levelCount) "منجزة بالكامل 🏆"
                    else "منجز $doneLevels/$levelCount",
                    color = if (doneLevels >= levelCount && unlocked) Color(0xFF66BB6A)
                    else if (unlocked) Color(0xFFFFD54F) else Color(0xFF8CA0B3),
                    fontSize = 11.sp, fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/** بطاقة مرحلة داخل الجزيرة — رقم + نوع + عنوان + تقدم محاورها
 *  v2.3: خلفية داكنة مسحوبة بلون الجزيرة وحد بهويتها للمتاح */
@Composable
private fun StageCard(
    number: Int,
    kindLabel: String,
    title: String,
    levelCount: Int,
    doneLevels: Int,
    color: Long,
    unlocked: Boolean,
    onClick: (() -> Unit)?
) {
    val complete = levelCount > 0 && doneLevels >= levelCount
    val tint = Color(color)
    Card(
        onClick = { onClick?.invoke() },
        enabled = onClick != null,
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF0B0F1A),
            disabledContainerColor = Color(0xFF090D16),
            disabledContentColor = Color(0xFF8CA0B3)
        ),
        shape = RoundedCornerShape(14.dp),
        elevation = CardDefaults.cardElevation(4.dp),
        border = androidx.compose.foundation.BorderStroke(
            2.dp,
            when {
                complete -> Color(0xFF26A65B)      // أخضر إنجاز
                unlocked -> tint                   // v2.3: لون هوية الجزيرة
                else -> Color(0xFF3E4C63)          // رمادي فحمي للمقفل
            }
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            Modifier.fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            when {
                                complete -> Color(0xFF26A65B).copy(alpha = 0.22f)
                                unlocked -> tint.copy(alpha = 0.30f)
                                else -> tint.copy(alpha = 0.08f)
                            },
                            Color(0xFF0B0F1A)
                        )
                    )
                )
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .background(Color(0xFF060A12), RoundedCornerShape(11.dp))
                    .border(1.5.dp, Color(color), RoundedCornerShape(11.dp))
            ) {
                Text(
                    if (complete) "✓" else if (unlocked) "$number" else "🔒",
                    color = Color(color), fontSize = 17.sp, fontWeight = FontWeight.ExtraBold
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = Color(color).copy(alpha = 0.25f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            kindLabel, color = Color.White, fontSize = 9.sp,
                            fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    if (unlocked) {
                        Text(
                            "المرحلة $number", color = Color(0xFFB0BEC5),
                            fontSize = 10.sp, fontWeight = FontWeight.Medium
                        )
                    }
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    title, color = Color(0xFFF4F6FB), fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold,
                    lineHeight = 18.sp, maxLines = 2, overflow = TextOverflow.Ellipsis
                )
                Text(
                    if (levelCount > 0) "منجز $doneLevels/$levelCount محاور" else "",
                    color = if (complete) Color(0xFF66BB6A) else Color(0xFFB0BEC5),
                    fontSize = 10.sp
                )
            }
        }
    }
}

/**
 * بطاقة مستوى داخل المرحلة (v2.3): المستوى = محور الدرس — الاسم يطابق محتواه
 * خلفية داكنة مسحوبة بلون جزيرته وحد بهويتها للمتاح والأخضر للمنجز.
 */
@Composable
private fun LevelTile(
    level: Int,
    title: String,
    subtitle: String,
    tint: Long,
    unlocked: Boolean,
    cleared: Boolean,
    onClick: (() -> Unit)?
) {
    val accent = when {
        cleared -> Color(0xFF26A65B)      // v2.3: أخضر إنجاز ساطع
        unlocked -> Color(tint)           // v2.3: لون هوية الجزيرة
        else -> Color(0xFF3E4C63)         // رمادي فحمي باهت
    }
    Card(
        onClick = { onClick?.invoke() },
        enabled = onClick != null,
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF0B0F1A),
            disabledContainerColor = Color(0xFF090D16),
            disabledContentColor = Color(0xFF8CA0B3)
        ),
        shape = RoundedCornerShape(14.dp),
        elevation = CardDefaults.cardElevation(4.dp),
        border = androidx.compose.foundation.BorderStroke(2.dp, accent),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            Modifier.fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            when {
                                cleared -> Color(0xFF26A65B).copy(alpha = 0.22f)
                                unlocked -> Color(tint).copy(alpha = 0.30f)
                                else -> Color(tint).copy(alpha = 0.08f)
                            },
                            Color(0xFF0B0F1A)
                        )
                    )
                )
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // شارة رقمية داكنة بحد ملوّن ورقم فاتح ساطع
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .background(Color(0xFF060A12), RoundedCornerShape(10.dp))
                    .border(1.5.dp, accent, RoundedCornerShape(10.dp))
            ) {
                Text(
                    if (cleared) "✓" else if (unlocked) "$level" else "🔒",
                    color = accent, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    title, color = Color(0xFFF4F6FB), fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold,
                    lineHeight = 17.sp, maxLines = 2, overflow = TextOverflow.Ellipsis
                )
                Text(
                    if (cleared) "منجز ✓" else "$subtitle • أسئلة بلا تكرار • 3 قلوب",
                    color = Color(0xFFB0BEC5), fontSize = 10.sp, fontWeight = FontWeight.Medium
                )
            }
        }
    }
}
