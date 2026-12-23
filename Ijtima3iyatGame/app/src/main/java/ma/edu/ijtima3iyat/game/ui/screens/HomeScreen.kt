package ma.edu.ijtima3iyat.game.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ma.edu.ijtima3iyat.game.audio.SoundManager
import ma.edu.ijtima3iyat.game.data.*
import ma.edu.ijtima3iyat.game.ui.*

/**
 * الشاشة الرئيسية: بروفايل اللاعب + بطاقات الأنماط الستة
 * v1.12: إعادة تصميم بطاقات الأنماط — بنية موحّدة منظمة:
 * دائرة إيموجي على حافة التدرّج + عنوان بخط Tajawal + وصف مقتضب
 * + شرائط أرقام (chips) مرتبة تحت الوصف، بلا قصّ ولا انزياح لوني.
 */
@Composable
fun HomeScreen(
    player: PlayerState,
    onPlayAdventure: () -> Unit,
    onPlayQuick: () -> Unit,
    onPlayBlitz: () -> Unit,
    onPlayDuel: () -> Unit,
    onPlayMatch: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenReview: () -> Unit = {}
) {
    Column(
        Modifier
            .fillMaxSize()
            .animatedGameBackground()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // صف الأزرار العلوية: الإعدادات + حول — محاذاة موحّدة مع البطاقات
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.End) {
            IconButton(onClick = { SoundManager.play(SoundManager.Sfx.CLICK); onOpenSettings() }) {
                Text("⚙️", fontSize = 22.sp)
            }
            IconButton(onClick = { SoundManager.play(SoundManager.Sfx.CLICK); onOpenAbout() }) {
                Text("ℹ️", fontSize = 22.sp)
            }
        }

        // ترويسة البروفايل
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1C2640)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("🎓 مغامرة الاجتماعيات", color = Color.White, style = HeadingStyles.screenTitle)
                Text("ملخصات دروس الثالثة إعدادي — تاريخ • جغرافيا • مواطنة", color = Color(0xFF9FA8DA), fontSize = 12.sp, textAlign = TextAlign.Center)
                Spacer(Modifier.height(14.dp))
                Text(levelTitle(player.level), color = Color(0xFFFFD54F), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                XpBar(level = player.level, progress = player.levelProgress, coins = player.coins)
                Spacer(Modifier.height(10.dp))
                StatGrid(
                    listOf(
                        "⭐ ${player.xp}" to "نقاط الخبرة",
                        "🪙 ${player.coins}" to "العملات",
                        "🗺️ ${player.adventureLevel - 1}/${ma.edu.ijtima3iyat.game.ui.screens.totalLevels()}" to "مستويات منجزة",
                        "🔥 ${player.streak}" to "أفضل متتالية"
                    )
                )
            }
        }

        Spacer(Modifier.height(24.dp))
        Text("🎮 اختر نمط اللعب", color = Color.White, style = HeadingStyles.sectionTitle)
        Spacer(Modifier.height(14.dp))

        // بطاقات الأنماط — أرقام مؤكدة من الكود:
        // المغامرة: 60 مرحلة × 20 مستوى (35 درساً + 25 مراجعة) × 10 أسئلة
        ModeCard(
            emoji = "🗺️", title = "المغامرة", desc = "رحلة كاملة عبر دروس المقرر ومراحله ومراجعاته",
            facts = listOf("60 مرحلة", "20 مستوى/مرحلة", "10 أسئلة/مستوى"),
            gradient = listOf(Color(0xFF7C4DFF), Color(0xFF3949AB)), onClick = onPlayAdventure
        )
        ModeCard(
            emoji = "⚡", title = "التحدي السريع", desc = "أسئلة اختيار من متعدد بوقت محدود للمختار مكوّنه",
            facts = listOf("15 سؤالاً", "20 ثانية للسؤال", "اختر مكونك"),
            gradient = listOf(Color(0xFF00BFA5), Color(0xFF00695C)), onClick = onPlayQuick
        )
        ModeCard(
            emoji = "🚀", title = "وضع البرق", desc = "أحكِم على عبارات صحيحة أو خاطئة بأقصى سرعة",
            facts = listOf("12 عبارة", "7 ثوانٍ للعبارة", "كومبو ومكافآت"),
            gradient = listOf(Color(0xFFFF7043), Color(0xFFBF360C)), onClick = onPlayBlitz
        )
        ModeCard(
            emoji = "⚔️", title = "تحدي اللاعبين", desc = "مبارزة مباشرة بين لاعبين على نفس الجهاز بالتناوب",
            facts = listOf("10 أسئلة", "لاعبان", "تبادل الأدوار"),
            gradient = listOf(Color(0xFFEF5350), Color(0xFFC62828)), onClick = onPlayDuel
        )
        ModeCard(
            emoji = "🧠", title = "مطابقة المصطلحات", desc = "بطاقات ذاكرة: صل كل مصطلح بتعريفه في ثلاث مراحل",
            facts = listOf("69 مصطلحاً", "3 مراحل: 4/6/8", "بطاقة تعلمتُ"),
            gradient = listOf(Color(0xFFFFD54F), Color(0xFFB388FF)), onClick = onPlayMatch
        )
        ModeCard(
            emoji = "📚", title = "نمط المراجعة", desc = "ملخصات الدروس كاملة من المصدر مع المحاور والمصطلحات",
            facts = listOf("35 درساً", "تمهيد + خاتمة", "90 مصطلحاً"),
            gradient = listOf(Color(0xFF00897B), Color(0xFF00695C)), onClick = onOpenReview
        )

        Spacer(Modifier.height(24.dp))
    }
}

