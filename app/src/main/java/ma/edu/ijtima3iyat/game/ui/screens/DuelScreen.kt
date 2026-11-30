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
 * نمط التحدي بين لاعبين (نفس الجهاز): 10 أسئلة، يتبادلان الدور
 * لاعب 1 (أحمر) مقابل لاعب 2 (أزرق) — من يجيب أكثر يفوز!
 */
@Composable
fun DuelScreen(onExit: () -> Unit, onFinished: (winner: Int) -> Unit) {
    var phase by remember { mutableStateOf("intro") }   // intro | play | result
    val questions by remember { mutableStateOf(QuestionBank.randomQuiz(10).withShuffledChoices()) }
    var index by remember { mutableIntStateOf(0) }
    var p1Score by remember { mutableIntStateOf(0) }
    var p2Score by remember { mutableIntStateOf(0) }
    var selected by remember { mutableStateOf(-1) }
    var confettiTrigger by remember { mutableIntStateOf(0) }
    var shakeFlag by remember { mutableStateOf(false) }
    var timeLeft by remember { mutableIntStateOf(15) }

    // أسماء اللاعبين (قابلة للإدخال قبل البدء، مع افتراضات واضحة)
    var p1Name by remember { mutableStateOf("") }
    var p2Name by remember { mutableStateOf("") }
    fun name1(): String = p1Name.trim().ifEmpty { "اللاعب 1" }
    fun name2(): String = p2Name.trim().ifEmpty { "اللاعب 2" }

    // اللاعب الحالي: الأسئلة الزوجية للاعب 1 والفردية للاعب 2
    val currentPlayer = if (index % 2 == 0) 1 else 2
    val currentName = if (currentPlayer == 1) name1() else name2()
    val playerColor = if (currentPlayer == 1) Color(0xFFEF5350) else Color(0xFF42A5F5)

    if (phase == "intro") {
        Column(
            Modifier.fillMaxSize().animatedGameBackground().verticalScroll(rememberScrollState()).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text("⚔️ تحدي اللاعبين", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            Text(
                "لاعبان على نفس الجهاز: يتناوبان على 10 أسئلة\nالأفضل إجابةً يفوز! اكتبا أسماءكما:",
                color = Color(0xFFB0BEC5), textAlign = TextAlign.Center, fontSize = 14.sp
            )
            Spacer(Modifier.height(26.dp))

            // إدخال اسم اللاعب الأول
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1C2640)), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    Text("🔴 اللاعب الأول", color = Color(0xFFEF5350), fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(
                        value = p1Name,
                        onValueChange = { if (it.length <= 14) p1Name = it },
                        placeholder = { Text("اكتب اسمك هنا", color = Color(0xFF8A93B8), fontSize = 14.sp) },
                        singleLine = true,
                        textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 16.sp, textAlign = TextAlign.Center),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFFEF5350),
                            unfocusedBorderColor = Color(0xFF5A2A35),
                            cursorColor = Color(0xFFEF5350),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            Spacer(Modifier.height(12.dp))

            // إدخال اسم اللاعب الثاني
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1C2640)), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    Text("🔵 اللاعب الثاني", color = Color(0xFF42A5F5), fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(
                        value = p2Name,
                        onValueChange = { if (it.length <= 14) p2Name = it },
                        placeholder = { Text("اكتب اسمك هنا", color = Color(0xFF8A93B8), fontSize = 14.sp) },
                        singleLine = true,
                        textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 16.sp, textAlign = TextAlign.Center),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFF42A5F5),
                            unfocusedBorderColor = Color(0xFF2A3A65),
                            cursorColor = Color(0xFF42A5F5),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            Spacer(Modifier.height(24.dp))

            Button(
                onClick = {
                    SoundManager.play(SoundManager.Sfx.START)
                    phase = "play"
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C4DFF)),
                modifier = Modifier.fillMaxWidth().height(60.dp)
            ) {
                Text(
                    "⚔️ ابدأ المبارزة: ${name1()} ضد ${name2()}!",
                    fontSize = 17.sp, maxLines = 1
                )
            }
            Spacer(Modifier.height(16.dp))
            TextButton(onClick = onExit) { Text("⬅ رجوع", color = Color(0xFF9FA8DA)) }
        }
        return
    }

    if (phase == "result") {
        val winner = when {
            p1Score > p2Score -> 1
            p2Score > p1Score -> 2
            else -> 0   // تعادل
        }
        val winnerName = when (winner) {
            1 -> name1()
            2 -> name2()
            else -> "لا أحد"
        }
        LaunchedEffect(Unit) {
            SoundManager.play(if (winner != 0) SoundManager.Sfx.WIN else SoundManager.Sfx.TURN)
            onFinished(winner)
        }
        Box(Modifier.fillMaxSize().animatedGameBackground()) {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    when (winner) {
                        1 -> "🏆 فاز $winnerName!"
                        2 -> "🏆 فاز $winnerName!"
                        else -> "🤝 تعادل!"
                    },
                    fontSize = 30.sp, fontWeight = FontWeight.Bold,
                    color = if (winner == 1) Color(0xFFEF5350) else if (winner == 2) Color(0xFF42A5F5) else Color.White,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(16.dp))
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1C2640))) {
                    Row(Modifier.padding(20.dp), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${name1()} 🔴", color = Color(0xFFEF5350), fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1)
                            Text("$p1Score ⭐", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        }
                        Text("—", color = Color(0xFF9FA8DA))
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${name2()} 🔵", color = Color(0xFF42A5F5), fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1)
                            Text("$p2Score ⭐", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Spacer(Modifier.height(30.dp))
                Button(
                    onClick = { SoundManager.play(SoundManager.Sfx.CLICK); onExit() },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00BFA5)),
                    modifier = Modifier.fillMaxWidth().height(54.dp)
                ) { Text("⬅ رجوع للقائمة") }
            }
            ConfettiOverlay(trigger = 1)
        }
        return
    }

    // ==== اللعب ====
    val q = questions.getOrNull(index)
    if (q == null) { phase = "result"; return }

    // بانر تبديل الدور: يحجب السؤال حتى لا يراه الخصم قبل دوره
    var showTurnBanner by remember { mutableStateOf(true) }
    LaunchedEffect(index) {
        showTurnBanner = true
        SoundManager.play(SoundManager.Sfx.TURN)
        delay(1600)
        showTurnBanner = false
    }
    // مؤقت السؤال يبدأ بعد اختفاء البانر
    LaunchedEffect(showTurnBanner, index) {
        if (!showTurnBanner) {
            timeLeft = 15
            while (timeLeft > 0 && selected == -1) {
                delay(1000)
                timeLeft--
                if (timeLeft in 1..5) SoundManager.play(SoundManager.Sfx.TICK)
            }
            if (timeLeft == 0 && selected == -1) {
                selected = -2
                shakeFlag = true
                SoundManager.play(SoundManager.Sfx.WRONG)
            }
        }
    }
    if (phase == "play" && showTurnBanner) {
        Box(Modifier.fillMaxSize().animatedGameBackground()) {
            Column(
                Modifier.fillMaxSize().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(if (currentPlayer == 1) "🔴" else "🔵", fontSize = 70.sp)
                Spacer(Modifier.height(12.dp))
                Text(
                    "سؤال ${index + 1} من 10",
                    color = Color(0xFF9FA8DA), fontSize = 16.sp
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "دور $currentName",
                    color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    "أمرِر الجهاز إلى $currentName${if (currentPlayer == 1) " 🔴" else " 🔵"}",
                    color = playerColor, fontSize = 17.sp, textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(30.dp))
                CircularProgressIndicator(color = Color(0xFF00BFA5))
            }
        }
        return
    }

    Box(Modifier.fillMaxSize().animatedGameBackground()) {
        Column(
            Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // شريط النقاط
            Row(
                Modifier.fillMaxWidth().background(Color(0x33000000)).padding(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("🔴 ${name1()}: $p1Score", color = Color(0xFFEF5350), fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1)
                Spacer(Modifier.weight(1f))
                Text("${index + 1}/10", color = Color.White)
                Spacer(Modifier.weight(1f))
                Text("$p2Score :${name2()} 🔵", color = Color(0xFF42A5F5), fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1)
            }
            Spacer(Modifier.height(10.dp))
            TimerBar(timeLeft, 15)
            Spacer(Modifier.height(14.dp))

            // بانر الدور
            Card(
                colors = CardDefaults.cardColors(containerColor = playerColor),
                modifier = Modifier.fillMaxWidth().pulse(1f, 1.03f, 1400)
            ) {
                Text(
                    "🎯 دور $currentName${if (currentPlayer == 1) " 🔴" else " 🔵"}",
                    color = Color.White, fontWeight = FontWeight.Bold,
                    fontSize = 18.sp, textAlign = TextAlign.Center,
                    modifier = Modifier.padding(10.dp)
                )
            }
            Spacer(Modifier.height(14.dp))

            QuestionCard(q.prompt, "${q.component.label} • ${q.lessonName}")
            Spacer(Modifier.height(18.dp))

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
                            if (currentPlayer == 1) p1Score += 20 else p2Score += 20
                            SoundManager.play(SoundManager.Sfx.CORRECT)
                            confettiTrigger++
                        } else {
                            shakeFlag = true
                            SoundManager.play(SoundManager.Sfx.WRONG)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = bg),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 5.dp)
                        .height(54.dp)
                        .shake(shakeFlag && selected == i && i != q.correctIndex)
                ) { Text(choice, color = Color.White, fontSize = 15.sp, textAlign = TextAlign.Center) }
            }

            if (selected != -1) {
                Spacer(Modifier.height(8.dp))
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF332E4E))) {
                    Column(Modifier.padding(12.dp)) {
                        val ok = selected == q.correctIndex
                        Text(
                            when {
                                selected == -2 -> "⏰ انتهى الوقت! الصحيح: ${q.choices[q.correctIndex]}"
                                ok -> "✅ نقطة لـ$currentName!"
                                else -> "❌ إجابة خاطئة. الصحيح: ${q.choices[q.correctIndex]}"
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
                        shakeFlag = false
                        if (index + 1 >= questions.size) phase = "result" else index++
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00BFA5)),
                    modifier = Modifier.fillMaxWidth().height(52.dp)
                ) {
                    Text(
                        if (index + 1 >= questions.size) "🏁 النتيجة النهائية"
                        else "دور ${if (currentPlayer == 1) name2() else name1()} ➡",
                        fontSize = 16.sp, maxLines = 1
                    )
                }
                Spacer(Modifier.height(20.dp))
            }
        }
        ConfettiOverlay(trigger = confettiTrigger)
    }
}
