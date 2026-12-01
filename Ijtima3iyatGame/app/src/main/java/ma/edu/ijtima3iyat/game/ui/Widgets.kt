package ma.edu.ijtima3iyat.game.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ma.edu.ijtima3iyat.game.audio.SoundManager

/**
 * عناصر واجهة مشتركة بين الأنماط
 */

// بطاقة سؤال بتدرج لوني
@Composable
fun QuestionCard(text: String, tag: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1C2640)),
        elevation = CardDefaults.cardElevation(8.dp)
    ) {
        Column(Modifier.padding(20.dp)) {
            // v1.8: سطر الوسم يلتف (اسم درس طويل) — لا اقتصاد
            Text(tag, color = Color(0xFF9FA8DA), fontSize = 12.sp, fontWeight = FontWeight.Medium, lineHeight = 16.sp)
            Spacer(Modifier.height(8.dp))
            Text(text, color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold, lineHeight = 28.sp)
        }
    }
}

// شريط مؤقت دائري نصي بسيط
@Composable
fun TimerBar(secondsLeft: Int, total: Int, modifier: Modifier = Modifier) {
    val ratio = if (total > 0) secondsLeft.toFloat() / total else 0f
    val color = when {
        ratio > 0.5f -> Color(0xFF66BB6A)
        ratio > 0.25f -> Color(0xFFFFB74D)
        else -> Color(0xFFEF5350)
    }
    Column(modifier.fillMaxWidth()) {
        LinearProgressIndicator(
            progress = { ratio },
            color = color,
            trackColor = Color(0xFF2A3350),
            modifier = Modifier.fillMaxWidth().height(10.dp)
        )
        Spacer(Modifier.height(4.dp))
        Text(
            "⏱ $secondsLeft ث",
            color = color, modifier = Modifier.align(Alignment.End)
        )
    }
}

// شريط XP في الأعلى
@Composable
fun XpBar(level: Int, progress: Int, coins: Int, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(" Lv.$level ", color = Color(0xFFFFD54F), fontWeight = FontWeight.Bold)
        LinearProgressIndicator(
            progress = { progress / 100f },
            color = Color(0xFF7C4DFF),
            trackColor = Color(0xFF2A3350),
            modifier = Modifier.weight(1f).padding(horizontal = 8.dp).height(8.dp)
        )
        Text(" $progress/100 ", color = Color(0xFFB0BEC5), fontSize = 12.sp)
        Text(" 🪙 $coins", color = Color(0xFFFFD54F), fontWeight = FontWeight.Bold)
    }
}

// ============ لوحة النتائج الموحّدة (تصميم جديد v1.4) ============

/**
 * لوحة نتائج أنيقة مشتركة بين كل الأنماط:
 * - ترويسة كبيرة متدرجة بلون النتيجة (فوز أخضر/خسارة أحمر)
 * - النجوم حسب الأداء
 * - شبكة إحصاءات (نقاط، مكسب XP، عملات، أفضل متتالية)
 * - بطاقة المحتوى الإضافي (ملخص الدرس في المغامرة مثلاً)
 */
