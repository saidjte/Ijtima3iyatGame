package ma.edu.ijtima3iyat.game.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ma.edu.ijtima3iyat.game.audio.SoundManager
import ma.edu.ijtima3iyat.game.data.*
import ma.edu.ijtima3iyat.game.ui.*

/**
 * صفحة الإعدادات: الأصوات، الاهتزاز، إعادة تعيين التقدم
 * + بوابة إلى صفحة «حول»
 */
@Composable
fun SettingsScreen(
    player: PlayerState,
    onReset: () -> Unit,
    onExit: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var soundOn by remember { mutableStateOf(GameRepository.soundOn(context)) }
    var vibrateOn by remember { mutableStateOf(GameRepository.vibrateOn(context)) }
    var confirmReset by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .animatedGameBackground()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("⚙️ الإعدادات", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text("اضبط تجربتك كما يناسبك", color = Color(0xFF9FA8DA), fontSize = 13.sp)
        Spacer(Modifier.height(20.dp))

        // ===== بطاقة: الصوت والاهتزاز =====
        SettingsCard(title = "🔊 الصوت والاهتزاز") {
            ToggleRow(
                icon = "🎵",
                title = "المؤثرات الصوتية",
                desc = "أصوات الإجابات والفوز والنقر",
                checked = soundOn,
                onToggle = {
                    soundOn = it
                    GameRepository.setSoundOn(context, it)
                    if (it) SoundManager.play(SoundManager.Sfx.CLICK)
                }
            )
            ToggleRow(
                icon = "📳",
                title = "الاهتزاز",
                desc = "اهتزاز خفيف عند الخطأ والنصر",
                checked = vibrateOn,
                onToggle = {
                    vibrateOn = it
                    GameRepository.setVibrateOn(context, it)
                    if (it) SoundManager.vibrate(50)
                }
            )
        }

        Spacer(Modifier.height(14.dp))

        // ===== بطاقة: إعادة تعيين التقدم =====
        SettingsCard(title = "🔄 التقدم") {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("إعادة تعيين التقدم", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "يمحو النقاط (${player.xp} ⭐) والعملات (${player.coins} 🪙) والمراحل (${player.adventureStage - 1}/35) وكل السجلات — لا رجوع فيه.",
                        color = Color(0xFF9FA8DA), fontSize = 12.sp
                    )
                }
                Spacer(Modifier.width(12.dp))
                if (!confirmReset) {
                    Button(
                        onClick = {
                            SoundManager.play(SoundManager.Sfx.WRONG)
                            confirmReset = true
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC62828)),
                        modifier = Modifier.height(48.dp)
                    ) { Text("محو الكل", fontSize = 13.sp) }
                }
            }
            if (confirmReset) {
                Spacer(Modifier.height(10.dp))
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF3A1C2E)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Text(
                            "⚠️ متأكد؟ سيُمحى كل تقدمك نهائياً ولا يمكن استرجاعه.",
                            color = Color(0xFFEF9A9A), fontSize = 13.sp, fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = {
                                    SoundManager.play(SoundManager.Sfx.GAMEOVER)
                                    onReset()
                                    confirmReset = false
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC62828)),
                                modifier = Modifier.weight(1f).height(46.dp)
                            ) { Text("نعم، امحه", fontSize = 13.sp) }
                            OutlinedButton(
                                onClick = { confirmReset = false },
                                modifier = Modifier.weight(1f).height(46.dp)
                            ) { Text("تراجع", fontSize = 13.sp, color = Color(0xFFB0BEC5)) }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        Button(
            onClick = onExit,
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C4DFF)),
            modifier = Modifier.fillMaxWidth().height(54.dp)
        ) { Text("⬅ رجوع", fontSize = 16.sp) }
    }
}

/** بطاقة قسم داخل الإعدادات */
@Composable
private fun SettingsCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1C2640)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(title, color = Color(0xFFFFD54F), fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

/** صف مفتاح تبديل (سويتش) */
@Composable
private fun ToggleRow(
    icon: String,
    title: String,
    desc: String,
    checked: Boolean,
    onToggle: (Boolean) -> Unit
) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(icon, fontSize = 22.sp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Text(desc, color = Color(0xFF9FA8DA), fontSize = 11.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onToggle,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color(0xFFFFD54F),
                checkedTrackColor = Color(0xFF00BFA5),
                uncheckedTrackColor = Color(0xFF2A3350)
            )
        )
    }
}

