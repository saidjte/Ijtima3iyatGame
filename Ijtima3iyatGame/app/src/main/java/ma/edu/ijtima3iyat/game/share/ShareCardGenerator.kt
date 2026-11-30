package ma.edu.ijtima3iyat.game.share

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.Typeface
import java.io.File
import java.io.FileOutputStream

/**
 * مولّد بطاقة نتيجة للمشاركة كصورة (v1.7)
 * يرسم PNG جذابة 1080×1350 بخلفية متدرجة داكنة، نجوم، إحصاءات وشعار التطبيق
 * — أكثر جاذبية من نص عادي على مواقع التواصل.
 */
object ShareCardGenerator {

    fun generate(
        context: Context,
        title: String,          // مثال: أنجزت المستوى 3 من المرحلة 7
        emoji: String,         // رمز النتيجة
        stars: Int,            // 0..5
        stats: List<Pair<String, String>>,  // (قيمة، تسمية)
        footer: String = "مغامرة الاجتماعيات — السنة الثالثة إعدادي"
    ): File {
        val W = 1080
        val H = 1350
        val bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        // ===== الخلفية المتدرجة =====
        val bgPaint = Paint()
        bgPaint.shader = LinearGradient(
            0f, 0f, 0f, H.toFloat(),
            Color.parseColor("#0F1424"), Color.parseColor("#311B92"), Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, W.toFloat(), H.toFloat(), bgPaint)

        // إطار ذهبي داخلي
        val frame = Paint().apply {
            style = Paint.Style.STROKE; strokeWidth = 6f; color = Color.parseColor("#FFD54F")
        }
        canvas.drawRoundRect(40f, 40f, W - 40f, H - 40f, 40f, 40f, frame)

        // ===== الترويسة =====
        val center = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER; color = Color.WHITE
        }
        // شعار التطبيق
        center.textSize = 64f
        center.color = Color.parseColor("#FFD54F")
        drawArabic(canvas, "🎓 مغامرة الاجتماعيات", W / 2f, 150f, center)
        center.color = Color.parseColor("#9FA8DA")
        center.textSize = 30f
        drawArabic(canvas, "الشاملة للدروس — قيّم أداءك", W / 2f, 205f, center)

        // فاصل نجوم
        center.textSize = 36f
        center.color = Color.parseColor("#7C4DFF")
        drawArabic(canvas, "★ ★ ★ ★ ★", W / 2f, 285f, center)

        // الرمز الكبير
        val emojiPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER; textSize = 150f
        }
        canvas.drawText(emoji, W / 2f, 490f, emojiPaint)

        // العنوان (سطران على الأكثر)
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER; color = Color.WHITE
            textSize = 56f; isFakeBoldText = true
        }
        wrapArabic(title, 22).take(2).forEachIndexed { i, line ->
            drawArabic(canvas, line, W / 2f, 600f + i * 72f, titlePaint)
        }

        // النجوم حسب الأداء
        val starsPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER; textSize = 72f
        }
        val starsStr = "★".repeat(stars.coerceIn(0, 5)) + "☆".repeat((5 - stars).coerceIn(0, 5))
        drawArabic(canvas, starsStr, W / 2f, 770f, starsPaint)

        // ===== شبكة الإحصاءات 2×2 =====
        val cellW = (W - 240f) / 2
        val cellH = 170f
        val startY = 880f
        val cellPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#1C2640") }
        val strokePaint = Paint().apply {
            style = Paint.Style.STROKE; strokeWidth = 3f; color = Color.parseColor("#3949AB")
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER; color = Color.parseColor("#FFD54F"); textSize = 54f; isFakeBoldText = true
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER; color = Color.parseColor("#B0BEC5"); textSize = 28f
        }
        stats.take(4).forEachIndexed { i, (value, label) ->
            val col = i % 2
            val row = i / 2
            val left = 120f + col * (cellW + 30f)
            val top = startY + row * (cellH + 30f)
            canvas.drawRoundRect(left, top, left + cellW, top + cellH, 24f, 24f, cellPaint)
            canvas.drawRoundRect(left, top, left + cellW, top + cellH, 24f, 24f, strokePaint)
            drawArabic(canvas, value, left + cellW / 2, top + 78f, valuePaint)
            drawArabic(canvas, label, left + cellW / 2, top + 128f, labelPaint)
        }

        // ===== التذييل =====
        val footPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER; color = Color.parseColor("#FFD54F"); textSize = 32f
        }
        drawArabic(canvas, footer, W / 2f, H - 130f, footPaint)
        val sub = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER; color = Color.parseColor("#9FA8DA"); textSize = 26f
        }
        drawArabic(canvas, "الثانوية الإعدادية عبد الكريم الخطابي — آسفي", W / 2f, H - 80f, sub)

        // ===== الحفظ =====
        val dir = File(context.cacheDir, "share").apply { mkdirs() }
        val file = File(dir, "result_card.png")
        FileOutputStream(file).use { out -> bmp.compress(Bitmap.CompressFormat.PNG, 95, out) }
        return file
    }

    /** رسم نص عربي (RTL يتعامل معه نظام الرسم في Android تلقائياً) */
    private fun drawArabic(canvas: Canvas, text: String, cx: Float, baseline: Float, paint: Paint) {
        canvas.drawText(text, cx, baseline, paint)
    }

    /** تقطيع النص لأسطر حسب عدد الأحرف تقريباً (للعربية بدون قياس دقيق) */
    private fun wrapArabic(text: String, maxChars: Int): List<String> {
        if (text.length <= maxChars) return listOf(text)
        val words = text.split(" ")
        val lines = mutableListOf<String>()
        var cur = StringBuilder()
        for (w in words) {
            if (cur.length + w.length + 1 > maxChars && cur.isNotEmpty()) {
                lines.add(cur.toString().trim()); cur = StringBuilder()
            }
            cur.append(w).append(' ')
        }
        if (cur.isNotEmpty()) lines.add(cur.toString().trim())
        return lines
    }
}
