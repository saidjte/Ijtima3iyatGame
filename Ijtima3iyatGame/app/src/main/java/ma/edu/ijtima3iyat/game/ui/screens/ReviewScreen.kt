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

/**
 * نمط المراجعة v1.7 — ملخصات الدروس من الملف المصدر (PDF) بتنسيق جذاب:
 * 1) فهرس المكونات الثلاثة كتبوبات ملونة مع إحصاءات
 * 2) شبكة دروس المكون ببطاقات مميزة
 * 3) صفحة الدرس: تمهيد + محاور + ملخص مفصل + مصطلحات معرفة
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
        Text("📚 نمط المراجعة", color = androidx.compose.ui.graphics.Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Text("ملخصات دروس الملف المصدر — 35 درساً مع المصطلحات", color = androidx.compose.ui.graphics.Color(0xFFD7DEE8), fontSize = 13.sp, textAlign = TextAlign.Center)
        Spacer(Modifier.height(20.dp))

        val groups = listOf(
            Triple("🏛 التاريخ", "11 درساً — من الرأسمالية إلى بناء الدولة الحديثة", Component.HISTORY),
            Triple("🌍 الجغرافيا", "12 درساً — المغرب العربي، التكتلات، القوى الاقتصادية", Component.GEOGRAPHY),
            Triple("🤝 المواطنة", "12 درساً — من المشاركة إلى البرامج الإعلامية", Component.CITIZENSHIP)
        )
        groups.forEach { (title, desc, component) ->
            val color = compColorLong(component)
            val count = ReviewBank.lessons.count { it.component == component }
            Card(
                onClick = { SoundManager.play(SoundManager.Sfx.CLICK); onPick(component) },
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(6.dp),
                colors = CardDefaults.cardColors(containerColor = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.96f)),
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(52.dp)
                            .background(androidx.compose.ui.graphics.Color(color), RoundedCornerShape(12.dp))
                    ) {
                        Text(when (component) { Component.HISTORY -> "🏛"; Component.GEOGRAPHY -> "🌍"; else -> "🤝" }, fontSize = 24.sp)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(title, color = androidx.compose.ui.graphics.Color(0xFF0D1117), fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                        Text(desc, color = androidx.compose.ui.graphics.Color(0xFF37474F), fontSize = 11.5.sp)
                    }
                    Text("$count", color = androidx.compose.ui.graphics.Color(color), fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        OutlinedButton(
            onClick = { SoundManager.play(SoundManager.Sfx.CLICK); onExit() },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) { Text("⬅ رجوع", color = androidx.compose.ui.graphics.Color(0xFFFFD54F)) }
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
        Text(
            when (comp) { Component.HISTORY -> "🏛 دروس التاريخ"; Component.GEOGRAPHY -> "🌍 دروس الجغرافيا"; else -> "🤝 دروس المواطنة" },
            color = androidx.compose.ui.graphics.Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold
        )
        Text("اضغط أي درس لقراءة ملخصه ومصطلحاته", color = androidx.compose.ui.graphics.Color(0xFFD7DEE8), fontSize = 12.sp)
        Spacer(Modifier.height(14.dp))

        lessons.forEach { ls ->
            Card(
                onClick = { SoundManager.play(SoundManager.Sfx.CLICK); onPick(ls) },
                shape = RoundedCornerShape(14.dp),
                elevation = CardDefaults.cardElevation(4.dp),
                colors = CardDefaults.cardColors(containerColor = androidx.compose.ui.graphics.Color(0xFFFFF8E1)),
                border = androidx.compose.foundation.BorderStroke(1.5.dp, androidx.compose.ui.graphics.Color(compColor).copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(38.dp)
                            .background(androidx.compose.ui.graphics.Color(compColor), RoundedCornerShape(9.dp))
                    ) {
                        Text("${ls.id}", color = androidx.compose.ui.graphics.Color.White, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(ls.title, color = androidx.compose.ui.graphics.Color(0xFF0D1117), fontSize = 13.5.sp, fontWeight = FontWeight.Bold, lineHeight = 18.sp)
                        Text("📖 ملخص • ${ls.terms.size} مصطلحاً", color = androidx.compose.ui.graphics.Color(0xFF37474F), fontSize = 10.5.sp)
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        OutlinedButton(
            onClick = { SoundManager.play(SoundManager.Sfx.CLICK); onBack() },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) { Text("⬅ رجوع للمكونات", color = androidx.compose.ui.graphics.Color(0xFFFFD54F)) }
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
            colors = CardDefaults.cardColors(containerColor = androidx.compose.ui.graphics.Color(compColor)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(16.dp)) {
                Text(
                    when (lesson.component) { Component.HISTORY -> "🏛 التاريخ"; Component.GEOGRAPHY -> "🌍 الجغرافيا"; else -> "🤝 المواطنة" },
                    color = androidx.compose.ui.graphics.Color(0xFFE8EAF6), fontSize = 12.sp, fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                Text("الدرس ${lesson.id}: ${lesson.title}", color = androidx.compose.ui.graphics.Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 24.sp)
            }
        }

        Spacer(Modifier.height(10.dp))
        // التمهيد/الإشكالية
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = androidx.compose.ui.graphics.Color(0xFFFFF8E1)),
            border = androidx.compose.foundation.BorderStroke(1.5.dp, androidx.compose.ui.graphics.Color(0xFFFFB300)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(12.dp)) {
                Text("❓ التمهيد", color = androidx.compose.ui.graphics.Color(0xFFB8860B), fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.height(4.dp))
                Text(lesson.intro, color = androidx.compose.ui.graphics.Color(0xFF0D1117), fontSize = 13.sp, lineHeight = 21.sp)
            }
        }

        Spacer(Modifier.height(10.dp))
        // المحاور الكبرى
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.96f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(12.dp)) {
                Text("🧭 محاور الدرس", color = androidx.compose.ui.graphics.Color(compColor), fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.height(6.dp))
                lesson.axes.forEachIndexed { i, axe ->
                    Row(Modifier.padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(24.dp)
                                .background(androidx.compose.ui.graphics.Color(compColor).copy(alpha = 0.15f), RoundedCornerShape(6.dp))
                        ) {
                            Text("${i + 1}", color = androidx.compose.ui.graphics.Color(compColor), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(axe, color = androidx.compose.ui.graphics.Color(0xFF0D1117), fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        // الملخص المفصل
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.96f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(12.dp)) {
                Text("📘 الملخص المفصل", color = androidx.compose.ui.graphics.Color(compColor), fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.height(6.dp))
                Text(lesson.detailed, color = androidx.compose.ui.graphics.Color(0xFF0D1117), fontSize = 12.5.sp, lineHeight = 21.sp)
            }
        }

        Spacer(Modifier.height(10.dp))
        // المصطلحات
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = androidx.compose.ui.graphics.Color(0xFFE8F5E9)),
            border = androidx.compose.foundation.BorderStroke(1.5.dp, androidx.compose.ui.graphics.Color(0xFF2E7D32).copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(12.dp)) {
                Text("🔑 مصطلحات الدرس (${lesson.terms.size})", color = androidx.compose.ui.graphics.Color(0xFF1B5E20), fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.height(6.dp))
                lesson.terms.forEach { term ->
                    Column(Modifier.padding(vertical = 4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("• ", color = androidx.compose.ui.graphics.Color(0xFF1B5E20), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text(term.name, color = androidx.compose.ui.graphics.Color(0xFF1B5E20), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                        Text(term.definition, color = androidx.compose.ui.graphics.Color(0xFF37474F), fontSize = 12.sp, lineHeight = 18.sp, modifier = Modifier.padding(start = 12.dp))
                        Spacer(Modifier.height(2.dp))
                        HorizontalDivider(color = androidx.compose.ui.graphics.Color(0xFFA5D6A7).copy(alpha = 0.4f), thickness = 0.7.dp)
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        OutlinedButton(
            onClick = { SoundManager.play(SoundManager.Sfx.CLICK); onBack() },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) { Text("⬅ رجوع لقائمة الدروس", color = androidx.compose.ui.graphics.Color(0xFFFFD54F)) }
        Spacer(Modifier.height(16.dp))
    }
}