/**
 * صفحة «حول»: المؤسسة، الفكرة والتطوير، نبذة عن التطبيق
 */
@Composable
fun AboutScreen(onExit: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .animatedGameBackground()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("🎓", fontSize = 60.sp, modifier = Modifier.pulse(1f, 1.1f, 1200))
        Text("مغامرة الاجتماعيات", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Text("الإصدار 2.0 — أرخبيل الجزر", color = Color(0xFF9FA8DA), fontSize = 13.sp)
        Spacer(Modifier.height(20.dp))

        // نبذة عن التطبيق
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1C2640)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(16.dp)) {
                Text("📱 نبذة عن التطبيق", color = Color(0xFFFFD54F), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text(
                    "تطبيق تعليمي تفاعلي لتلاميذ السنة الثالثة من التعليم الثانوي الإعدادي، " +
                    "يحوّل ملخصات دروس الاجتماعيات (تاريخ، جغرافيا، تربية على المواطنة) إلى مغامرات لعوب: " +
                    "نمط المغامرة أرخبيل من 4 جزر (التاريخ 11 مرحلة، الجغرافيا 12، التربية على المواطنة 12، والتعايش الذي يجمع المكونات الثلاثة في مراحل مركّبة)، كل مرحلة درس ومستوياتها محاوره، وأسئلة كل مستوى مستخرجة من درس محوره دون تكرار؛ مع التحدي السريع، وضع البرق صح/خطأ، مبارزة لاعبين، مطابقة المصطلحات، ونمط المراجعة ببنية الدروس الكاملة باحترام اتجاه الكتابة العربية. " +
                    "كل سؤال يعرض تفسيراً تربوياً بعد الإجابة، والتقدم (النقاط والمستوى والعملات) محفوظ تلقائياً على الجهاز.",
                    color = Color(0xFFE8EAF6), fontSize = 13.sp, lineHeight = 22.sp, textAlign = TextAlign.Start
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        // المؤسسة
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1C2640)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("🏫 المؤسسة", color = Color(0xFFFFD54F), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text(
                    "الثانوية الإعدادية عبد الكريم الخطابي",
                    color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center
                )
                Text(
                    "Lycée collégiale ABDELKRIM EL KHATTABI",
                    color = Color(0xFF9FA8DA), fontSize = 12.sp, textAlign = TextAlign.Center
                )
            }
                Spacer(Modifier.height(10.dp))
                // v1.6: زر الموقع الرسمي للمؤسسة
                val ctx = androidx.compose.ui.platform.LocalContext.current
                OutlinedButton(
                    onClick = {
                        SoundManager.play(SoundManager.Sfx.CLICK)
                        try {
                            ctx.startActivity(
                                android.content.Intent(
                                    android.content.Intent.ACTION_VIEW,
                                    android.net.Uri.parse("https://abdelkrimelkhattabisafi.blogspot.com")
                                )
                            )
                        } catch (_: android.content.ActivityNotFoundException) {
                            // لا متصفح متوفر على الجهاز: نتجاهل بهدوء
                        }
                    },
                    border = androidx.compose.foundation.BorderStroke(1.5.dp, Color(0xFFFFD54F)),
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("🌐 الموقع الرسمي للمؤسسة", color = Color(0xFFFFD54F), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
        }

        Spacer(Modifier.height(14.dp))

        // الفكرة والتطوير
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1C2640)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("💡 فكرة وتطوير", color = Color(0xFFFFD54F), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text(
                    "م.ت. سعيد اجويطيت",
                    color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center
                )
                Text(
                    "S.p. Said JOUETETE",
                    color = Color(0xFF9FA8DA), fontSize = 12.sp, textAlign = TextAlign.Center
                )
            }
        }

        Spacer(Modifier.height(24.dp))
        Button(
            onClick = onExit,
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C4DFF)),
            modifier = Modifier.fillMaxWidth().height(54.dp)
        ) { Text("⬅ رجوع", fontSize = 16.sp) }
        Spacer(Modifier.height(20.dp))
    }
}
