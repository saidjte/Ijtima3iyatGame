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
import ma.edu.ijtima3iyat.game.ui.HeadingStyles

/**
 * الشاشة الرئيسية: بروفايل اللاعب + بطاقات الأنماط الستة
 * v2.4: إعادة تصميم بطاقات الأنماط ببنية موحّدة منظمة:
 * - Card قابل للنقر بزوايا مستديرة موحّدة والتدرّج داخلها فلا انزياح لوني خارج الحواف
 * - دائرة إيموجي بحدود شفافة بيضاء — عنصر بصري ثابت متكرر بكل البطاقات
 * - العنوان بخط Tajawal والوصف سطران (ellipsis) فلا قصّ عشوائي أبداً
 * - شرائط الأرقام (chips) في FlowRow: كل معلومة رقمية في كبسولة مستديرة
 * - الأعداد حية من البنوك نفسها (curriculumTerms.size، trueFalse.size...) فلا
 *   أرقام مكتوبة يدوياً تتعارض مع تحديثات البنوك مستقبلاً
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
                        "🏝 ${player.adventureLevel - 1}/${ma.edu.ijtima3iyat.game.ui.screens.totalLevels()}" to "مستويات منجزة",
                        "🔥 ${player.streak}" to "أفضل متتالية"
                    )
                )
            }
        }

        Spacer(Modifier.height(24.dp))
        Text("🎮 اختر نمط اللعب", color = Color.White, style = HeadingStyles.sectionTitle)
        Spacer(Modifier.height(14.dp))

        // بطاقات الأنماط — v2.5: الأوصاف المطلوبة بصياغة المستخدم + GameCard الموحّدة
        GameCard(
            emoji = "🏝", title = "المغامرة",
            desc = "رحلة عبر جزر الاجتماعيات.",
            facts = listOf(
                "${AdventureIslands.islands.size} جزر",
                "${AdventureIslands.stageCount} مرحلة",
                "${AdventureIslands.totalLevels} مستوى"
            ),
            gradient = listOf(Color(0xFF7C4DFF), Color(0xFF3949AB)), onClick = onPlayAdventure
        )
        GameCard(
            emoji = "⚡", title = "تحدي السرعة",
            desc = "تحدي صحيح أم خطأ.",
            facts = listOf("15 سؤالاً", "20 ثانية للسؤال", "مضاعف حتى ×5"),
            gradient = listOf(Color(0xFF00BFA5), Color(0xFF00695C)), onClick = onPlayQuick
        )
        GameCard(
            emoji = "🚀", title = "وضع البرق",
            desc = "كن أسرع من البرق.",
            facts = listOf(
                "12 عبارة",
                "7 ثوانٍ للعبارة",
                "${QuestionBank.trueFalse.size} عبارة بالبنك"
            ),
            gradient = listOf(Color(0xFFFF7043), Color(0xFFBF360C)), onClick = onPlayBlitz
        )
        GameCard(
            emoji = "⚔️", title = "تحدي اللاعبين",
            desc = "تحدى زملاءك و الفائز.",
            facts = listOf("10 أسئلة", "لاعبان", "تبادل الأدوار"),
            gradient = listOf(Color(0xFFEF5350), Color(0xFFC62828)), onClick = onPlayDuel
        )
        GameCard(
            emoji = "🧠", title = "مطابقة المصطلحات",
            desc = "طابق و اختبر معلوماتك.",
            facts = listOf(
                "${curriculumTerms.size} مصطلحاً",
                "كل المقرر",
                "بطاقة تعلمتُ"
            ),
            gradient = listOf(Color(0xFFFFD54F), Color(0xFFB388FF)), onClick = onPlayMatch
        )
        GameCard(
            emoji = "📚", title = "نمط المراجعة",
            desc = "ملخصات مركزة لدروس الاجتماعيات.",
            facts = listOf(
                "${ReviewBank.lessons.size} درساً",
                "تمهيد + خاتمة",
                "${ReviewBank.lessons.sumOf { it.terms.size }} مصطلحاً"
            ),
            gradient = listOf(Color(0xFF00897B), Color(0xFF00695C)), onClick = onOpenReview
        )
        // v2.6: لا حاجة لـ Spacer ختامية — التباعد داخل GameCard نفسها (padding bottom)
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
 * بطاقة النمط = GameCard الموحّدة نفسها في Widgets.kt (v2.5) — انظر الوثائق هناك.
 */
