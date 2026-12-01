package ma.edu.ijtima3iyat.game.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import ma.edu.ijtima3iyat.game.audio.SoundManager
import ma.edu.ijtima3iyat.game.data.*

/**
 * واجهات الأسئلة التفاعلية v1.5:
 * - FillBlankCard: إكمال الفراغ بسحب كلمة إلى بيت الفراغ (لمسة + نقرة)
 * - OrderCard: ترتيب العناصر زمنياً بأزرار أعلى/أسفل (سحب مبسط مريح على الجوال)
 * - SortCard: تصنيف عناصر في السلات الصحيحة بالنقر
 * نستعمل أزرار الحركة بدل long-drag الحقيقي لأنها أضمن على شاشات الجوال الصغيرة،
 * مع إمكانية النقر المباشر كتكافؤ.
 */

// ================== إكمال الفراغ ==================
@Composable
fun FillBlankCard(
    fill: FillBlank,
    answered: Boolean,
    onAnswered: (Boolean) -> Unit
) {
    var chosen by remember(fill.id) { mutableStateOf<String?>(null) }
    val isCorrect = chosen == fill.answer
    val options = remember(fill.id) {
        (fill.distractors + fill.answer).shuffled()
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1C2640)),
        elevation = CardDefaults.cardElevation(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("🧩 أكمل الفراغ", color = Color(0xFFFFD54F), fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            // الجملة مع بيت الفراغ
            val parts = fill.sentence.split("....")
            Text(
                buildAnnotatedString(parts, chosen ?: if (answered) fill.answer else null),
                color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center, lineHeight = 28.sp
            )
            Spacer(Modifier.height(14.dp))
            if (!answered) {
                // خيارات الكلمات — انقر/sugbe الكلمة لوضعها في الفراغ
                Column(Modifier.fillMaxWidth()) {
                    options.forEach { word ->
                        val picked = chosen == word
                        Button(
                            onClick = {
                                if (chosen != null) return@Button
                                chosen = word
                                SoundManager.play(if (word == fill.answer) SoundManager.Sfx.CORRECT else SoundManager.Sfx.WRONG)
                                onAnswered(word == fill.answer)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = when {
                                    picked && isCorrect -> Color(0xFF2E7D32)
                                    picked && !isCorrect -> Color(0xFFC62828)
                                    else -> Color(0xFF283593)
                                }
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(44.dp)
                        ) { Text(word, fontSize = 14.sp) }
                    }
                }
            } else {
                Text(
                    if (isCorrect) "✅ صحيح!" else "❌ الصحيح: ${fill.answer}",
                    color = if (isCorrect) Color(0xFF81C784) else Color(0xFFEF9A9A),
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.height(6.dp))
            Text("💡 ${fill.explanation}", color = Color(0xFFE8EAF6), fontSize = 12.sp, textAlign = TextAlign.Center)
        }
    }
}

/** بناء نص الجملة مع الكلمة في الفراغ (ملونة) */
@Composable
private fun buildAnnotatedString(parts: List<String>, answer: String?): androidx.compose.ui.text.AnnotatedString {
    return androidx.compose.ui.text.buildAnnotatedString {
        parts.forEachIndexed { i, part ->
            append(part)
            if (i < parts.size - 1) {
                pushStyle(androidx.compose.ui.text.SpanStyle(color = if (answer != null) Color(0xFFFFD54F) else Color(0xFF546E7A), fontWeight = FontWeight.Bold))
                append(" [ ${answer ?: "    ....    "} ] ")
                pop()
            }
        }
    }
}

// ================== ترتيب زمني (سحب وإفلات مبسط) ==================
@Composable
fun OrderCard(
    order: OrderItem,
    answered: Boolean,
    onAnswered: (Boolean) -> Unit
) {
    var items by remember(order.id) { mutableStateOf(order.items.shuffled()) }
    var submitted by remember(order.id) { mutableStateOf(false) }
    val correct = items == order.items

    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1C2640)),
        elevation = CardDefaults.cardElevation(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp)) {
            Text("⏳ رتّب زمنياً — اسحب العناصر للأعلى/الأسفل", color = Color(0xFFFFD54F), fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text(order.title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            items.forEachIndexed { i, item ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .background(
                            color = when {
                                !submitted -> Color(0xFF26304E)
                                correct -> Color(0xFF1E5620)
                                else -> Color(0xFF3A1C2E)
                            },
                            shape = RoundedCornerShape(10.dp)
                        )
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${i + 1}.", color = Color(0xFFFFD54F), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Spacer(Modifier.width(8.dp))
                    Text(item, color = Color.White, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    if (!submitted) {
                        // أزرار السحب المبسط: أعلى/أسفل
                        IconButton(onClick = { if (i > 0) items = items.toMutableList().apply { add(i - 1, removeAt(i)) } }, modifier = Modifier.size(32.dp)) {
                            Text("⬆", fontSize = 14.sp)
                        }
                        IconButton(onClick = { if (i < items.size - 1) items = items.toMutableList().apply { add(i + 1, removeAt(i)) } }, modifier = Modifier.size(32.dp)) {
                            Text("⬇", fontSize = 14.sp)
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            if (!submitted && !answered) {
                Button(
                    onClick = {
                        submitted = true
                        SoundManager.play(if (correct) SoundManager.Sfx.CORRECT else SoundManager.Sfx.WRONG)
                        onAnswered(correct)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00BFA5)),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) { Text("✅ تحقق من الترتيب", fontSize = 15.sp) }
            } else {
                Text(
                    if (correct) "✅ ترتيب صحيح!" else "❌ الترتيب الصحيح: ${order.items.joinToString(" ← ")}",
                    color = if (correct) Color(0xFF81C784) else Color(0xFFEF9A9A),
                    fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Spacer(Modifier.height(6.dp))
            Text("💡 ${order.explanation}", color = Color(0xFFE8EAF6), fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        }
    }
}

// ================== تصنيف في سلات ==================
@Composable
fun SortCard(
    sort: SortItem,
    answered: Boolean,
    onAnswered: (Boolean) -> Unit
) {
    // حالة كل عنصر: null = غير مصنف، وإلا فهرس السلة
    var assignments by remember(sort.id) { mutableStateOf(mapOf<String, Int?>()) }
    var submitted by remember(sort.id) { mutableStateOf(false) }
    val allItems = sort.answer.values.flatten().shuffled()

    val correct = sort.answer.entries.all { (basket, items) ->
        val basketIdx = sort.categories.indexOf(basket)
        items.all { assignments[it] == basketIdx }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1C2640)),
        elevation = CardDefaults.cardElevation(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(14.dp)) {
            Text("🗃️ صنّف بالسحب — اختر عنصراً ثم السلة المناسبة", color = Color(0xFFFFD54F), fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text(sort.title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            // العناصر غير المصنفة (الرف)
            if (!submitted) {
                Text("العناصر:", color = Color(0xFF9FA8DA), fontSize = 11.sp)
                Column(Modifier.fillMaxWidth()) {
                    allItems.forEach { item ->
                        if (assignments[item] == null) {
                            Button(
                                onClick = {
                                    SoundManager.play(SoundManager.Sfx.CLICK)
                                    assignments = assignments + (item to -1)  // مُعلَّق: في انتظار اختيار السلة
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF283593)),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.height(36.dp)
                            ) { Text(item, fontSize = 11.sp) }
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            // السلات
            sort.categories.forEachIndexed { basketIdx, basket ->
                val basketItems = allItems.filter { assignments[it] == basketIdx }
                Column(Modifier.padding(vertical = 6.dp)) {
                    Text("📦 $basket", color = Color(0xFFFFD54F), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .border(1.dp, Color(0xFF3A4155), RoundedCornerShape(10.dp))
                            .padding(8.dp)
                    ) {
                        if (basketItems.isEmpty()) {
                            Text("(فارغة)", color = Color(0xFF546E7A), fontSize = 10.sp)
                        } else {
                            basketItems.forEach { item ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("• $item", color = Color.White, fontSize = 12.sp, modifier = Modifier.weight(1f))
                                    if (!submitted) {
                                        IconButton(
                                            onClick = { assignments = assignments - item },
                                            modifier = Modifier.size(28.dp)
                                        ) { Text("✖", fontSize = 10.sp, color = Color(0xFFEF9A9A)) }
                                    }
                                }
                            }
                        }
                        // إن كان هناك عنصر معلّق نعرض زر وضع هنا
                        if (!submitted && assignments.values.contains(-1)) {
                            val pendingItem = allItems.firstOrNull { assignments[it] == -1 }
                            if (pendingItem != null) {
                                Button(
                                    onClick = {
                                        assignments = assignments + (pendingItem to basketIdx)
                                        SoundManager.play(SoundManager.Sfx.COIN)
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00BFA5)),
                                    modifier = Modifier.fillMaxWidth().height(34.dp)
                                ) { Text("⤵ ضع «$pendingItem» هنا", fontSize = 10.sp) }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            if (!submitted && !answered) {
                Button(
                    onClick = {
                        submitted = true
                        SoundManager.play(if (correct) SoundManager.Sfx.CORRECT else SoundManager.Sfx.WRONG)
                        onAnswered(correct)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00BFA5)),
                    modifier = Modifier.fillMaxWidth().height(46.dp)
                ) { Text("✅ تحقق من التصنيف", fontSize = 14.sp) }
            } else {
                val wrongOnes = sort.answer.entries.flatMap { (basket, items) ->
                    val bIdx = sort.categories.indexOf(basket)
                    items.filter { assignments[it] != bIdx }
                }
                Text(
                    if (correct) "✅ تصنيف صحيح!" else "❌ أخطاء في: ${wrongOnes.joinToString("، ")}",
                    color = if (correct) Color(0xFF81C784) else Color(0xFFEF9A9A),
                    fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    sort.answer.entries.joinToString(" | ") { (b, items) -> "$b: ${items.joinToString("، ")}" },
                    color = Color(0xFFB0BEC5), fontSize = 10.sp, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Spacer(Modifier.height(6.dp))
            Text("💡 ${sort.explanation}", color = Color(0xFFE8EAF6), fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        }
    }
}
