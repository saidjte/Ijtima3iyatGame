package ma.edu.ijtima3iyat.game.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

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
            Text(tag, color = Color(0xFF9FA8DA), fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(8.dp))
            Text(text, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold, lineHeight = 30.sp)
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

// شارات المراحل في المغامرة (قابلة للنقر لاختيار المرحلة) — كبيرة ومريحة للمس
@Composable
fun StageBadge(
    stage: Int,
    unlocked: Boolean,
    cleared: Boolean,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val bg = when {
        cleared -> Color(0xFF2E7D32)
        unlocked -> Color(0xFF3949AB)
        else -> Color(0xFF3A4155)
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
        shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
        modifier = base
    ) {
        // ارتفاع أكبر (64dp) وعرض كامل العمود — هدف لمس واضح للإصبع
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxWidth().height(64.dp)
        ) {
            Text(mark, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp)
        }
    }
}