/** شبكة إحصاءات متناسقة: صفان × عمودان متساويان العرض */
@Composable
private fun StatGrid(stats: List<Pair<String, String>>) {
    Column(Modifier.fillMaxWidth()) {
        stats.chunked(2).forEach { row ->
            Row(
                Modifier.fillMaxWidth().padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                row.forEach { (value, label) ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF26304E)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            Modifier.fillMaxWidth().padding(vertical = 10.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(value, color = Color(0xFFFFD54F), fontSize = 16.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                            Spacer(Modifier.height(2.dp))
                            Text(label, color = Color(0xFF9FA8DA), fontSize = 10.sp, textAlign = TextAlign.Center)
                        }
                    }
                }
            }
        }
    }
}

/**
 * بطاقة نمط — v1.12 معاد تصميمها بالكامل:
 * - Card بزوايا مستديرة موحّدة (18dp) والتدرّج داخل خلفية القطب بمقطع مستدير: لا انزياح لوني خارج الحواف
 * - دائرة إيموجي على حافة التدرّج (حدود بيضاء شفافة) — عنصر بصري ثابت متكرر بكل البطاقات
 * - العنوان بخط Tajawal (HeadingFontFamily) والوصف سطران كحد أقصى (ellipsis) فلا قصّ عشوائي
 * - شرائط الأرقام (chips) في FlowRow: كل معلومة رقمية في كبسولة مستديرة داكنة شفافة
 * - سهم «▶» داخل دائرة خاتمة على الطرف الآخر — محاذاة رأسية مركزية دائماً
 * - الارتفاع ديناميكي (intrinsic) فلا قصّ للنص مهما طال
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun ModeCard(
    emoji: String,
    title: String,
    desc: String,
    facts: List<String>,
    gradient: List<Color>,
    onClick: () -> Unit
) {
    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    Card(
        onClick = { SoundManager.play(SoundManager.Sfx.CLICK); onClick() },
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        interactionSource = interaction,
        modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .background(Brush.horizontalGradient(gradient))
                .padding(horizontal = 14.dp, vertical = 14.dp)
                .height(IntrinsicSize.Min),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // دائرة الإيموجي — عنصر موحّد متكرر في كل البطاقات
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(52.dp)
                    .background(Color.White.copy(alpha = 0.18f), CircleShape)
            ) {
                Text(emoji, fontSize = 26.sp)
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = Color.White, style = HeadingStyles.sectionTitle)
                Spacer(Modifier.height(2.dp))
                Text(
                    desc, color = Color(0xFFE8EAF6).copy(alpha = 0.9f), fontSize = 12.sp,
                    maxLines = 2, overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(8.dp))
                // شرائط الأرقام — كبسولات داكنة شفافة متدفقة على سطرين كحد أقصى
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    facts.forEach { fact ->
                        Text(
                            fact,
                            color = Color.White,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.W600,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .background(Color.Black.copy(alpha = 0.28f), RoundedCornerShape(50))
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.width(10.dp))
            // سهم الإقلاع داخل دائرة خاتمة — محاذاة مركزية ثابتة
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(34.dp)
                    .background(Color.Black.copy(alpha = 0.22f), CircleShape)
            ) {
                Text("▶", color = Color.White, fontSize = 14.sp)
            }
        }
    }
}
