package ma.edu.ijtima3iyat.game.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ma.edu.ijtima3iyat.game.audio.SoundManager
import ma.edu.ijtima3iyat.game.data.Component
import ma.edu.ijtima3iyat.game.data.ReviewBank
import ma.edu.ijtima3iyat.game.data.ReviewLesson
import ma.edu.ijtima3iyat.game.ui.animatedGameBackground
import ma.edu.ijtima3iyat.game.ui.pulse
import ma.edu.ijtima3iyat.game.ui.HeadingStyles
import androidx.compose.ui.graphics.Color

/**
 * نمط المراجعة v1.9 — نصوص الدروس كاملة من المصدر بلا اختصار:
 * 1) فهرس المكونات الثلاثة كتبوبات ملونة مع إحصاءات
 * 2) شبكة دروس المكون ببطاقات مميزة
 * 3) صفحة الدرس: تمهيد + محاور + النص الكامل بفقرات + مصطلحات معرفة
 * v1.9: خطوط متعددة — Tajawal ExtraBold للعناوين الكبرى و Amiri النسخي لنص الدرس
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
@Composable
private fun compColorLong(c: Component): Long = when (c) {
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
        // v1.9: عنوان الشاشة بخط Tajawal ExtraBold
        Text("📚 نمط المراجعة", color = Color.White, style = HeadingStyles.screenTitle, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        Text("نصوص الدروس كاملة من المصدر — 35 درساً مع المصطلحات", color = Color(0xFFD7DEE8), fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(20.dp))

        val groups = listOf(
            Triple("🏛 التاريخ", "11 درساً — من الرأسمالية إلى بناء الدولة الحديثة", Component.HISTORY),
            Triple("🌍 الجغرافيا", "12 درساً — المغرب العربي، التكتلات، القوى الاقتصادية", Component.GEOGRAPHY),
            Triple("🤝 المواطنة", "12 درساً — من المشاركة إلى البرامج الإعلامية", Component.CITIZENSHIP)
        )
        groups.forEach { (title, desc, component) ->
            val color = compColorLong(component)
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
                        // v1.9: عنوان المكون بخط Tajawal Bold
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
    val compColor = when (comp) {
        Component.HISTORY -> 0xFF3949AB
        Component.GEOGRAPHY -> 0xFF00695C
        else -> 0xFF6A1B9A
    }
    Column(
        Modifier.fillMaxSize().animatedGameBackground().verticalScroll(rememberScrollState()).padding(16.dp)
    ) {
        // v1.9: عنوان قائمة الدروس بخط Tajawal ExtraBold
        Text(
            when (comp) { Component.HISTORY -> "🏛 دروس التاريخ"; Component.GEOGRAPHY -> "🌍 دروس الجغرافيا"; else -> "🤝 دروس المواطنة" },
            color = Color.White, style = HeadingStyles.screenTitle,
            textAlign = TextAlign.Start, modifier = Modifier.fillMaxWidth()
        )
        Text("اضغط أي درس لقراءته كاملاً مع مصطلحاته", color = Color(0xFFD7DEE8), fontSize = 12.sp)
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
                        // v1.9: عنوان الدرس في القائمة بخط Amiri Bold (طابع كتاب)
                        Text(ls.title, color = Color(0xFF0D1117), style = HeadingStyles.lessonTitle.copy(fontSize = 15.sp, lineHeight = 20.sp))
                        // v1.9: عبارة «النص الكامل» بدل «ملخص» — النص أصبح كاملاً
                        Text("📖 النص الكامل • ${ls.terms.size} مصطلحاً", color = Color(0xFF37474F), fontSize = 10.5.sp)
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

// ============ 3) صفحة الدرس ============
@Composable
private fun ReviewLessonView(lesson: ReviewLesson, onBack: () -> Unit) {
    val compColor = when (lesson.component) {
        Component.HISTORY -> 0xFF3949AB
        Component.GEOGRAPHY -> 0xFF00695C
        else -> 0xFF6A1B9A
    }
    Column(
        Modifier.fillMaxSize().animatedGameBackground().verticalScroll(rememberScrollState()).padding(14.dp)
    ) {
        // رأس الدرس
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color(compColor)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(16.dp)) {
                Text(
                    when (lesson.component) { Component.HISTORY -> "🏛 التاريخ"; Component.GEOGRAPHY -> "🌍 الجغرافيا"; else -> "🤝 المواطنة" },
                    color = Color(0xFFE8EAF6), fontSize = 12.sp, fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                // v1.9: عنوان الدرس بخط Amiri Bold — طابع مدرسي كلاسيكي بارز
                Text(
                    "الدرس ${lesson.id}: ${lesson.title}",
                    color = Color.White, style = HeadingStyles.lessonTitle.copy(color = Color.White)
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        // التمهيد/الإشكالية
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF8E1)),
            border = androidx.compose.foundation.BorderStroke(1.5.dp, Color(0xFFFFB300)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(12.dp)) {
                // v1.9: ترويسة القسم بخط Tajawal Bold
                Text("❓ التمهيد", color = Color(0xFFB8860B), style = HeadingStyles.sectionTitle.copy(fontSize = 14.sp))
                Spacer(Modifier.height(4.dp))
                // v1.9: نص التمهيد بخط Amiri
                Text(lesson.intro, color = Color(0xFF0D1117), style = HeadingStyles.lessonBody)
            }
        }

        Spacer(Modifier.height(10.dp))
        // المحاور الكبرى
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.96f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(12.dp)) {
                Text("🧭 محاور الدرس", color = Color(compColor), style = HeadingStyles.sectionTitle.copy(fontSize = 14.sp))
                Spacer(Modifier.height(6.dp))
                lesson.axes.forEachIndexed { i, axe ->
                    Row(Modifier.padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(24.dp)
                                .background(Color(compColor).copy(alpha = 0.15f), RoundedCornerShape(6.dp))
                        ) {
                            Text("${i + 1}", color = Color(compColor), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(axe, color = Color(0xFF0D1117), fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        // v1.9: النص الكامل للدرس (من المصدر بلا اختصار) — فقرة فقرة بخط Amiri النسخي
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.98f)),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(compColor).copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(14.dp)) {
                Text("📘 نص الدرس كاملاً", color = Color(compColor), style = HeadingStyles.sectionTitle.copy(fontSize = 14.sp))
                Spacer(Modifier.height(8.dp))
                // فصل الفقرات: نص الدرس يحمل فقرات مفصولة
                val paragraphs = lesson.detailed.split("\n\n").filter { it.isNotBlank() }
                paragraphs.forEachIndexed { pi, para ->
                    Text(
                        para.trim(),
                        color = Color(0xFF1A1A2E),
                        style = HeadingStyles.lessonBody.copy(color = Color(0xFF1A1A2E)),
                        textAlign = TextAlign.Start,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    if (pi < paragraphs.size - 1) {
                        HorizontalDivider(color = Color(compColor).copy(alpha = 0.2f), thickness = 0.6.dp)
                        Spacer(Modifier.height(8.dp))
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        // المصطلحات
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
                            // v1.9: المصطلح بخط Amiri Bold بارز
                            Text(term.name, color = Color(0xFF1B5E20), style = HeadingStyles.lessonTerm.copy(color = Color(0xFF1B5E20)))
                        }
                        Text(term.definition, color = Color(0xFF37474F), fontSize = 12.5.sp, lineHeight = 19.sp, modifier = Modifier.padding(start = 12.dp))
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
