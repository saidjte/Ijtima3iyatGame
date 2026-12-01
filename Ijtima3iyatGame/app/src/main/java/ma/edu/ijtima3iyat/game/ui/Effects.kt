package ma.edu.ijtima3iyat.game.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.Canvas
import kotlinx.coroutines.delay
import kotlin.math.sin
import kotlin.random.Random

/**
 * حزمة الفعاليات البصرية المحفزة:
 * - خلفيات متدرجة متحركة
 * - نبض وتكبير للعناصر
 * - اهتزاز عند الخطأ
 * - قصاصات (Confetti) عند النجاح
 * - توهج نيوني
 */

// 1) خلفية ثابتة هادئة (v1.5): تدرج عمودي ساكن — التغير المستمر كان مزعجاً للمستخدم
fun Modifier.animatedGameBackground(): Modifier = composed {
    background(
        Brush.verticalGradient(
            listOf(Color(0xFF0F1424), Color(0xFF1A237E), Color(0xFF311B92))
        )
    )
}

// 2) نبض لاهث (تنبيه/تحفيز)
fun Modifier.pulse(minScale: Float = 1f, maxScale: Float = 1.15f, period: Int = 900): Modifier = composed {
    val inf = rememberInfiniteTransition(label = "pulse")
    val s by inf.animateFloat(
        initialValue = minScale, targetValue = maxScale,
        animationSpec = infiniteRepeatable(
            tween(period, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        )
    )
    scale(s)
}

// 3) اهتزاز عند الخطأ
fun Modifier.shake(enabled: Boolean): Modifier = composed {
    if (!enabled) return@composed Modifier
    val t = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        while (true) {
            t.animateTo(1f, tween(600, easing = LinearEasing))
            t.snapTo(0f)
        }
    }
    val offsetX = sin(t.value * 3f * Math.PI).toFloat() * 12f * (1f - t.value)
    graphicsLayer { translationX = offsetX }
}

// 4) ظهور متدرج (fade + slide)
fun Modifier.fadeSlideIn(visible: Boolean = true): Modifier = composed {
    val a = remember { Animatable(0f) }
    LaunchedEffect(Unit) { a.animateTo(1f, tween(500)) }
    graphicsLayer {
        alpha = if (visible) a.value else 0f
        translationY = (1f - a.value) * 40f
    }
}

// 5) توهج نيوني
fun Modifier.neonGlow(color: Color = Color(0xFF7C4DFF)): Modifier = composed {
    val inf = rememberInfiniteTransition(label = "glow")
    val alpha by inf.animateFloat(
        initialValue = 0.55f, targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(1200), RepeatMode.Reverse)
    )
    val c = color.copy(alpha = alpha)
    background(Brush.radialGradient(listOf(c.copy(alpha = 0.25f), Color.Transparent)))
}

// 6) قصاصات احتفالية (Confetti) — v1.6: تأثير أغنى
// 140 جسيماً: أشرطة ومستطيلات دوّارة بألوان اللعبة + دوائر، تمايل جانبي أوسع،
// تلاشي تدريجي قرب النهاية، وسقوط أبطأ بأحجام أكبر (احتفال أوضح وأجمل)
@Composable
fun ConfettiOverlay(trigger: Int, modifier: Modifier = Modifier) {
    if (trigger <= 0) return
    var playing by remember(trigger) { mutableStateOf(true) }
    val progress = remember(trigger) { Animatable(0f) }
    LaunchedEffect(trigger) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(3400, easing = LinearOutSlowInEasing))
        playing = false
    }
    if (!playing) return
    val particles = remember(trigger) {
        val palette = listOf(
            Color(0xFFFFD54F), Color(0xFFFFCA28), Color(0xFF4FC3F7),
            Color(0xFF29B6F6), Color(0xFFFF7043), Color(0xFFFF8A65),
            Color(0xFF81C784), Color(0xFFBA68C8), Color(0xFFFFF176),
            Color(0xFFEF5350), Color(0xFF7C4DFF)
        )
        List(140) {
            val rnd = Random(trigger * 97 + it * 13)
            ConfettiParticle(
                x = rnd.nextFloat(),
                color = palette[rnd.nextInt(palette.size)],
                delay = rnd.nextFloat() * 0.3f,
                size = 5f + rnd.nextFloat() * 9f,
                spin = rnd.nextFloat() * 20f,
                shape = if (rnd.nextInt(10) < 6) ParticleShape.RECT else ParticleShape.DOT,
                aspect = 2.4f + rnd.nextFloat() * 1.6f      // طول الشريط
            )
        }
    }
    Canvas(modifier.fillMaxSize()) {
        val p = progress.value
        // التلاشي: آخر 25% من المدة تخبو تدريجياً
        val fade = when {
            p > 0.75f -> 1f - ((p - 0.75f) / 0.25f)
            else -> 1f
        }
        particles.forEach { part ->
            if (p > part.delay) {
                val local = (p - part.delay) / (1f - part.delay + 0.001f)
                // سقوط أبطأ ومماطلة أوسع (احتفال مريح للعين)
                val y = local * size.height * 1.05f
                val x = part.x * size.width + sin(local * 6.5f + part.spin) * 70f
                val alpha = (fade * (1f - local * 0.25f)).coerceIn(0f, 1f)
                if (part.shape == ParticleShape.RECT) {
                    // شريط مستطيل يدور حول محوره مع السقوط (rotate ثم رسم حول المركز)
                    val rot = (local * 700f + part.spin * 30f) % 360f
                    val w = part.size * part.aspect
                    val h = part.size * 0.55f
                    rotate(degrees = rot, pivot = Offset(x, y)) {
                        drawRoundRect(
                            color = part.color.copy(alpha = alpha),
                            topLeft = Offset(x - w / 2f, y - h / 2f),
                            size = androidx.compose.ui.geometry.Size(w, h),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(h / 2f)
                        )
                    }
                } else {
                    drawCircle(part.color.copy(alpha = alpha), radius = part.size, center = Offset(x, y))
                }
            }
        }
    }
}

enum class ParticleShape { RECT, DOT }

data class ConfettiParticle(
    val x: Float,
    val color: Color,
    val delay: Float,
    val size: Float,
    val spin: Float,
    val shape: ParticleShape = ParticleShape.DOT,
    val aspect: Float = 2.8f
)

// 7) عداد متصاعد للنقاط
@Composable
fun CountUp(target: Int, durationMs: Int = 900, onDone: () -> Unit = {}): Int {
    var value by remember(target) { mutableIntStateOf(0) }
    LaunchedEffect(target) {
        val steps = 30
        repeat(steps + 1) { i ->
            value = target * i / steps
            delay((durationMs / steps).toLong())
        }
        value = target
        onDone()
    }
    return value
}
