package ma.edu.ijtima3iyat.game.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ma.edu.ijtima3iyat.game.audio.SoundManager
import ma.edu.ijtima3iyat.game.data.Component
import ma.edu.ijtima3iyat.game.data.ReviewBank
import ma.edu.ijtima3iyat.game.data.ReviewBlock
import ma.edu.ijtima3iyat.game.data.ReviewLesson
import ma.edu.ijtima3iyat.game.ui.animatedGameBackground
import ma.edu.ijtima3iyat.game.ui.HeadingStyles
import ma.edu.ijtima3iyat.game.ui.rtlSafe
import ma.edu.ijtima3iyat.game.ui.tableCellLines
import androidx.compose.ui.text.style.TextDirection

/**
 * نمط المراجعة v2.0 — إصلاح احترام اتجاه الكتابة العربية (RTL):
 * - اتجاه فقرة صريح RTL في كل أنماط نصوص الدروس (HeadingStyles).
 * - rtlSafe() على كل النصوص: عزل المقاطع الرقمية واللاتينية بعلامات اتجاه صريحة
 *   فلا تنعكس النطاقات (1780-1810م) ولا تنزاح الترقيم المجاور.
 * - علامات النقاط والشرطات الجانبية في مطلع السطر (يمين) كما يقتضي الاتجاه العربي.
 * - بنية كاملة من المصدر: محاور بارزة بشريط جانبي، عناصر مرقمة بدائرة رقمية،
 *   فقرات متباعدة، جداول حدودية RTL، خاتمة مميزة، مصطلحات.
 */

@Composable
fun ReviewScreen(onExit: () -> Unit) {
    var phase by remember { mutableStateOf("index") }     // index | lessons | lesson
    var comp by remember { mutableStateOf(Component.HISTORY) }
    var lesson by remember { mutableStateOf<ReviewLesson?>(null) }

    when (phase) {
        "index" -> ReviewIndex(
            onPick = { c -> comp = c; phase = "lessons" },
            onExit = onExit
        )
        "lessons" -> ReviewLessonsList(
            comp = comp,
            onPick = { l -> lesson = l; phase = "lesson" },
            onBack = { phase = "index" }
        )
        else -> ReviewLessonView(
            lesson = lesson ?: ReviewBank.lessons.first(),
            onBack = { phase = "lessons" }
        )
    }
}

// ============ 1) فهرس المكونات ============
private fun compColor(c: Component): Long = when (c) {
    Component.HISTORY -> 0xFF3949AB
    Component.GEOGRAPHY -> 0xFF00695C
    else -> 0xFF6A1B9A
}

