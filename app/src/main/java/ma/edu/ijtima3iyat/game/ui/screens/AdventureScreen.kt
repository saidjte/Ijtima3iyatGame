package ma.edu.ijtima3iyat.game.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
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
 * نمط المغامرة: 35 مرحلة على دروس المقرر (تاريخ/جغرافيا/مواطنة)
 * كل مرحلة = 5 أسئلة من درس معين، 3 قلوب (حياة)
 */
@Composable
fun AdventureScreen(
    player: PlayerState,
    onExit: () -> Unit,
    onFinishedStage: (stage: Int, xpGained: Int, coinsGained: Int, bestStreak: Int) -> Unit
) {
    var phase by remember { mutableStateOf("map") }        // map | play | result
    // اتبع دائماً أحدث حالة اللاعب (وليست لقطة قديمة) عند العودة للخريطة
    var currentStage by remember(player.adventureStage) { mutableIntStateOf(player.adventureStage) }
    var quiz by remember { mutableStateOf(listOf<Question>()) }
    var qIndex by remember { mutableIntStateOf(0) }
    var hearts by remember { mutableIntStateOf(3) }
    var score by remember { mutableIntStateOf(0) }
    var selected by remember { mutableStateOf(-1) }
    var confettiTrigger by remember { mutableIntStateOf(0) }
    var timeLeft by remember { mutableIntStateOf(30) }
    var shakeFlag by remember { mutableStateOf(false) }
    var bestStreak by remember { mutableIntStateOf(0) }
    var runStreak by remember { mutableIntStateOf(0) }

    val lesson = QuestionBank.lessons.getOrNull(currentStage - 1)

    // مشهد الخريطة: اختيار المرحلة
    if (phase == "map") {
        Column(
            Modifier.fillMaxSize().animatedGameBackground().verticalScroll(rememberScrollState()).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("🗺️ خريطة المغامرة", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Text(
                "أجِز مراحل الدروس واحدة تلو الأخرى\nتفتح المرحلة التالية بعد إنجاز الحالية",
                color = Color(0xFFB0BEC5), fontSize = 14.sp, textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(16.dp))
            LazyVerticalGrid(
                columns = GridCells.Fixed(5),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                // ارتفاع كافٍ للشارات المكبّرة (64dp لكل صف): 7 صفوف × 74dp ≈ 518dp
                modifier = Modifier.fillMaxWidth().height(540.dp)
            ) {
                items(QuestionBank.lessons) { ls ->
                    val cleared = ls.id < player.adventureStage
                    val unlocked = ls.id <= player.adventureStage
                    val isChosen = ls.id == currentStage
                    // نقرة البطاقة تختار أي مرحلة مفتوحة للعب (المراجعة ممكنة)
                    StageBadge(
                        stage = ls.id,
                        unlocked = unlocked,
                        cleared = cleared,
                        modifier = Modifier
                            .pulse(minScale = 1f, maxScale = if (isChosen) 1.12f else 1f, period = if (isChosen) 900 else 6000)
                            .border(
                                width = if (isChosen) 3.dp else 0.dp,
                                color = if (isChosen) Color(0xFFFFD54F) else Color.Transparent,
                                shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp)
                            ),
                        onClick = if (unlocked) {
                            {
                                SoundManager.play(SoundManager.Sfx.CLICK)
                                currentStage = ls.id
                            }
                        } else null
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            // بطاقة معلومات المرحلة المختارة: الاسم والمكون والحالة
            val chosenLesson = QuestionBank.lessons.getOrNull(currentStage.coerceIn(1, QuestionBank.lessons.size) - 1)
            if (chosenLesson != null) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (currentStage < player.adventureStage) Color(0xFF2E7D32) else Color(0xFF1C2640)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            "المرحلة ${chosenLesson.id}: ${chosenLesson.title}",
                            color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "${chosenLesson.component.label} • ${if (chosenLesson.id < player.adventureStage) "مُنجزة ✓ — أعد اللعب للمراجعة" else if (chosenLesson.id == player.adventureStage) "متاحة الآن ▶" else "مغلقة 🔒"}",
                            color = if (chosenLesson.id < player.adventureStage) Color(0xFFA5D6A7) else Color(0xFF9FA8DA),
                            fontSize = 13.sp, textAlign = TextAlign.Center
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
            // المرحلة التالية دائماً ضمن حدود الدروس (وليست أبداً فارغة)
            val targetStage = currentStage.coerceIn(1, QuestionBank.lessons.size)
            val targetLesson = QuestionBank.lessons[targetStage - 1]
            Button(
                onClick = {
                    SoundManager.play(SoundManager.Sfx.START)
                    // أسئلة المرحلة: من نفس الدرس إن توفرت، وإلا فمن نفس المكون — مع خلط الخيارات
                    val questions = run {
                        val byLesson = QuestionBank.questions.filter {
                            it.component == targetLesson.component && it.lessonName == targetLesson.title
                        }
                        val picked = if (byLesson.size >= 5) byLesson.shuffled().take(5)
                        else QuestionBank.questions.filter { it.component == targetLesson.component }.shuffled().take(5)
                        picked.withShuffledChoices()
                    }
                    quiz = questions
                    qIndex = 0; hearts = 3; score = 0; runStreak = 0; bestStreak = 0
                    phase = "play"
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C4DFF)),
                modifier = Modifier.fillMaxWidth().height(56.dp)
            ) {
                Text(
                    if (player.adventureStage > QuestionBank.lessons.size) "🏆 أعد أي مرحلة للمراجعة"
                    else "▶ ابدأ المرحلة $targetStage",
                    fontSize = 16.sp, maxLines = 1
                )
            }
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = onExit) { Text("⬅ رجوع", color = Color(0xFF9FA8DA)) }
        }
        return
    }

    // مشهد النتيجة (منفصل تماماً عن مشهد اللعب) — لوحة النتائج الجديدة v1.4
    if (phase == "result") {
        val passed = hearts > 0
        val xpGain = score
        val coinsGain = score / 2
        val correctCount = quiz.size - (3 - hearts).coerceIn(0, quiz.size)
        LaunchedEffect(Unit) {
            if (passed) {
                SoundManager.play(SoundManager.Sfx.WIN)
                SoundManager.vibrateVictory()
                onFinishedStage(currentStage, xpGain, coinsGain, bestStreak)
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
                ResultBoard(
                    emoji = if (passed) "🎉" else "💪",
                    title = if (passed) "أحسنت! أنجزت المرحلة" else "استنفدت القلوب",
                    subtitle = if (passed) "المرحلة $currentStage: ${lesson?.title ?: ""}" else "المرحلة $currentStage: ${lesson?.title ?: ""}",
                    stars = ((correctCount * 5) / quiz.size.coerceAtLeast(1)).coerceIn(0, 5),
                    stats = listOf(
                        "$score" to "النقاط المكتسبة",
                        "$xpGain" to "مكسب الخبرة XP",
                        "${hearts.coerceAtLeast(0)}/3" to "القلوب المتبقية",
                        "$bestStreak" to "أفضل متتالية"
                    ),
                    success = passed,
                    extraContent = {
                        // ملخص الدرس التعليمي بعد كل مرحلة
                        Spacer(Modifier.height(8.dp))
                        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF26304E))) {
                            Column(Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("📘 ملخص الدرس", color = Color(0xFFFFD54F), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Spacer(Modifier.height(6.dp))
                                Text(lesson?.summary ?: "أنجزت كل المراحل! 🏆", color = Color.White, fontSize = 13.sp, lineHeight = 21.sp, textAlign = TextAlign.Center)
                                Spacer(Modifier.height(8.dp))
                                Text("🔑 ${lesson?.keyTerms?.joinToString(" • ") ?: "أكملت المقرر كاملاً"}", color = Color(0xFFFFD54F), fontSize = 11.sp, textAlign = TextAlign.Center)
                            }
                        }
                    },
                    primaryLabel = "↩ رجوع إلى الخريطة",
                    onPrimary = {
                        SoundManager.play(SoundManager.Sfx.CLICK)
                        phase = "map"
                    }
                )
            }
            ConfettiOverlay(trigger = if (passed) 1 else 0)
        }
        return
    }

    // ==== مشهد اللعب فقط (phase == "play") ====
    val q = quiz.getOrNull(qIndex)
    if (q == null) {
        phase = "result"
        return
    }

    // مؤقت المرحلة: عند انتهاء الوقت يُحسم الجواب (لا يُقبل أي إجابة بعده)
    LaunchedEffect(qIndex) {
        timeLeft = 30
        while (timeLeft > 0 && selected == -1) {
            delay(1000)
            timeLeft--
            if (timeLeft in 1..5) SoundManager.play(SoundManager.Sfx.TICK)
        }
        if (timeLeft == 0 && selected == -1) {
            selected = -2   // انتهى الوقت: قفل الإجابة وكشف الصحيح
            hearts--
            shakeFlag = true
            SoundManager.play(SoundManager.Sfx.WRONG)
            SoundManager.vibrate(60)
        }
    }

    Box(Modifier.fillMaxSize().animatedGameBackground()) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // شريط أعلى: قلوب + مرحلة + نقاط
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("❤️".repeat(hearts.coerceAtLeast(0)), fontSize = 18.sp)
                Spacer(Modifier.weight(1f))
                Text("المرحلة $currentStage • سؤال ${qIndex + 1}/${quiz.size}", color = Color.White)
                Spacer(Modifier.weight(1f))
                Text("⭐ $score", color = Color(0xFFFFD54F), fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(12.dp))
            TimerBar(timeLeft, 30)

            Spacer(Modifier.height(16.dp))
            QuestionCard(
                text = q.prompt,
                tag = "${q.component.label} • ${q.difficulty.label} • ${lesson?.title ?: ""}"
            )
            Spacer(Modifier.height(20.dp))

            q.choices.forEachIndexed { i, choice ->
                val isCorrect = i == q.correctIndex
                val bg = when {
                    selected == -1 -> Color(0xFF283593)
                    i == selected && isCorrect -> Color(0xFF2E7D32)
                    i == selected && !isCorrect -> Color(0xFFC62828)
                    isCorrect -> Color(0xFF2E7D32)
                    else -> Color(0xFF283593)
                }
                Button(
                    onClick = {
                        if (selected != -1) return@Button
                        selected = i
                        if (isCorrect) {
                            score += q.difficulty.xp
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
                        .shake(shakeFlag && selected == i && i != q.correctIndex)
                ) {
                    Text(choice, color = Color.White, fontSize = 16.sp, textAlign = TextAlign.Center)
                }
            }

            // التفسير بعد الإجابة (وفيه كشف الجواب الصحيح عند انتهاء الوقت)
            if (selected != -1) {
                Spacer(Modifier.height(10.dp))
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF332E4E))) {
                    Column(Modifier.padding(12.dp)) {
                        Text(
                            when {
                                selected == -2 -> "⏰ انتهى الوقت! الجواب الصحيح: ${q.choices[q.correctIndex]}"
                                selected == q.correctIndex -> "✅ إجابة صحيحة!"
                                else -> "❌ إجابة خاطئة. الصحيح: ${q.choices[q.correctIndex]}"
                            },
                            color = if (selected == q.correctIndex) Color(0xFF81C784) else Color(0xFFEF9A9A),
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text("💡 ${q.explanation}", color = Color(0xFFE8EAF6), fontSize = 13.sp)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        SoundManager.play(SoundManager.Sfx.WHOOSH)
                        selected = -1
                        shakeFlag = false
                        if (hearts <= 0 || qIndex + 1 >= quiz.size) {
                            phase = "result"
                        } else {
                            qIndex++
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00BFA5)),
                    modifier = Modifier.fillMaxWidth().height(52.dp)
                ) {
                    Text(
                        if (qIndex + 1 >= quiz.size || hearts <= 0) "🏁 النتيجة" else "السؤال التالي ➡",
                        fontSize = 16.sp
                    )
                }
            }
        }

        // قصاصات عند الإجابة الصحيحة
        ConfettiOverlay(trigger = confettiTrigger)
    }
}
