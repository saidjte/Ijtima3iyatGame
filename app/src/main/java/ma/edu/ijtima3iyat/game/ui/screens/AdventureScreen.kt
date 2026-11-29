package ma.edu.ijtima3iyat.game.ui.screens

import androidx.compose.foundation.layout.*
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
    onFinishedStage: (stage: Int, xpGained: Int, coinsGained: Int) -> Unit
) {
    var phase by remember { mutableStateOf("map") }        // map | play | result
    var currentStage by remember { mutableIntStateOf(player.adventureStage) }
    var quiz by remember { mutableStateOf(listOf<Question>()) }
    var qIndex by remember { mutableIntStateOf(0) }
    var hearts by remember { mutableIntStateOf(3) }
    var score by remember { mutableIntStateOf(0) }
    var selected by remember { mutableStateOf(-1) }
    var confettiTrigger by remember { mutableIntStateOf(0) }
    var timeLeft by remember { mutableIntStateOf(30) }
    var shakeFlag by remember { mutableStateOf(false) }

    val lesson = QuestionBank.lessons.getOrNull(currentStage - 1)

    // مشهد الخريطة: اختيار المرحلة
    if (phase == "map") {
        Column(
            Modifier.fillMaxSize().animatedGameBackground().padding(16.dp),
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
                modifier = Modifier.fillMaxWidth()
            ) {
                items(QuestionBank.lessons) { ls ->
                    val cleared = ls.id < player.adventureStage
                    val unlocked = ls.id <= player.adventureStage
                    StageBadge(
                        stage = ls.id,
                        unlocked = unlocked,
                        cleared = cleared,
                        modifier = Modifier
                            .pulse(if (ls.id == player.adventureStage) 1f else 1f, if (ls.id == player.adventureStage) 1.1f else 1f)
                            .let { m ->
                                m.then(
                                    Modifier
                                )
                            }
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            Button(
                onClick = {
                    SoundManager.play(SoundManager.Sfx.START)
                    // أسئلة المرحلة: من نفس الدرس إن توفرت، وإلا فمن نفس المكون
                    val questions = if (lesson != null) {
                        val byLesson = QuestionBank.questions.filter {
                            it.component == lesson.component && it.lessonName.take(6) == lesson.title.take(6)
                        }
                        if (byLesson.size >= 5) byLesson.shuffled().take(5)
                        else QuestionBank.questions.filter { it.component == lesson.component }.shuffled().take(5)
                    } else QuestionBank.randomQuiz(5)
                    quiz = questions
                    qIndex = 0; hearts = 3; score = 0; phase = "play"
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C4DFF)),
                modifier = Modifier.fillMaxWidth().height(56.dp)
            ) {
                Text("▶ ابدأ المرحلة $currentStage: ${lesson?.title ?: ""}", fontSize = 16.sp)
            }
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = onExit) { Text("⬅ رجوع", color = Color(0xFF9FA8DA)) }
        }
        return
    }

    // مشهد اللعب
    val q = quiz.getOrNull(qIndex)
    if (q == null) {
        phase = "result"
    }

    // مؤقت
    LaunchedEffect(phase, qIndex) {
        if (phase == "play") {
            timeLeft = 30
            while (timeLeft > 0) {
                delay(1000)
                timeLeft--
                if (timeLeft <= 5 && timeLeft > 0) SoundManager.play(SoundManager.Sfx.TICK)
            }
            if (timeLeft == 0) { hearts--; shakeFlag = true; delay(700); shakeFlag = false }
        }
    }

    Box(Modifier.fillMaxSize().animatedGameBackground()) {
        Column(
            Modifier.fillMaxSize().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // شريط أعلى: قلوب + مرحلة + نقاط
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("❤️".repeat(hearts.coerceAtLeast(0)), fontSize = 18.sp)
                Spacer(Modifier.weight(1f))
                Text("المرحلة $currentStage • سؤال ${qIndex + 1}/5", color = Color.White)
                Spacer(Modifier.weight(1f))
                Text("⭐ $score", color = Color(0xFFFFD54F), fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(12.dp))
            TimerBar(timeLeft, 30)

            Spacer(Modifier.height(16.dp))
            q?.let { question ->
                QuestionCard(
                    text = question.prompt,
                    tag = "${question.component.label} • ${question.difficulty.label} • ${lesson?.title ?: ""}"
                )
                Spacer(Modifier.height(20.dp))

                question.choices.forEachIndexed { i, choice ->
                    val isCorrect = i == question.correctIndex
                    val bg = when {
                        selected == -1 -> Color(0xFF283593)
                        i == selected && isCorrect -> Color(0xFF2E7D32)
                        i == selected && !isCorrect -> Color(0xFFC62828)
                        isCorrect && selected != -1 -> Color(0xFF2E7D32)
                        else -> Color(0xFF283593)
                    }
                    Button(
                        onClick = {
                            if (selected != -1) return@Button
                            selected = i
                            if (isCorrect) {
                                score += question.difficulty.xp
                                SoundManager.play(SoundManager.Sfx.CORRECT)
                                confettiTrigger++
                            } else {
                                hearts--
                                shakeFlag = true
                                SoundManager.play(SoundManager.Sfx.WRONG)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = bg),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 5.dp)
                            .height(56.dp)
                            .shake(shakeFlag && selected == i && i != question.correctIndex)
                    ) {
                        Text(choice, color = Color.White, fontSize = 16.sp, textAlign = TextAlign.Center)
                    }
                }

                // التفسير بعد الإجابة
                if (selected != -1) {
                    Spacer(Modifier.height(10.dp))
                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF332E4E))) {
                        Column(Modifier.padding(12.dp)) {
                            Text(
                                if (selected == question.correctIndex) "✅ إجابة صحيحة!" else "❌ إجابة خاطئة",
                                color = if (selected == question.correctIndex) Color(0xFF81C784) else Color(0xFFEF9A9A),
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(4.dp))
                            Text("💡 ${question.explanation}", color = Color(0xFFE8EAF6), fontSize = 13.sp)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = {
                            SoundManager.play(SoundManager.Sfx.WHOOSH)
                            selected = -1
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
        }

        // قصاصات عند الإجابة الصحيحة
        ConfettiOverlay(trigger = confettiTrigger)
    }

    // مشهد النتيجة
    if (phase == "result") {
        val passed = hearts > 0
        val xpGain = score
        val coinsGain = score / 2
        LaunchedEffect(Unit) {
            if (passed) {
                SoundManager.play(SoundManager.Sfx.WIN)
                onFinishedStage(currentStage, xpGain, coinsGain)
            } else {
                SoundManager.play(SoundManager.Sfx.LOSE)
            }
        }
        Box(Modifier.fillMaxSize().animatedGameBackground()) {
            Column(
                Modifier.fillMaxSize().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(if (passed) "🎉 أحسنت!" else "💔 حاول من جديد", fontSize = 40.sp)
                Spacer(Modifier.height(12.dp))
                Text("نتيجتك: $score ⭐", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text("القلوب المتبقية: ${"❤️".repeat(hearts.coerceAtLeast(0))}", fontSize = 20.sp)
                Spacer(Modifier.height(16.dp))
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1C2640))) {
                    Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("📘 ملخص الدرس:", color = Color(0xFF9FA8DA), fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(6.dp))
                        Text(lesson?.summary ?: "", color = Color.White, fontSize = 14.sp, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(8.dp))
                        Text("🔑 ${lesson?.keyTerms?.joinToString(" • ")}", color = Color(0xFFFFD54F), fontSize = 12.sp, textAlign = TextAlign.Center)
                    }
                }
                Spacer(Modifier.height(24.dp))
                Button(
                    onClick = {
                        SoundManager.play(SoundManager.Sfx.CLICK)
                        phase = "map"
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C4DFF)),
                    modifier = Modifier.fillMaxWidth().height(54.dp)
                ) { Text("↩ رجوع إلى الخريطة") }
            }
            ConfettiOverlay(trigger = if (passed) 1 else 0)
        }
        return
    }
}

