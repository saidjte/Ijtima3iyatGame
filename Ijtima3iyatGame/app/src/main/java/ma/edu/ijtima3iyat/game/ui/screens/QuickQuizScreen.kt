package ma.edu.ijtima3iyat.game.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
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
 * نمط التحدي السريع v2.3 — أكثر تشويقاً وحماساً:
 * 1) مضاعف المتتالية: كل متتالية ≥2 تضاعف مكافأة السرعة (🔥 x2/x3...) حتى x5
 * 2) لافتة حماسية عابرة عند المحطات (متتالية 3/5/8، منتصف الطريق، آخر سؤال)
 * 3) مؤقت متوهج: ينبض ويتحول للأحمر في الثواني الأخيرة + عدّاد ثوانٍ رقمي
 * 4) بطاقة تغذية راجعة تُظهر مكاسب النقاط تفصيلاً (سرعة + متتالية)
 * 5) النتيجة: نسبة الدقة + أفضل متتالية بشكل بارز
 */
@Composable
fun QuickQuizScreen(
    onExit: () -> Unit,
    onFinished: (score: Int, xp: Int, coins: Int, bestStreak: Int) -> Unit
) {
    var phase by remember { mutableStateOf("setup") }   // setup | play | result
    var componentSel by remember { mutableStateOf<Component?>(null) }
    var quiz by remember { mutableStateOf(listOf<Question>()) }
    var qIndex by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var correctCount by remember { mutableIntStateOf(0) }
    var selected by remember { mutableStateOf(-1) }
    var timeLeft by remember { mutableIntStateOf(20) }
    var confettiTrigger by remember { mutableIntStateOf(0) }
    var shakeFlag by remember { mutableStateOf(false) }
    var streak by remember { mutableIntStateOf(0) }
    var bestStreak by remember { mutableIntStateOf(0) }
    // v2.3: تفاصيل آخر إجابة + لافتة حماسية عابرة
    var lastGain by remember { mutableStateOf("") }
    var banner by remember { mutableStateOf("") }

    if (phase == "setup") {
        Column(
            Modifier.fillMaxSize().animatedGameBackground().verticalScroll(rememberScrollState()).padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("⚡ التحدي السريع", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text("15 سؤالاً • 20 ثانية للسؤال\nاختر المكون الذي تريد التدرّب عليه:", color = Color(0xFFB0BEC5), textAlign = TextAlign.Center)
            Spacer(Modifier.height(28.dp))
            listOf(
                Triple("📜", "التاريخ", Component.HISTORY),
                Triple("🌍", "الجغرافيا", Component.GEOGRAPHY),
                Triple("🤝", "التربية على المواطنة", Component.CITIZENSHIP),
                Triple("🎲", "الكل (عشوائي)", null as Component?)
            ).forEach { (emoji, name, comp) ->
                // v2.5: بطاقة اختيار المكون = GameCard الموحّدة (نفس نمط بطاقات الأنماط)
                GameCard(
                    emoji = emoji,
                    title = name,
                    desc = if (comp != null) "أسئلة ${name} — تدرّب على مكونك"
                    else "أسئلة من كل المكونات مخلوطة عشوائياً",
                    facts = listOf(
                        if (comp != null) "${QuestionBank.byComponent(comp).size} سؤالاً"
                        else "${QuestionBank.allQuestions.size} سؤالاً"
                    ),
                    gradient = when (comp) {
                        Component.HISTORY -> listOf(Color(0xFF7C4DFF), Color(0xFF3949AB))
                        Component.GEOGRAPHY -> listOf(Color(0xFF00BFA5), Color(0xFF00695C))
                        Component.CITIZENSHIP -> listOf(Color(0xFFAB47BC), Color(0xFF6A1B9A))
                        else -> listOf(Color(0xFFFFD54F), Color(0xFFB388FF))
                    },
                    onClick = {
                        SoundManager.play(SoundManager.Sfx.START)
                        componentSel = comp
                        quiz = QuestionBank.randomQuiz(15, comp).withShuffledChoices()
                        qIndex = 0; score = 0; correctCount = 0; streak = 0
                        phase = "play"
                    }
                )
                Spacer(Modifier.height(6.dp))
            }
            Spacer(Modifier.height(20.dp))
            TextButton(onClick = onExit) { Text("⬅ رجوع", color = Color(0xFF9FA8DA)) }
        }
        return
    }

    if (phase == "result") {
        val xpGain = score
        val coinsGain = score / 2
        LaunchedEffect(Unit) {
            SoundManager.play(if (correctCount >= 8) SoundManager.Sfx.WIN else SoundManager.Sfx.LOSE)
            if (correctCount >= 8) SoundManager.vibrateVictory() else SoundManager.vibrate(100)
        }
        Box(Modifier.fillMaxSize().animatedGameBackground()) {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                val stars = when {
                    correctCount >= 13 -> 5
                    correctCount >= 11 -> 4
                    correctCount >= 8 -> 3
                    correctCount >= 5 -> 2
                    else -> 1
                }
                val accuracy = (correctCount * 100 / 15)
                ResultBoard(
                    emoji = if (correctCount >= 13) "🏆" else if (correctCount >= 8) "⚡" else "💪",
                    title = when {
                        correctCount >= 13 -> "أداء مذهل!"
                        correctCount >= 8 -> "أحسنت!"
                        correctCount >= 5 -> "بداية قوية"
                        else -> "حاول مجدداً"
                    },
                    subtitle = "صحيحة: $correctCount من 15 سؤالاً — دقة $accuracy%",
                    stars = stars,
                    stats = listOf(
                        "$score" to "النقاط",
                        "$accuracy%" to "نسبة الدقة",
                        "$bestStreak" to "أفضل متتالية",
                        "$xpGain" to "مكسب الخبرة XP"
                    ),
                    success = correctCount >= 8,
                    primaryLabel = "💾 احتسب النتائج والرجوع",
                    onPrimary = {
                        SoundManager.play(SoundManager.Sfx.CLICK)
                        onFinished(score, xpGain, coinsGain, bestStreak)
                    },
                    shareText = "⚡ مغامرة الاجتماعيات — التحدي السريع\n" +
                        "أجبت عن $correctCount/15 إجابة صحيحة ونلت $score نقطة 🔥\n" +
                        "أفضل متتالية: $bestStreak\nجرّب التطبيق: مغامرة الاجتماعيات — السنة الثالثة إعدادي"
                )
            }
            ConfettiOverlay(trigger = if (correctCount >= 8) 1 else 0)
        }
        return
    }

    // ==== اللعب ====
    val q = quiz.getOrNull(qIndex)
    if (q == null) { phase = "result"; return }

    // v2.3: لافتة حماسية عابرة (محطات المتتالية والمنتصف والنهاية)
    LaunchedEffect(banner) {
        if (banner.isNotEmpty()) { delay(1500); banner = "" }
    }

    LaunchedEffect(qIndex) {
        timeLeft = 20
        while (timeLeft > 0 && selected == -1) {
            delay(1000)
            timeLeft--
            if (timeLeft in 1..5) SoundManager.play(SoundManager.Sfx.TICK)
        }
        if (timeLeft == 0 && selected == -1) {
            selected = -2 // انتهى الوقت
            shakeFlag = true
            SoundManager.play(SoundManager.Sfx.WRONG)
        }
    }

    Box(Modifier.fillMaxSize().animatedGameBackground()) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // v2.3: لافتة حماسية عابرة فوق الرأس
            if (banner.isNotEmpty()) {
                Text(
                    banner,
                    color = Color(0xFFFFD54F), fontSize = 16.sp, fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
                        .background(Color(0xFF332E4E), androidx.compose.foundation.shape.RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                )
                Spacer(Modifier.height(6.dp))
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("⚡ ${qIndex + 1}/15", color = Color.White, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                if (streak >= 2) Text("🔥 $streak متتالية x${streak.coerceAtMost(5)}!", color = Color(0xFFFF7043), fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                Text("⭐ $score", color = Color(0xFFFFD54F), fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(10.dp))
            // v2.3: مؤقت متوهج — ينبض ويتحول للأحمر مع عدّاد رقمي في الثواني الأخيرة
            val urgent = timeLeft <= 5
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(Modifier.weight(1f)) { TimerBar(timeLeft, 20) }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(if (urgent) 44.dp else 36.dp)
                        .then(if (urgent) Modifier.pulse() else Modifier)
                        .background(
                            if (urgent) Color(0xFFC62828) else Color(0xFF26304E),
                            androidx.compose.foundation.shape.RoundedCornerShape(50)
                        )
                ) {
                    Text("$timeLeft", color = Color.White, fontSize = if (urgent) 18.sp else 14.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
            Spacer(Modifier.height(16.dp))

            QuestionCard(q.prompt, "${q.component.label} • ${q.lessonName} • ${q.difficulty.label}")
            Spacer(Modifier.height(20.dp))

            q.choices.forEachIndexed { i, choice ->
                val isCorrect = i == q.correctIndex
                val bg = when {
                    selected == -1 || selected == -2 -> Color(0xFF283593)
                    i == selected && isCorrect -> Color(0xFF2E7D32)
                    i == selected && !isCorrect -> Color(0xFFC62828)
                    isCorrect && selected >= 0 -> Color(0xFF2E7D32)
                    else -> Color(0xFF283593)
                }
                Button(
                    onClick = {
                        if (selected != -1) return@Button
                        selected = i
                        if (isCorrect) {
                            // v2.3: مكافأة سرعة مضاعفة بالمتتالية (حتى x5) + سطر تفصيلي
                            // المضاعف بقيمة المتتالية الجديدة (بعد هذه الإجابة الصحيحة) — يطابق المعروض
                            val base = q.difficulty.xp
                            val speed = if (timeLeft >= 15) 5 else 0
                            val mult = (streak + 1).coerceIn(1, 5)
                            val bonus = speed * mult
                            val total = base + bonus
                            score += total
                            lastGain = if (bonus > 0) "+$base أساس + $bonus سرعة (x$mult متتالية)" else "+$base نقطة"
                            correctCount++
                            streak++
                            bestStreak = maxOf(bestStreak, streak)
                            SoundManager.play(SoundManager.Sfx.CORRECT)
                            confettiTrigger++
                            // v2.3: لافتات المحطات الحماسية
                            banner = when {
                                streak >= 8 -> "🔥🔥 $streak متتالية! أنت عاصفة لا تُوقف!"
                                streak == 5 -> "🔥 $streak متتالية متتالية! واصل التألق!"
                                streak == 3 -> "⚡ $streak متتالية — الإيقاع يتصاعد!"
                                correctCount == 8 -> "🏁 منتصف الطريق بثبات — نحو القمة!"
                                else -> ""
                            }
                        } else {
                            streak = 0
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
                        .shake(shakeFlag && selected == i && i != q.correctIndex)
                ) {
                    // v1.8: النص الطويل يلتف على أسطر — لا اختفاء
                    Text(
                        choice, color = Color.White, fontSize = 15.5.sp, textAlign = TextAlign.Center,
                        lineHeight = 21.sp, modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (selected != -1) {
                Spacer(Modifier.height(8.dp))
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF332E4E))) {
                    Column(Modifier.padding(12.dp)) {
                        val ok = selected == q.correctIndex
                        Text(
                            when {
                                selected == -2 -> "⏰ انتهى الوقت! الصحيح: ${q.choices[q.correctIndex]}"
                                ok -> "✅ صحيح! +${q.difficulty.xp}⭐ $lastGain"
                                else -> "❌ خطأ. الصحيح: ${q.choices[q.correctIndex]}"
                            },
                            color = if (ok) Color(0xFF81C784) else Color(0xFFEF9A9A),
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
                        if (qIndex + 1 >= quiz.size) phase = "result" else qIndex++
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00BFA5)),
                    modifier = Modifier.fillMaxWidth().height(52.dp)
                ) { Text(if (qIndex + 1 >= quiz.size) "🏁 النتيجة" else "التالي ➡", fontSize = 16.sp) }
            }
        }
        ConfettiOverlay(trigger = confettiTrigger)
    }
}
