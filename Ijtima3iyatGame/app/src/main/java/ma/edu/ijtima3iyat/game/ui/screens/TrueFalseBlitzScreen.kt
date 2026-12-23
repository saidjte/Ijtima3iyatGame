package ma.edu.ijtima3iyat.game.ui.screens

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
 * نمط البرق (صح/خطأ): 12 عبارة، 7 ثوان لكل واحدة، سرعة وانفعال!
 * زرّان كبيران: ✔ صحيح / ✖ خطأ
 */
@Composable
fun TrueFalseBlitzScreen(
    onExit: () -> Unit,
    onFinished: (score: Int, correct: Int, xp: Int, coins: Int, bestStreak: Int) -> Unit
) {
    var phase by remember { mutableStateOf("intro") }  // intro | play | result
    val statements by remember { mutableStateOf(QuestionBank.randomTrueFalse(12)) }
    var index by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var correct by remember { mutableIntStateOf(0) }
    var answered by remember { mutableStateOf<Int?>(null) }
    var timeLeft by remember { mutableIntStateOf(7) }
    var confettiTrigger by remember { mutableIntStateOf(0) }
    var shakeFlag by remember { mutableStateOf(false) }
    var combo by remember { mutableIntStateOf(0) }
    var bestCombo by remember { mutableIntStateOf(0) }

    if (phase == "intro") {
        Column(
            Modifier.fillMaxSize().animatedGameBackground().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text("🚀 وضع البرق", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text("كن أسرع من البرق.", color = Color(0xFFB0BEC5), textAlign = TextAlign.Center)
            Spacer(Modifier.height(14.dp))
            // v2.5: شرائط أرقام بنفس نمط بطاقات الأنماط
            FactsRow(listOf("12 عبارة", "7 ثوانٍ للعبارة", "${QuestionBank.trueFalse.size} عبارة بالبنك"))
            Spacer(Modifier.height(28.dp))
            Button(
                onClick = { SoundManager.play(SoundManager.Sfx.START); phase = "play" },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF7043)),
                modifier = Modifier.fillMaxWidth().height(60.dp)
            ) { Text("⚡ ابدأ البرق!", fontSize = 18.sp) }
            Spacer(Modifier.height(16.dp))
            TextButton(onClick = onExit) { Text("⬅ رجوع", color = Color(0xFF9FA8DA)) }
        }
        return
    }

    if (phase == "result") {
        val xpGain = score
        LaunchedEffect(Unit) {
            SoundManager.play(if (correct >= 8) SoundManager.Sfx.WIN else SoundManager.Sfx.LOSE)
            if (correct >= 8) SoundManager.vibrateVictory() else SoundManager.vibrate(100)
        }
        Box(Modifier.fillMaxSize().animatedGameBackground()) {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                val stars = when {
                    correct >= 11 -> 5
                    correct >= 9 -> 4
                    correct >= 8 -> 3
                    correct >= 6 -> 2
                    else -> 1
                }
                ResultBoard(
                    emoji = if (correct >= 10) "🔥" else if (correct >= 6) "⚡" else "🐢",
                    title = if (correct >= 10) "أسرع من البرق!" else if (correct >= 6) "أداء جيد" else "حاول مجدداً",
                    subtitle = "صحيحة: $correct من 12 عبارة",
                    stars = stars,
                    stats = listOf(
                        "$score" to "النقاط",
                        "$correct/12" to "إجابات صحيحة",
                        "$xpGain" to "مكسب الخبرة XP",
                        "$bestCombo" to "أفضل كومبو"
                    ),
                    success = correct >= 8,
                    primaryLabel = "💾 احتسب النتائج والرجوع",
                    onPrimary = {
                        SoundManager.play(SoundManager.Sfx.CLICK)
                        onFinished(score, correct, xpGain, xpGain / 2, bestCombo)
                    },
                    shareText = "🚀 مغامرة الاجتماعيات — وضع البرق\n" +
                        "حكمت على $correct/12 عبارة صحيحة ونلت $score نقطة ⚡\n" +
                        "أفضل كومبو: $bestCombo\nجرّب التطبيق: مغامرة الاجتماعيات — السنة الثالثة إعدادي"
                )
            }
            ConfettiOverlay(trigger = if (correct >= 8) 1 else 0)
        }
        return
    }

    // ==== اللعب ====
    val q = statements.getOrNull(index)
    if (q == null) { phase = "result"; return }

    LaunchedEffect(index) {
        timeLeft = 7
        while (timeLeft > 0 && answered == null) {
            delay(1000)
            timeLeft--
            if (timeLeft in 1..3) SoundManager.play(SoundManager.Sfx.TICK)
        }
        if (timeLeft == 0 && answered == null) {
            answered = -1
            shakeFlag = true
            SoundManager.play(SoundManager.Sfx.WRONG); SoundManager.vibrate(60)
        }
    }

    Box(Modifier.fillMaxSize().animatedGameBackground()) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("🚀 ${index + 1}/12", color = Color.White, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                if (combo >= 3) Text("🔥 $combo كومبو!", color = Color(0xFFFF7043), fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                Text("⭐ $score", color = Color(0xFFFFD54F), fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(8.dp))
            TimerBar(timeLeft, 7)
            Spacer(Modifier.height(20.dp))

            QuestionCard(q.prompt, "${q.component.label} • صح أم خطأ؟")
            Spacer(Modifier.height(28.dp))

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Button(
                    onClick = {
                        if (answered != null) return@Button
                        answered = 0
                        if (q.correctIndex == 0) {  // صحيح
                            score += 10 + (timeLeft * 2)
                            correct++; combo++
                            bestCombo = maxOf(bestCombo, combo)
                            SoundManager.play(SoundManager.Sfx.CORRECT)
                            confettiTrigger++
                        } else {
                            combo = 0
                            shakeFlag = true
                            SoundManager.play(SoundManager.Sfx.WRONG); SoundManager.vibrate(60)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32)),
                    modifier = Modifier.weight(1f).height(90.dp).shake(shakeFlag && answered == 0 && q.correctIndex != 0)
                ) { Text("✔ صحيح", fontSize = 22.sp, fontWeight = FontWeight.Bold) }
                Button(
                    onClick = {
                        if (answered != null) return@Button
                        answered = 1
                        if (q.correctIndex == 1) {  // خطأ
                            score += 10 + (timeLeft * 2)
                            correct++; combo++
                            bestCombo = maxOf(bestCombo, combo)
                            SoundManager.play(SoundManager.Sfx.CORRECT)
                            confettiTrigger++
                        } else {
                            combo = 0
                            shakeFlag = true
                            SoundManager.play(SoundManager.Sfx.WRONG); SoundManager.vibrate(60)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC62828)),
                    modifier = Modifier.weight(1f).height(90.dp).shake(shakeFlag && answered == 1 && q.correctIndex != 1)
                ) { Text("✖ خطأ", fontSize = 22.sp, fontWeight = FontWeight.Bold) }
            }

            if (answered != null) {
                Spacer(Modifier.height(20.dp))
                val ok = answered == q.correctIndex
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF332E4E))) {
                    Column(Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            when {
                                answered == -1 -> "⏰ انتهى الوقت! الجواب: ${if (q.correctIndex == 0) "صحيح" else "خطأ"}"
                                ok -> "✅ ممتاز! +${10 + timeLeft * 2}⭐"
                                else -> "❌ ليس صواباً. الصحيح: ${if (q.correctIndex == 0) "صحيح" else "خطأ"}"
                            },
                            color = if (ok) Color(0xFF81C784) else Color(0xFFEF9A9A),
                            fontWeight = FontWeight.Bold, fontSize = 16.sp
                        )
                        Spacer(Modifier.height(6.dp))
                        Text("💡 ${q.explanation}", color = Color(0xFFE8EAF6), fontSize = 13.sp, textAlign = TextAlign.Center)
                    }
                }
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = {
                        SoundManager.play(SoundManager.Sfx.WHOOSH)
                        answered = null
                        shakeFlag = false
                        if (index + 1 >= statements.size) phase = "result" else index++
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00BFA5)),
                    modifier = Modifier.fillMaxWidth().height(52.dp)
                ) { Text(if (index + 1 >= statements.size) "🏁 النتيجة" else "التالية ➡", fontSize = 16.sp) }
            }
        }
        ConfettiOverlay(trigger = confettiTrigger)
    }
}
