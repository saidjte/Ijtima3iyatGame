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

// 1) تدرج خلفي حيوي (ألوان اللعبة)
fun Modifier.animatedGameBackground(): Modifier = composed {
    val infinite = rememberInfiniteTransition(label = "bg")
    val shift by infinite.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(12000, easing = LinearEasing), label = "shift"
        )
    )
    val from = listOf(Color(0xFF0F1424), Color(0xFF1A237E), Color(0xFF311B92))
    val to = listOf(Color(0xFF311B92), Color(0xFF0F1424), Color(0xFF1A237E))
    val blended = List(from.size) { i ->
        lerpColor(from[i], to[i], shift)
    }
    background(
        Brush.linearGradient(blended)
    )
}

private fun lerpColor(c1: Color, c2: Color, t: Float) = Color(
    red = c1.red + (c2.red - c1.red) * t,
    green = c1.green + (c2.green - c1.green) * t,
    blue = c1.blue + (c2.blue - c1.blue) * t,
    alpha = 1f
)

// 2) نبض لاهث (تنبيه/تحفيز)
fun Modifier.pulse(minScale: Float = 1f, maxScale: Float = 1.15f, period: Int = 900): Modifier = composed {
    val inf = rememberInfiniteTransition(label = "pulse")
    val s by inf.animateFloat(
        initialValue = minScale, targetValue = maxScale,
        animationSpec = infiniteRepeatable(
            tween(period, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ), label = "s"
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
        animationSpec = infiniteRepeatable(tween(1200), RepeatMode.Reverse), label = "a"
    )
    val c = color.copy(alpha = alpha)
    background(Brush.radialGradient(listOf(c.copy(alpha = 0.25f), Color.Transparent)))
}

// 6) قصاصات احتفالية (Confetti)
@Composable
fun ConfettiOverlay(trigger: Int, modifier: Modifier = Modifier) {
    if (trigger <= 0) return
    var playing by remember(trigger) { mutableStateOf(true) }
    val progress = remember(trigger) { Animatable(0f) }
    LaunchedEffect(trigger) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(2600, easing = LinearOutSlowInEasing))
        playing = false
    }
    if (!playing) return
    val particles = remember(trigger) {
        List(80) {
            val rnd = Random(trigger * 31 + it)
            ConfettiParticle(
                x = rnd.nextFloat(),
                color = listOf(
                    Color(0xFFFFD54F), Color(0xFF4FC3F7), Color(0xFFFF7043),
                    Color(0xFF81C784), Color(0xFFBA68C8), Color(0xFFFFF176)
                )[rnd.nextInt(6)],
                delay = rnd.nextFloat() * 0.4f,
                size = 6f + rnd.nextFloat() * 8f,
                spin = rnd.nextFloat() * 20f
            )
        }
    }
    Canvas(modifier.fillMaxSize()) {
        val p = progress.value
        particles.forEach { part ->
            if (p > part.delay) {
                val local = (p - part.delay) / (1f - part.delay + 0.001f)
                val y = local * size.height
                val x = part.x * size.width + sin(local * 8f + part.spin) * 40f
                drawCircle(part.color, radius = part.size, center = Offset(x, y))
            }
        }
    }
}

data class ConfettiParticle(
    val x: Float,
    val color: Color,
    val delay: Float,
    val size: Float,
    val spin: Float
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