@Composable
private fun ReviewIndex(onPick: (Component) -> Unit, onExit: () -> Unit) {
    Column(
        Modifier.fillMaxSize().animatedGameBackground().verticalScroll(rememberScrollState()).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("📚 نمط المراجعة", color = Color.White, style = HeadingStyles.screenTitle, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        Text("نصوص الدروس كاملة ببنية واضحة — 35 درساً مع المصطلحات", color = Color(0xFFD7DEE8), fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(20.dp))

        val groups = listOf(
            Triple("🏛 التاريخ", "11 درساً — من الرأسمالية إلى بناء الدولة الحديثة", Component.HISTORY),
            Triple("🌍 الجغرافيا", "12 درساً — المغرب العربي، التكتلات، القوى الاقتصادية", Component.GEOGRAPHY),
            Triple("🤝 المواطنة", "12 درساً — من المشاركة إلى البرامج الإعلامية", Component.CITIZENSHIP)
        )
        groups.forEach { (title, desc, component) ->
            val color = compColor(component)
            Card(
                onClick = { SoundManager.play(SoundManager.Sfx.CLICK); onPick(component) },
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(6.dp),
                colors = CardDefaults.cardColors(containerColor = Color(color)),
                border = androidx.compose.foundation.BorderStroke(2.dp, Color(0xFFFFD54F).copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(title, fontSize = 30.sp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            when (component) { Component.HISTORY -> "التاريخ"; Component.GEOGRAPHY -> "الجغرافيا"; else -> "التربية على المواطنة" },
                            color = Color.White, style = HeadingStyles.sectionTitle
                        )
                        Text(desc, color = Color(0xFFE8EAF6), fontSize = 11.5.sp, lineHeight = 16.sp)
                    }
                    Text("›", color = Color(0xFFFFD54F), fontSize = 22.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = { SoundManager.play(SoundManager.Sfx.CLICK); onExit() },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) { Text("⬅ رجوع", color = Color(0xFFFFD54F)) }
    }
}

// ============ 2) قائمة دروس المكون ============
@Composable
private fun ReviewLessonsList(comp: Component, onPick: (ReviewLesson) -> Unit, onBack: () -> Unit) {
    val lessons = ReviewBank.lessons.filter { it.component == comp }
    val compColor = compColor(comp)
    Column(
        Modifier.fillMaxSize().animatedGameBackground().verticalScroll(rememberScrollState()).padding(16.dp)
    ) {
        Text(
            when (comp) { Component.HISTORY -> "🏛 دروس التاريخ"; Component.GEOGRAPHY -> "🌍 دروس الجغرافيا"; else -> "🤝 دروس المواطنة" },
            color = Color.White, style = HeadingStyles.screenTitle,
            textAlign = TextAlign.Start, modifier = Modifier.fillMaxWidth()
        )
        Text("اضغط أي درس لقراءته ببنية واضحة مع مصطلحاته", color = Color(0xFFD7DEE8), fontSize = 12.sp)
        Spacer(Modifier.height(14.dp))

        lessons.forEach { ls ->
            Card(
                onClick = { SoundManager.play(SoundManager.Sfx.CLICK); onPick(ls) },
                shape = RoundedCornerShape(14.dp),
                elevation = CardDefaults.cardElevation(4.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF8E1)),
                border = androidx.compose.foundation.BorderStroke(1.5.dp, Color(compColor).copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(38.dp)
                            .background(Color(compColor), RoundedCornerShape(9.dp))
                    ) {
                        Text("${ls.id}", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(ls.title.rtlSafe(), color = Color(0xFF0D1117), style = HeadingStyles.lessonTitle.copy(fontSize = 15.sp, lineHeight = 20.sp))
                        val hasTable = ls.blocks.any { it is ReviewBlock.Table }
                        Text(
                            (if (hasTable) "📖 بنية كاملة + جدول • " else "📖 بنية كاملة • ") + "${ls.terms.size} مصطلحاً",
                            color = Color(0xFF37474F), fontSize = 10.5.sp
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        OutlinedButton(
            onClick = { SoundManager.play(SoundManager.Sfx.CLICK); onBack() },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) { Text("⬅ رجوع للمكونات", color = Color(0xFFFFD54F)) }
    }
}

// ============ 3) صفحة الدرس — البنية الكاملة ============
@Composable
private fun ReviewLessonView(lesson: ReviewLesson, onBack: () -> Unit) {
    val compColor = compColor(lesson.component)
    val ink = Color(0xFF1A1A2E)      // نص الفقرات
    val paper = Color(0xFFFFFCF5)    // خلفية الورق
    Column(
        Modifier.fillMaxSize().animatedGameBackground().verticalScroll(rememberScrollState()).padding(horizontal = 12.dp)
    ) {
        Spacer(Modifier.height(12.dp))
        // ===== رأس الدرس =====
        Card(
            shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
            colors = CardDefaults.cardColors(containerColor = Color(compColor)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(14.dp)) {
                Text(
                    when (lesson.component) { Component.HISTORY -> "🏛 التاريخ — الدرس ${lesson.id}"; Component.GEOGRAPHY -> "🌍 الجغرافيا — الدرس ${lesson.id}"; else -> "🤝 المواطنة — الدرس ${lesson.id}" },
                    color = Color(0xFFE8EAF6), fontSize = 11.5.sp, fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                Text(lesson.title.rtlSafe(), color = Color.White, style = HeadingStyles.lessonTitle.copy(color = Color.White))
                Spacer(Modifier.height(8.dp))
                Text("📖 من المصدر ببنيته الكاملة", color = Color(0xFFC5CAE9), fontSize = 10.5.sp)
            }
        }

        // ===== جسم الدرس: ورقة مدرسية واحدة متدفقة =====
        Column(
            Modifier.fillMaxWidth()
                .background(paper, RoundedCornerShape(bottomStart = 14.dp, bottomEnd = 14.dp))
                .border(1.dp, Color(compColor).copy(alpha = 0.30f), RoundedCornerShape(bottomStart = 14.dp, bottomEnd = 14.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            // --- التمهيد (إطار إشكالية مميز) ---
            if (lesson.intro.isNotBlank()) {
                IntroBlock(intro = lesson.intro, compColor = compColor)
                Spacer(Modifier.height(14.dp))
            }

            // --- كتل الدرس ---
            lesson.blocks.forEach { block ->
                when (block) {
                    is ReviewBlock.Axis -> AxisBlock(text = block.text, compColor = compColor)
                    is ReviewBlock.Numbered -> NumberedBlock(num = block.num, text = block.text, compColor = compColor)
                    is ReviewBlock.Bullet -> BulletBlock(text = block.text, compColor = compColor)
                    is ReviewBlock.Nested -> NestedBlock(text = block.text, compColor = compColor)
                    is ReviewBlock.Table -> TableBlock(rows = block.rows, compColor = compColor)
                    is ReviewBlock.Paragraph -> ParagraphBlock(text = block.text, ink = ink)
                }
                Spacer(Modifier.height(10.dp))
            }

            // --- الخاتمة ---
            if (lesson.conclusion.isNotBlank()) {
                ConclusionBlock(text = lesson.conclusion, compColor = compColor)
                Spacer(Modifier.height(10.dp))
            }
        }

        Spacer(Modifier.height(12.dp))
        // ===== المصطلحات =====
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9)),
            border = androidx.compose.foundation.BorderStroke(1.5.dp, Color(0xFF2E7D32).copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(12.dp)) {
                Text("🔑 مصطلحات الدرس (${lesson.terms.size})", color = Color(0xFF1B5E20), style = HeadingStyles.sectionTitle.copy(fontSize = 14.sp))
                Spacer(Modifier.height(6.dp))
                lesson.terms.forEach { term ->
                    Column(Modifier.padding(vertical = 4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("• ", color = Color(0xFF1B5E20), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text(term.name.rtlSafe(), color = Color(0xFF1B5E20), style = HeadingStyles.lessonTerm.copy(color = Color(0xFF1B5E20)))
                        }
                        Text(term.definition.rtlSafe(), color = Color(0xFF37474F), fontSize = 12.5.sp, lineHeight = 19.sp, modifier = Modifier.padding(start = 12.dp))
                        Spacer(Modifier.height(2.dp))
                        HorizontalDivider(color = Color(0xFFA5D6A7).copy(alpha = 0.4f), thickness = 0.7.dp)
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        OutlinedButton(
            onClick = { SoundManager.play(SoundManager.Sfx.CLICK); onBack() },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) { Text("⬅ رجوع لقائمة الدروس", color = Color(0xFFFFD54F)) }
        Spacer(Modifier.height(16.dp))
    }
}

// ============ كتل العرض ============

/** التمهيد: بطاقة إشكالية بحد كامل وإشارة سؤال. */
@Composable
private fun IntroBlock(intro: String, compColor: Long) {
    Column(
        Modifier.fillMaxWidth()
            .background(Color(0xFFFFF3E0), RoundedCornerShape(10.dp))
            .border(1.2.dp, Color(0xFFFFB300), RoundedCornerShape(10.dp))
            .padding(10.dp)
    ) {
        Text("❓ التمهيد وإشكالية الدرس", color = Color(0xFFB8860B), style = HeadingStyles.sectionTitle.copy(fontSize = 13.sp))
        Spacer(Modifier.height(5.dp))
        Text(
            intro.removePrefix("تمهيد:").removePrefix("تمهيد :").trim().rtlSafe(),
            color = Color(0xFF3E2723), style = HeadingStyles.lessonBody.copy(fontSize = 15.sp, lineHeight = 24.sp)
        )
    }
}

/** المحور الرئيسي: شريط جانبي بلون المكون + عنوان كبير + خط تحته. */
@Composable
private fun AxisBlock(text: String, compColor: Long) {
    Column(Modifier.fillMaxWidth().padding(top = 6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // شريط جانبي عمودي بلون المكون
            Box(
                Modifier.width(5.dp).height(30.dp)
                    .background(Color(compColor), RoundedCornerShape(2.dp))
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text.trim().rtlSafe(),
                color = Color(compColor),
                style = HeadingStyles.sectionTitle.copy(fontSize = 16.5.sp),
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(5.dp))
        HorizontalDivider(color = Color(compColor).copy(alpha = 0.35f), thickness = 1.dp)
    }
}

/** العنصر المرقم: دائرة رقمية + نص عنواني نصف بارز. */
@Composable
private fun NumberedBlock(num: Int, text: String, compColor: Long) {
    Row(
        Modifier.fillMaxWidth().padding(start = 6.dp, top = 4.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(26.dp)
                .background(Color(compColor).copy(alpha = 0.14f), RoundedCornerShape(50))
                .border(1.dp, Color(compColor).copy(alpha = 0.55f), RoundedCornerShape(50))
        ) {
            Text("$num", color = Color(compColor), fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text.trim().rtlSafe(),
            color = Color(0xFF263238),
            style = HeadingStyles.lessonBody.copy(fontWeight = FontWeight.Bold, fontSize = 15.sp, lineHeight = 22.sp),
            modifier = Modifier.weight(1f).padding(top = 3.dp)
        )
    }
}

/** الفقرة: نص نسخي هادئ بمحاذاة بداية (يمين RTL) وتباعد أسطر مريح. */
@Composable
private fun ParagraphBlock(text: String, ink: Color) {
    Text(
        text.trim().rtlSafe(),
        color = ink,
        style = HeadingStyles.lessonBody.copy(fontSize = 14.5.sp, lineHeight = 23.sp),
        textAlign = TextAlign.Start,
        modifier = Modifier.fillMaxWidth()
    )
}

/** نقطة فرعية: نقطة ملونة في مطلع السطر (يمين) ثم النص — كما يقتضي الاتجاه العربي. */
@Composable
private fun BulletBlock(text: String, compColor: Long) {
    Row(
        Modifier.fillMaxWidth().padding(start = 6.dp),
        verticalAlignment = Alignment.Top
    ) {
        // v2.0: النقطة أولاً (تُعرض في أقصى اليمين = مطلع السطر العربي)
        Box(
            Modifier.size(7.dp)
                .background(Color(compColor), RoundedCornerShape(50)),
            contentAlignment = Alignment.Center
        ) {}
        Spacer(Modifier.width(8.dp))
        Text(
            text.trim().rtlSafe(),
            color = Color(0xFF263238),
            style = HeadingStyles.lessonBody.copy(fontSize = 14.sp, lineHeight = 22.sp),
            modifier = Modifier.weight(1f)
        )
    }
}

/** نقطة متداخلة: شرطة عمودية في مطلع السطر (يمين) + نص أصغر — مستوى ثانٍ تحت نقطة فرعية. */
@Composable
private fun NestedBlock(text: String, compColor: Long) {
    Row(
        Modifier.fillMaxWidth().padding(start = 22.dp),
        verticalAlignment = Alignment.Top
    ) {
        // v2.0: الشرطة الدالة على التداخل في مطلع السطر (يمين)
        Box(
            Modifier.width(3.dp).height(14.dp)
                .background(Color(compColor).copy(alpha = 0.45f), RoundedCornerShape(2.dp))
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text.trim().rtlSafe(),
            color = Color(0xFF455A64),
            style = HeadingStyles.lessonBody.copy(fontSize = 13.sp, lineHeight = 20.sp),
            modifier = Modifier.weight(1f)
        )
    }
}

/** الجدول: رأس ملون + شبكة حدودية + تمرير أفقي للعرض الضيق.
 *  v2.1: كل '-' (أو '•') داخل خلية الجدول تعني سطراً جديداً — كل عنصر تعداد
 *  في مطلع سطره (أقصى اليمين في اتجاه RTL) بأسلوب فقرة صريح الاتجاه. */
@Composable
private fun TableBlock(rows: List<List<String>>, compColor: Long) {
    val nCols = rows.maxOf { it.size }
    Column(Modifier.fillMaxWidth()) {
        Text("📊 جدول من الدرس", color = Color(compColor), style = HeadingStyles.sectionTitle.copy(fontSize = 13.sp))
        Spacer(Modifier.height(6.dp))
        Column(
            Modifier.fillMaxWidth()
                .border(1.2.dp, Color(compColor).copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                .clip(RoundedCornerShape(8.dp))
        ) {
            rows.forEachIndexed { ri, row ->
                val isHeader = ri == 0
                Row(
                    Modifier.fillMaxWidth()
                        .background(if (isHeader) Color(compColor).copy(alpha = 0.16f) else if (ri % 2 == 0) Color(0xFFF5F0E6) else Color.White)
                        .border(0.6.dp, Color(compColor).copy(alpha = 0.25f))
                ) {
                    row.forEach { cell ->
                        // v2.1: كل شرطة/نقطة تعداد داخل الخلية = سطر جديد
                        val lines = cell.tableCellLines()
                        if (lines.size <= 1) {
                            Text(
                                cell.trim().rtlSafe(),
                                color = if (isHeader) Color(compColor) else Color(0xFF263238),
                                fontSize = if (isHeader) 12.sp else 11.5.sp,
                                fontWeight = if (isHeader) FontWeight.ExtraBold else FontWeight.Normal,
                                lineHeight = 17.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f).padding(horizontal = 6.dp, vertical = 7.dp)
                            )
                        } else {
                            Column(
                                Modifier.weight(1f).padding(horizontal = 6.dp, vertical = 6.dp)
                            ) {
                                lines.forEach { line ->
                                    Text(
                                        line.rtlSafe(),
                                        color = if (isHeader) Color(compColor) else Color(0xFF263238),
                                        fontSize = 11.5.sp,
                                        lineHeight = 16.5.sp,
                                        textAlign = TextAlign.Start,
                                        // اتجاه فقرة صريح RTL: العلامة في مطلع السطر (يمين)
                                        style = LocalTextStyle.current.copy(textDirection = TextDirection.Rtl),
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 1.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** الخاتمة: بطاقة مميزة بإشارة نهاية. */
@Composable
private fun ConclusionBlock(text: String, compColor: Long) {
    Column(
        Modifier.fillMaxWidth()
            .background(Color(compColor).copy(alpha = 0.08f), RoundedCornerShape(10.dp))
            .border(1.dp, Color(compColor).copy(alpha = 0.45f), RoundedCornerShape(10.dp))
            .padding(10.dp)
    ) {
        Text("🏁 خاتمة الدرس", color = Color(compColor), style = HeadingStyles.sectionTitle.copy(fontSize = 13.sp))
        Spacer(Modifier.height(5.dp))
        Text(
            text.removePrefix("خاتمة:").removePrefix("خاتمة :").trim().rtlSafe(),
            color = Color(0xFF1A1A2E),
            style = HeadingStyles.lessonBody.copy(fontSize = 15.sp, lineHeight = 23.sp)
        )
    }
}
