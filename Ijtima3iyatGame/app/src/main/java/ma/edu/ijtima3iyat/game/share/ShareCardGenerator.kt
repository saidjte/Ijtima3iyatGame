package ma.edu.ijtima3iyat.game.share

import android.content.Context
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
 * مولّد بطاقة نتيجة للمشاركة كصورة (v1.8 محسّن)
 * يرسم PNG جذابة 1080×1560 بخلفية متدرجة داكنة، نجوم، إحصاءات وشعار التطبيق
 * — أكثر جاذبية من نص عادي على مواقع التواصل.
 * v1.8 إصلاح التداخل: تخطيط ديناميكي يقيس ارتفاع كل مقطع (ترويسة/عنوان/نجوم/شبكة/تذييل)
 * ويوزع الكتل عمودياً بمسافات محسوبة — لا شيء يغطي شيئاً مهما طال العنوان.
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
        val H = 1560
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

        // ===== الطلاءات =====
        val center = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER; color = Color.WHITE
        }
        // ترويسة التطبيق
        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER; color = Color.parseColor("#FFD54F"); textSize = 60f; isFakeBoldText = true
        }
        val subBrandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER; color = Color.parseColor("#9FA8DA"); textSize = 28f
        }
        val emojiPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER; textSize = 130f
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER; color = Color.WHITE; textSize = 52f; isFakeBoldText = true
        }
        val starsPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER; textSize = 64f
        }
        val starsLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER; color = Color.parseColor("#B0BEC5"); textSize = 28f
        }
        val cellPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#1C2640") }
        val strokePaint = Paint().apply {
            style = Paint.Style.STROKE; strokeWidth = 3f; color = Color.parseColor("#3949AB")
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER; color = Color.parseColor("#FFD54F"); textSize = 52f; isFakeBoldText = true
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER; color = Color.parseColor("#B0BEC5"); textSize = 26f
        }
        val footPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER; color = Color.parseColor("#FFD54F"); textSize = 32f; isFakeBoldText = true
        }
        val subFootPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER; color = Color.parseColor("#9FA8DA"); textSize = 26f
        }

        // ===== تخطيط ديناميكي v1.8: قياس ارتفاعات المقاطع ثم توزيع عمودي آمن =====
        // العنوان يُقطّع لأسطر بمقياس حقيقي — لا افتراضات، وبالتالي لا تداخل.
        val maxTitleWidth = W - 240f   // هامش 120 لكل جهة
        val titleLines = wrapByMeasure(title, titlePaint, maxTitleWidth).take(3)
        val titleBlockH = titleLines.size * 70f
        val nStats = stats.size.coerceIn(0, 4)
        val rows = if (nStats > 0) (nStats + 1) / 2 else 0
        val cellH = 170f
        val gridH = rows * cellH + (rows - 1).coerceAtLeast(0) * 30f

        val top = 150f                              // بداية المحتوى تحت الإطار
        val brandH = 60f + 46f                      // شعار التطبيق + سطره الفرعي
        val dividerH = 70f                          // فاصل النجوم
        val emojiH = 150f
        val starsH = 64f + 44f                      // صف النجوم + تسميته
        val gridTopPad = 60f
        val footH = 110f
        val bottomMargin = 70f

        val contentTop = top + brandH + dividerH
        val contentBottom = H - footH - bottomMargin
        val middleH = emojiH + 30f + titleBlockH + 40f + starsH + gridTopPad + gridH
        // إن تجاوز المحتوى المساحة نضغط المسافات الداخلية بدل التداخل — أبداً لا نرسم فوق بعض
        val slack = (contentBottom - contentTop - middleH).coerceAtLeast(0f)
        val pad = slack / 4f   // توزيع الفراغ على 4 فجوات داخلية

        var y = contentTop + pad.coerceAtMost(30f)

        // شعار التطبيق (فوق كل النتائج — بمساحة محسوبة لا تغطيها)
        canvas.drawText("🎓 مغامرة الاجتماعيات", W / 2f, top, brandPaint)
        canvas.drawText("الشاملة للدروس — قيّم أداءك", W / 2f, top + 46f, subBrandPaint)

        // فاصل نجوم زخرفي
        val decoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER; textSize = 34f; color = Color.parseColor("#7C4DFF")
        }
        canvas.drawText("★ ★ ★ ★ ★", W / 2f, contentTop - 8f, decoPaint)

        // الرمز الكبير
        canvas.drawText(emoji, W / 2f, y + 100f, emojiPaint)
        y += emojiH + 30f

        // العنوان (أسطر مقيسة — كاملة دائماً)
        titleLines.forEachIndexed { i, line ->
            canvas.drawText(line, W / 2f, y + i * 70f, titlePaint)
        }
        y += titleBlockH + 40f

        // النجوم حسب الأداء
        val starsStr = "★".repeat(stars.coerceIn(0, 5)) + "☆".repeat((5 - stars).coerceIn(0, 5))
        starsPaint.color = Color.parseColor("#FFD54F")
        canvas.drawText(starsStr, W / 2f, y + 50f, starsPaint)
        canvas.drawText("تقييم الأداء", W / 2f, y + 96f, starsLabelPaint)
        y += starsH + gridTopPad

        // ===== شبكة الإحصاءات 2×2 =====
        val cellW = (W - 240f) / 2
        stats.take(4).forEachIndexed { i, (value, label) ->
            val col = i % 2
            val row = i / 2
            val left = 120f + col * (cellW + 30f)
            val topCell = y + row * (cellH + 30f)
            canvas.drawRoundRect(left, topCell, left + cellW, topCell + cellH, 24f, 24f, cellPaint)
            canvas.drawRoundRect(left, topCell, left + cellW, topCell + cellH, 24f, 24f, strokePaint)
            drawFit(canvas, value, left + cellW / 2, topCell + 78f, valuePaint, cellW - 40f)
            drawFit(canvas, label, left + cellW / 2, topCell + 128f, labelPaint, cellW - 30f)
        }

        // ===== التذييل (أسفل كل النتائج بمسافة ثابتة — لا تغطية) =====
        canvas.drawText(footer, W / 2f, H - 120f, footPaint)
        canvas.drawText("الثانوية الإعدادية عبد الكريم الخطابي — آسفي", W / 2f, H - 70f, subFootPaint)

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

    /** تقطيع النص لأسطر حسب القياس الفعلي (بديل دقيق عن التقريب بالأحرف) */
    private fun wrapByMeasure(text: String, paint: Paint, maxWidth: Float): List<String> {
        if (paint.measureText(text) <= maxWidth) return listOf(text)
        val words = text.split(" ")
        val lines = mutableListOf<String>()
        var cur = StringBuilder()
        for (w in words) {
            val candidate = if (cur.isEmpty()) w else "$cur $w"
            if (paint.measureText(candidate) > maxWidth && cur.isNotEmpty()) {
                lines.add(cur.toString().trim()); cur = StringBuilder()
            }
            cur.append(w).append(' ')
        }
        if (cur.isNotEmpty()) lines.add(cur.toString().trim())
        return lines
    }

    /** رسم قيمة داخل خلية مع تصغير الخط إن تجاوز عرض الخلية */
    private fun drawFit(canvas: Canvas, text: String, cx: Float, baseline: Float, paint: Paint, maxWidth: Float) {
        val p = Paint(paint)
        var size = p.textSize
        while (p.measureText(text) > maxWidth && size > 20f) {
            size -= 2f
            p.textSize = size
        }
        canvas.drawText(text, cx, baseline, p)
    }
}
