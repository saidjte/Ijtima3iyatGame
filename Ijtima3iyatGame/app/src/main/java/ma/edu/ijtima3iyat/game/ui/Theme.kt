package ma.edu.ijtima3iyat.game.ui

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.sp
import ma.edu.ijtima3iyat.game.R

/**
 * هوية التطبيق البصرية v1.9 — خطوط متعددة لإبراز العناوين:
 * - Cairo: خط الواجهة العام (النصوص والأزرار)
 * - Tajawal ExtraBold: العناوين الكبرى (شاشات الأنماط) — عريض حاد وواضح
 * - Amiri: نصوص الدروس في نمط المراجعة — خط نسخي مريح للقراءة الطويلة
 */

val CairoAppFontFamily = FontFamily(
    Font(R.font.cairo, weight = FontWeight.Normal),
    Font(R.font.cairo, weight = FontWeight.W500),
    Font(R.font.cairo, weight = FontWeight.W600),
    Font(R.font.cairo, weight = FontWeight.Bold),
    Font(R.font.cairo, weight = FontWeight.Black)
)

/** v1.9: خط العناوين الكبرى — Tajawal ExtraBold (عريض حاد عالي الوضوح) */
val HeadingFontFamily = FontFamily(
    Font(R.font.tajawal_extrabold, weight = FontWeight.ExtraBold),
    Font(R.font.tajawal_bold, weight = FontWeight.Bold)
)

/** v1.9: خط الدروس — Amiri النسخي الكلاسيكي لقراءة النصوص الطويلة */
val LessonFontFamily = FontFamily(
    Font(R.font.amiri_regular, weight = FontWeight.Normal),
    Font(R.font.amiri_bold, weight = FontWeight.Bold)
)

/** أنماط العناوين الجاهزة — تستعمل في كل الشاشات لإبراز العناوين بخطوط مختلفة
 * v2.0: اتجاه فقرة صريح RTL في كل الأنماط حتى مع النصوص التي تبدأ بمقاطع رقمية أو لاتينية */
object HeadingStyles {
    /** عنوان الشاشة الرئيسي (خريطة المغامرة، نمط...) — Tajawal ExtraBold كبير */
    val screenTitle = TextStyle(
        fontFamily = HeadingFontFamily, fontWeight = FontWeight.ExtraBold,
        fontSize = 26.sp, lineHeight = 34.sp,
        textDirection = TextDirection.Rtl
    )

    /** عنوان القسم/المرحلة — Tajawal Bold متوسط */
    val sectionTitle = TextStyle(
        fontFamily = HeadingFontFamily, fontWeight = FontWeight.Bold,
        fontSize = 18.sp, lineHeight = 25.sp,
        textDirection = TextDirection.Rtl
    )

    /** عنوان الدرس في المراجعة — Amiri Bold (طابع كتاب/مدرسة) */
    val lessonTitle = TextStyle(
        fontFamily = LessonFontFamily, fontWeight = FontWeight.Bold,
        fontSize = 19.sp, lineHeight = 27.sp,
        textDirection = TextDirection.Rtl
    )

    /** نص الدرس الكامل — Amiri Regular مريح للقراءة الطويلة */
    val lessonBody = TextStyle(
        fontFamily = LessonFontFamily, fontWeight = FontWeight.Normal,
        fontSize = 15.sp, lineHeight = 26.sp,
        textDirection = TextDirection.Rtl
    )

    /** المصطلح — Amiri Bold بارز */
    val lessonTerm = TextStyle(
        fontFamily = LessonFontFamily, fontWeight = FontWeight.Bold,
        fontSize = 15.sp, lineHeight = 21.sp,
        textDirection = TextDirection.Rtl
    )
}

/** ألوان اللعبة المركزية */
object GameColors {
    val DeepSpace = androidx.compose.ui.graphics.Color(0xFF0F1424)
    val Indigo = androidx.compose.ui.graphics.Color(0xFF1A237E)
    val DeepPurple = androidx.compose.ui.graphics.Color(0xFF311B92)
    val RoyalPurple = androidx.compose.ui.graphics.Color(0xFF7C4DFF)
    val CardDark = androidx.compose.ui.graphics.Color(0xFF1C2640)
    val CardDark2 = androidx.compose.ui.graphics.Color(0xFF26304E)
    val Gold = androidx.compose.ui.graphics.Color(0xFFFFD54F)
    val Teal = androidx.compose.ui.graphics.Color(0xFF00BFA5)
    val GreenOk = androidx.compose.ui.graphics.Color(0xFF81C784)
    val RedError = androidx.compose.ui.graphics.Color(0xFFEF5350)
    val SoftWhite = androidx.compose.ui.graphics.Color(0xFFE8EAF6)
    val Muted = androidx.compose.ui.graphics.Color(0xFF9FA8DA)
}

/**
 * طباعة موحّدة بخط Cairo — النصوص العربية تُعرض من اليمين لليسار تلقائياً
 * (CompositionLocalProvider يفرض ContentDirection.Rtl في Ijtima3iyatApp)
 */
val CairoTypography = Typography(
    displayLarge = TextStyle(fontFamily = CairoAppFontFamily, fontSize = 34.sp, lineHeight = 44.sp),
    displayMedium = TextStyle(fontFamily = HeadingFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 30.sp, lineHeight = 40.sp),
    bodyLarge = TextStyle(fontFamily = CairoAppFontFamily, fontSize = 17.sp, lineHeight = 28.sp),
    bodyMedium = TextStyle(fontFamily = CairoAppFontFamily, fontSize = 14.sp, lineHeight = 24.sp),
    bodySmall = TextStyle(fontFamily = CairoAppFontFamily, fontSize = 12.sp, lineHeight = 18.sp),
    titleLarge = TextStyle(fontFamily = HeadingFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp, lineHeight = 30.sp),
    titleMedium = TextStyle(fontFamily = HeadingFontFamily, fontWeight = FontWeight.Bold, fontSize = 17.sp, lineHeight = 26.sp),
    labelLarge = TextStyle(fontFamily = CairoAppFontFamily, fontWeight = FontWeight.W600, fontSize = 15.sp, lineHeight = 24.sp),
    labelMedium = TextStyle(fontFamily = CairoAppFontFamily, fontWeight = FontWeight.W600, fontSize = 13.sp, lineHeight = 20.sp)
)
