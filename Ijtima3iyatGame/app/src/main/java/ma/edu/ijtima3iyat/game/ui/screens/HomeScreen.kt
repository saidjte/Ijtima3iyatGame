package ma.edu.ijtima3iyat.game.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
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
import ma.edu.ijtima3iyat.game.ui.HeadingStyles

/**
 * الشاشة الرئيسية: بروفايل اللاعب + بطاقات الأنماط الخمسة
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
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // صف الأزرار العلوية: الإعدادات + حول
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            IconButton(onClick = { SoundManager.play(SoundManager.Sfx.CLICK); onOpenSettings() }) {
                Text("⚙️", fontSize = 24.sp)
            }
            IconButton(onClick = { SoundManager.play(SoundManager.Sfx.CLICK); onOpenAbout() }) {
                Text("ℹ️", fontSize = 24.sp)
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
                // v1.6: شبكة إحصاءات متناسقة 2×2 بدل الصف المتكدس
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

        Spacer(Modifier.height(22.dp))
        Text("🎮 اختر نمط اللعب", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(14.dp))

        // بطاقات الأنماط
        ModeCard(
            emoji = "🏝", title = "المغامرة", desc = "4 جزر: التاريخ • الجغرافيا • المواطنة • التعايش — كل مرحلة درس ومستوياتها محاوره",
            gradient = listOf(Color(0xFF7C4DFF), Color(0xFF3949AB)), onClick = onPlayAdventure
        )
        ModeCard(
            emoji = "⚡", title = "التحدي السريع", desc = "15 سؤال QCM بـ 20 ثانية — مكافآت سرعة مضاعفة بالمتتالية 🔥",
            gradient = listOf(Color(0xFF00BFA5), Color(0xFF00695C)), onClick = onPlayQuick
        )
        ModeCard(
            emoji = "🚀", title = "وضع البرق", desc = "صح/خطأ بـ 7 ثوانٍ — بنك غني (137 عبارة) وكومبو ومكافآت سرعة",
            gradient = listOf(Color(0xFFFF7043), Color(0xFFBF360C)), onClick = onPlayBlitz
        )
        ModeCard(
            emoji = "⚔️", title = "تحدي اللاعبين", desc = "لاعبان على نفس الجهاز يتناوبان على 10 أسئلة",
            gradient = listOf(Color(0xFFEF5350), Color(0xFF42A5F5)), onClick = onPlayDuel
        )
        ModeCard(
            emoji = "🧠", title = "مطابقة المصطلحات", desc = "كل مصطلحات المقرر (${curriculumTerms.size} مصطلحاً) دون استثناء — بطاقات ذاكرة",
            gradient = listOf(Color(0xFFFFD54F), Color(0xFF8D6E63)), onClick = onPlayMatch
        )
        ModeCard(
            emoji = "📚", title = "نمط المراجعة", desc = "ملخصات دروس الملف المصدر مع المصطلحات — 35 درساً",
            gradient = listOf(Color(0xFF00897B), Color(0xFF00695C)), onClick = onOpenReview
        )

        Spacer(Modifier.height(20.dp))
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
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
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

@Composable
private fun ModeCard(emoji: String, title: String, desc: String, gradient: List<Color>, onClick: () -> Unit) {
    Button(
        onClick = { SoundManager.play(SoundManager.Sfx.CLICK); onClick() },
        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
        contentPadding = PaddingValues(0.dp),
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp).height(96.dp)
    ) {
        Row(
            Modifier
                .fillMaxSize()
                .background(Brush.horizontalGradient(gradient))
                .padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(emoji, fontSize = 34.sp)
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                Text(desc, color = Color(0xFFE8EAF6).copy(alpha = 0.85f), fontSize = 12.sp)
            }
            Text("▶", color = Color.White, fontSize = 20.sp)
        }
    }
}