@Composable
fun ResultBoard(
    emoji: String,
    title: String,
    subtitle: String,
    stars: Int,                     // 0..5
    stats: List<Pair<String, String>>, // (القيمة، التسمية)
    success: Boolean,
    extraContent: @Composable ColumnScope.() -> Unit = {},
    primaryLabel: String,
    onPrimary: () -> Unit,
    shareText: String? = null        // v1.6: نص المشاركة؛ يظهر زر «شارك نتيجتك» إن أُعطي
) {
    val headerColors = if (success)
        listOf(Color(0xFF00BFA5), Color(0xFF00695C))
    else
        listOf(Color(0xFFEF5350), Color(0xFFB71C1C))

    // v1.6: دخول متحرك — تكبير من 0.9 إلى 1 مع تلاشٍ داخل
    val entrance = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        entrance.animateTo(1f, tween(450, easing = androidx.compose.animation.core.FastOutSlowInEasing))
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1C2640)),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = entrance.value
                scaleX = 0.92f + 0.08f * entrance.value
                scaleY = 0.92f + 0.08f * entrance.value
            }
    ) {
        // الترويسة المتدرجة
        Column(
            Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(headerColors))
                .padding(vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(emoji, fontSize = 44.sp)
            Spacer(Modifier.height(6.dp))
            // v1.8: عنوان النتيجة يلتف كاملاً — لا اقتصاد مهما طال
            Text(title, color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, lineHeight = 27.sp, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(4.dp))
            // v1.8: العنوان الفرعي يلتف أيضاً (اسم الدرس الطويل)
            Text(subtitle, color = Color.White.copy(alpha = 0.85f), fontSize = 12.5.sp, textAlign = TextAlign.Center, lineHeight = 17.sp, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(10.dp))
            // النجوم: الممتلئة بالذهبي والفارغة باهتة
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                repeat(5) { i ->
                    Text(
                        if (i < stars) "⭐" else "☆",
                        fontSize = 26.sp,
                        color = if (i < stars) Color(0xFFFFD54F) else Color(0xFF546E7A)
                    )
                }
            }
        }

        // شبكة الإحصاءات: عمودان
        Column(Modifier.padding(18.dp)) {
            stats.chunked(2).forEach { rowItems ->
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowItems.forEach { (value, label) ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF26304E)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                Modifier.fillMaxWidth().padding(vertical = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(value, color = Color(0xFFFFD54F), fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(2.dp))
                                Text(label, color = Color(0xFF9FA8DA), fontSize = 11.sp, textAlign = TextAlign.Center)
                            }
                        }
                    }
                    // تعبئة الصف إن كان عدد الإحصاءات فردياً
                    if (rowItems.size == 1) Spacer(Modifier.weight(1f))
                }
            }

            Spacer(Modifier.height(6.dp))
            extraContent()
        }
    }

    // v1.7: مشاركة النتيجة كصورة مولّدة (بطاقة PNG جذابة) + نص مرافق
    if (shareText != null) {
        Spacer(Modifier.height(10.dp))
        val ctx = androidx.compose.ui.platform.LocalContext.current
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            // المشاركة كصورة
            Button(
                onClick = {
                    SoundManager.play(SoundManager.Sfx.CLICK)
                    try {
                        val img = ma.edu.ijtima3iyat.game.share.ShareCardGenerator.generate(
                            ctx, title, emoji, stars, stats
                        )
                        val uri = androidx.core.content.FileProvider.getUriForFile(
                            ctx, "ma.edu.ijtima3iyat.game.fileprovider", img
                        )
                        val send = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                            type = "image/png"
                            putExtra(android.content.Intent.EXTRA_STREAM, uri)
                            putExtra(android.content.Intent.EXTRA_TEXT, shareText)
                            addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        ctx.startActivity(android.content.Intent.createChooser(send, "شارك نتيجتك كصورة"))
                    } catch (e: Exception) {
                        // تعذر توليد الصورة: نعود للمشاركة النصية
                        val send = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(android.content.Intent.EXTRA_TEXT, shareText)
                        }
                        ctx.startActivity(android.content.Intent.createChooser(send, "شارك نتيجتك"))
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFB300)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1.4f).height(50.dp)
            ) {
                Text("📤 شارك صورة النتيجة", color = Color(0xFF0D1117), fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
            // المشاركة نصاً فقط
            OutlinedButton(
                onClick = {
                    SoundManager.play(SoundManager.Sfx.CLICK)
                    val send = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(android.content.Intent.EXTRA_TEXT, shareText)
                    }
                    ctx.startActivity(android.content.Intent.createChooser(send, "شارك نتيجتك"))
                },
                border = androidx.compose.foundation.BorderStroke(1.5.dp, Color(0xFFFFD54F)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).height(50.dp)
            ) {
                Text("📝 نص", color = Color(0xFFFFD54F), fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }
    }

    Spacer(Modifier.height(18.dp))
    Button(
        onClick = onPrimary,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (success) Color(0xFF00BFA5) else Color(0xFF7C4DFF)
        ),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().height(56.dp)
    ) {
        Text(primaryLabel, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }
}

// شارات المراحل في المغامرة (قابلة للنقر لاختيار المرحلة) — كبيرة ومريحة للمس
@Composable
fun StageBadge(
    stage: Int,
    unlocked: Boolean,
    cleared: Boolean,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    // v1.8: شارة داكنة بإطار ملوّن حاد ورقم فاتح ساطع (عكس v1.7 الفاتحة بناء على طلب المستخدم)
    val bg = when {
        cleared -> Color(0xFF1E3A2A)      // داكن مخضرّ (منجزة كلها)
        unlocked -> Color(0xFF20304F)    // داكن كحلي (متاحة)
        else -> Color(0xFF141A28)         // داكن أعمق (مقفلة)
    }
    val accent = when {
        cleared -> Color(0xFF66BB6A)      // أخضر ساطع
        unlocked -> Color(0xFFFFB300)     // كهرماني ساطع
        else -> Color(0xFF546E7A)         // رمادي مزرق باهت
    }
    val mark = when {
        cleared -> "✓"
        unlocked -> "$stage"
        else -> "🔒"
    }
    val base = if (onClick != null) modifier.clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null
    ) { onClick() } else modifier
    Card(
        colors = CardDefaults.cardColors(containerColor = bg),
        shape = RoundedCornerShape(12.dp),
        border = androidx.compose.foundation.BorderStroke(2.dp, accent),
        modifier = base
    ) {
        // ارتفاع أكبر (64dp) وعرض كامل العمود — هدف لمس واضح للإصبع
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxWidth().height(64.dp)
        ) {
            Text(mark, color = accent, fontWeight = FontWeight.ExtraBold, fontSize = 21.sp)
        }
    }
}
