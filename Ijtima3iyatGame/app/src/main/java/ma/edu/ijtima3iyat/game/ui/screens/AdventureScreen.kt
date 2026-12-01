package ma.edu.ijtima3iyat.game.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import ma.edu.ijtima3iyat.game.audio.SoundManager
import ma.edu.ijtima3iyat.game.data.*
import ma.edu.ijtima3iyat.game.ui.*
import ma.edu.ijtima3iyat.game.ui.HeadingStyles

/**
 * نمط المغامرة v1.8 — توسعة كبرى:
 * 60 مرحلة (35 مرحلة درساً من المقرر + 25 مرحلة مراجعة مركبة) × 20 مستوى لكل مرحلة × 10 أسئلة.
 * أنواع الأسئلة داخل المستوى: QCM + صح/خطأ + إكمال الفراغ + سحب وإفلات (ترتيب/تصنيف).
 */

const val LEVELS_PER_STAGE = 20
const val QUESTIONS_PER_LEVEL = 10

/** مستوى مطلق (1..1200) حسب المرحلة والمستوى */
fun levelIndex(stage: Int, level: Int): Int = (stage - 1) * LEVELS_PER_STAGE + level
fun totalLevels(): Int = AdventureMap.stages.size * LEVELS_PER_STAGE

enum class StageKind(val label: String) { LESSON("درس"), REVIEW("مراجعة") }

/** مرحلة من خريطة المغامرة: مرحلة درس أو مرحلة مراجعة مركّبة */
interface AdventureStage {
    val id: Int
    val kind: StageKind
    val component: Component
    val title: String
    val summary: String
    val keyTerms: List<String>
    /** أسماء الدروس المقررة التي تُسحب منها أسئلة المرحلة */
    val lessonNames: List<String>
}

/** مرحلة مراجعة مركّبة: أسئلة من عدة دروس من نفس المكون (دون محتوى خارج المقرر) */
class ReviewStage(
    override val id: Int,
    override val component: Component,
    override val title: String,
    private val _summary: String,
    private val _lessons: List<String>
) : AdventureStage {
    override val kind: StageKind = StageKind.REVIEW
    override val summary: String get() = _summary
    override val keyTerms: List<String> get() = emptyList()
    override val lessonNames: List<String> get() = _lessons
}

/**
 * خريطة المغامرة v1.8: 60 مرحلة = 35 مرحلة درساً (المقرر كاملاً) + 25 مرحلة مراجعة مركّبة
 * (تختبر عبر دروس متعددة من نفس المكون بتراكيب متنوعة، دون إحداث محتوى جديد خارج المقرر).
 */
object AdventureMap {
    private fun review(id: Int, comp: Component, title: String, vararg lessons: String): ReviewStage =
        ReviewStage(id, comp, title,
            "مرحلة مراجعة مركّبة تجمع أسئلة من دروس: ${lessons.joinToString("، ")}",
            lessons.toList())

    val stages: List<AdventureStage> = buildList {
        QuestionBank.lessons.forEach { ls ->
            add(object : AdventureStage {
                override val id: Int = size + 1
                override val kind: StageKind = StageKind.LESSON
                override val component: Component = ls.component
                override val title: String = ls.title
                override val summary: String = ls.summary
                override val keyTerms: List<String> = ls.keyTerms
                override val lessonNames: List<String> = listOf(ls.title)
            })
        }
        // 25 مرحلة مراجعة مركّبة من دروس المقرر (المراحل 36-60)
        add(review(36, Component.HISTORY, "مراجعة الرأسمالية والاستعمار",
            "ازدهار الرأسمالية الأوربية", "الإمبريالية وليدة الرأسمالية", "الضغط الاستعماري على المغرب", "انهيار الإمبراطورية العثمانية", "الحرب العالمية الأولى"))
        add(review(37, Component.HISTORY, "مراجعة أزمات الحروب",
            "أزمة 1929", "الأنظمة الدكتاتورية: النازية", "الحرب العالمية الثانية", "الحرب العالمية الأولى"))
        add(review(38, Component.HISTORY, "مراجعة القضية الفلسطينية",
            "القضية الفلسطينية", "انهيار الإمبراطورية العثمانية", "الحرب العالمية الثانية"))
        add(review(39, Component.HISTORY, "مراجعة الكفاح الوطني",
            "المغرب: الكفاح من أجل الاستقلال", "الضغط الاستعماري على المغرب"))
        add(review(40, Component.HISTORY, "مراجعة بناء الدولة",
            "بناء الدولة المغربية الحديثة", "المغرب: الكفاح من أجل الاستقلال"))
        add(review(41, Component.HISTORY, "مراجعة التاريخ الشاملة 1",
            "ازدهار الرأسمالية الأوربية", "الإمبريالية وليدة الرأسمالية", "الضغط الاستعماري على المغرب", "الحرب العالمية الأولى"))
        add(review(42, Component.HISTORY, "مراجعة التاريخ الشاملة 2",
            "انهيار الإمبراطورية العثمانية", "أزمة 1929", "الأنظمة الدكتاتورية: النازية"))
        add(review(43, Component.HISTORY, "مراجعة التاريخ الشاملة 3",
            "الحرب العالمية الثانية", "القضية الفلسطينية", "المغرب: الكفاح من أجل الاستقلال"))
        add(review(44, Component.HISTORY, "مراجعة التاريخ الشاملة 4",
            "بناء الدولة المغربية الحديثة", "المغرب: الكفاح من أجل الاستقلال", "القضية الفلسطينية"))
        add(review(45, Component.GEOGRAPHY, "مراجعة المغرب العربي",
            "المغرب العربي: الوحدة والتنوع", "المغرب العربي: التكامل والتحديات", "اتحاد المغرب العربي"))
        add(review(46, Component.GEOGRAPHY, "مراجعة التكتلات الإقليمية",
            "الاتحاد الأوربي: الإمكانيات", "الاتحاد الأوربي: الاندماج والمنافسة", "معيقات التكتلات الجهوية", "اتحاد المغرب العربي"))
        add(review(47, Component.GEOGRAPHY, "مراجعة القوى الاقتصادية",
            "الولايات المتحدة قوة عالمية", "اليابان قوة تكنولوجية", "روسيا ورهانات التحول"))
        add(review(48, Component.GEOGRAPHY, "مراجعة النماذج التنموية",
            "مصر نموذج تنموي عربي", "نيجيريا بين الغنى والضعف", "الولايات المتحدة قوة عالمية"))
        add(review(49, Component.GEOGRAPHY, "مراجعة الجغرافيا الشاملة 1",
            "المغرب العربي: الوحدة والتنوع", "المغرب العربي: التكامل والتحديات", "اتحاد المغرب العربي", "الاتحاد الأوربي: الإمكانيات"))
        add(review(50, Component.GEOGRAPHY, "مراجعة الجغرافيا الشاملة 2",
            "الاتحاد الأوربي: الاندماج والمنافسة", "معيقات التكتلات الجهوية", "الولايات المتحدة قوة عالمية"))
        add(review(51, Component.GEOGRAPHY, "مراجعة الجغرافيا الشاملة 3",
            "اليابان قوة تكنولوجية", "روسيا ورهانات التحول", "مصر نموذج تنموي عربي", "نيجيريا بين الغنى والضعف"))
        add(review(52, Component.GEOGRAPHY, "مراجعة النهج الجغرافي",
            "النهج الجغرافي", "معيقات التكتلات الجهوية"))
        add(review(53, Component.CITIZENSHIP, "مراجعة المشاركة والمجتمع",
            "المشاركة حق وواجب", "معالجة مشكل اجتماعي", "مسؤولية الدولة"))
        add(review(54, Component.CITIZENSHIP, "مراجعة التضامن والتخليق",
            "مؤسسة محمد الخامس للتضامن", "تخليق الحياة العامة", "حقوقي الدستورية"))
        add(review(55, Component.CITIZENSHIP, "مراجعة التراث والموارد",
            "الحفاظ على التراث", "الحفاظ على الموارد الطبيعية", "نتقاسم الكرة الأرضية"))
        add(review(56, Component.CITIZENSHIP, "مراجعة المغرب والعالم",
            "المغرب وحوار الأديان", "المغرب والسلم العالمي", "برامج إعلامية لقيم المواطنة"))
        add(review(57, Component.CITIZENSHIP, "مراجعة المواطنة الشاملة 1",
            "المشاركة حق وواجب", "معالجة مشكل اجتماعي", "مسؤولية الدولة", "مؤسسة محمد الخامس للتضامن"))
        add(review(58, Component.CITIZENSHIP, "مراجعة المواطنة الشاملة 2",
            "تخليق الحياة العامة", "حقوقي الدستورية", "الحفاظ على التراث", "الحفاظ على الموارد الطبيعية"))
        add(review(59, Component.CITIZENSHIP, "مراجعة المواطنة الشاملة 3",
            "نتقاسم الكرة الأرضية", "المغرب وحوار الأديان", "المغرب والسلم العالمي", "برامج إعلامية لقيم المواطنة"))
        add(review(60, Component.HISTORY, "الامتحان الكبير — كل المكونات",
            "ازدهار الرأسمالية الأوربية", "الحرب العالمية الثانية", "المغرب: الكفاح من أجل الاستقلال", "المغرب العربي: الوحدة والتنوع", "الاتحاد الأوربي: الإمكانيات", "الولايات المتحدة قوة عالمية", "الحفاظ على التراث", "نتقاسم الكرة الأرضية"))
    }

    val size: Int get() = stages.size

    fun stageAt(stage: Int): AdventureStage = stages[((stage - 1).coerceIn(0, stages.size - 1))]
}

/**
 * اسم وصفي لكل مستوى (1..20) — يظهر في بطاقة المستوى.
 * v1.9: الاسم يطابق محتوى المستوى حرفياً — المستويات تدور في حلقة من 4 أنواع:
 * تشخيص (QCM+صح/خطأ) → تعميق (+فراغ) → ترتيب زمني → تصنيف، مع ترقيم الدورة.
 */
fun levelTitle(lv: Int): String {
    val cycle = (lv - 1) / 4 + 1   // رقم الدورة (كل 4 مستويات)
    return when ((lv - 1) % 4) {
        0 -> if (lv <= 4) "المستوى $lv — تشخيص: QCM وصح/خطأ" else "المستوى $lv — تشخيص الدورة $cycle: QCM وصح/خطأ"
        1 -> if (lv <= 4) "المستوى $lv — تعميق: + إكمال الفراغ" else "المستوى $lv — تعميق الدورة $cycle: + إكمال الفراغ"
        2 -> if (lv <= 4) "المستوى $lv — ترتيب زمني بالسحب" else "المستوى $lv — ترتيب زمني بالدورة $cycle بالسحب"
        else -> if (lv <= 4) "المستوى $lv — تصنيف بالسحب والإفلات" else "المستوى $lv — تصنيف الدورة $cycle بالسحب والإفلات"
    }
}

/** غلاف لسؤال قابل للتعديل (تتبع الجواب) */
class QuizItem(val question: Question) {
    var answeredCorrectly: Boolean = false
}

@Composable
fun AdventureScreen(
    player: PlayerState,
    onExit: () -> Unit,
    onFinishedStage: (stage: Int, xpGained: Int, coinsGained: Int, bestStreak: Int) -> Unit
) {
    var phase by remember { mutableStateOf("map") }        // map | levels | play | result
    var currentStage by remember(player.adventureStage) { mutableIntStateOf(player.adventureStage.coerceIn(1, AdventureMap.size)) }
    var quiz by remember { mutableStateOf(listOf<QuizItem>()) }
    var fillTasks by remember { mutableStateOf(listOf<FillBlank>()) }
    var orderTasks by remember { mutableStateOf(listOf<OrderItem>()) }
    var sortTasks by remember { mutableStateOf(listOf<SortItem>()) }
    var qIndex by remember { mutableIntStateOf(0) }
    var hearts by remember { mutableIntStateOf(3) }
    var score by remember { mutableIntStateOf(0) }
    var selected by remember { mutableStateOf(-1) }
    var confettiTrigger by remember { mutableIntStateOf(0) }
    var timeLeft by remember { mutableIntStateOf(30) }
    var shakeFlag by remember { mutableStateOf(false) }
    var bestStreak by remember { mutableIntStateOf(0) }
    var runStreak by remember { mutableIntStateOf(0) }
    var playingStage by remember { mutableIntStateOf(1) }
    var playingLevel by remember { mutableIntStateOf(1) }
    // حالة إجابة الأسئلة التفاعلية (فراغ/ترتيب/تصنيف): معرّف العنصر المجاب
    var answeredFill by remember { mutableStateOf(-1) }
    var answeredOrder by remember { mutableStateOf(-1) }
    var answeredSort by remember { mutableStateOf(-1) }

    /**
     * v1.9: تجهيز أسئلة المستوى — أسئلة فريدة لا تتكرر داخل المرحلة وتحترم اسم المستوى.
     * 1) بذرة حتمية (seed) ثابتة = (المرحلة × 1000 + المستوى): نفس المستوى = نفس الأسئلة دائماً — الاسم يطابق المحتوى.
     * 2) إزاحة حتمية عبر المستويات: المستوى n يبدأ من عنصر n×d من مجموعة المرحلة — كل مستوى
     *    يستهلك أسئلة مختلفة، فلا يتكرر سؤال داخل المرحلة الواحدة إلا بعد استنفاد المجموعة
     *    (عندها يُكمل بالمتبقي ثم يدور بترتيب مغاير).
     * 3) أنواع الأسئلة تطابق اسم المستوى حرفياً:
     *    - مستويات «تشخيص» (1، 5، 9...) → QCM + صح/خطأ فقط
     *    - مستويات «تعميق» (2، 6، 10...) → QCM + صح/خطأ + إكمال الفراغ
     *    - مستويات «ترتيب» (3، 7، 11...) → QCM + ترتيب زمني بالسحب
     *    - مستويات «تصنيف» (4، 8، 12...) → QCM + تصنيف بالسحب والإفلات
     */
    fun startLevel(stage: Int, level: Int) {
        val st = AdventureMap.stageAt(stage)
        playingStage = stage
        playingLevel = level
        // v1.9: بذرة المرحلة ثابتة — ترتيب أسئلة المرحلة واحد، والمستويات تستطفح منه تباعاً
        val stageRnd = java.util.Random(stage.toLong() * 1000L)
        // v1.9: أسئلة من دروس المرحلة (مرحلة درس = درس واحد؛ مرحلة مراجعة = عدة دروس)
        val lessonNames = st.lessonNames
        val sameComponent = QuestionBank.allQuestions.filter { it.component == st.component }
        val lessonPool = sameComponent.filter {
            lessonNames.any { ln -> it.lessonName.contains(ln.substringBefore(':'), ignoreCase = true) || it.lessonName == ln }
        }
        // v1.9: إن لم تكفِ أسئلة دروس المرحلة (20 مستوى × 10) نرقّي إلى أسئلة المكون كاملاً
        val mcqPool = if (lessonPool.size >= QUESTIONS_PER_LEVEL * 2) lessonPool else (lessonPool + sameComponent.filter { it !in lessonPool })
        val tfPool = mcqPool.filter { it.type == QuestionType.TRUE_FALSE }
        val mcqOnly = mcqPool.filter { it.type == QuestionType.MCQ }.withShuffledChoices()
        // v1.9: خلط المرحلة الواحد (ثابت لكل مستوياتها) — نفس المرحلة = نفس مجموعة الأسئلة
        val mcqShuffled = mcqOnly.shuffled(stageRnd)
        val tfShuffled = tfPool.shuffled(stageRnd)
        // v1.9: أنواع مطابقة لاسم المستوى حرفياً — بلا مفاجآت
        val phaseKind = (level - 1) % 4   // 0 تشخيص، 1 تعميق، 2 ترتيب، 3 تصنيف
        val nFill = if (phaseKind == 1) 2 else 0
        val nOrder = if (phaseKind == 2) 1 else 0
        val nSort = if (phaseKind == 3) 1 else 0
        // v1.9: المؤشر الاستهلاكي التراكمي — المستوى n يستهلك من موضع مجموع ما استهلكته
        // المستويات قبله: كل سؤال يُستهلك مرة واحدة كاملة قبل أن تعيد الدورة استخدامه
        // (فجوة ≥ floor(pool/need) مستوى بين تكرار أي سؤال — أدنى تكرار رياضي ممكن)
        val need = maxOf(QUESTIONS_PER_LEVEL - nFill - nOrder - nSort - 2, 1)
        val mcqCursor = ((level - 1) * 8) % maxOf(mcqShuffled.size, 1)   // 8 = متوسط استهلاك مستوى
        val rotatedMcq = mcqShuffled.drop(mcqCursor) + mcqShuffled.take(mcqCursor)
        val chosenMcq = rotatedMcq.take(need)
        // v1.9: صح/خطأ بمؤشر تراكمي مستقل (2 لكل مستوى)
        val tfCursor = ((level - 1) * 2) % maxOf(tfShuffled.size, 1)
        val rotatedTf = tfShuffled.drop(tfCursor) + tfShuffled.take(tfCursor)
        val chosenTf = rotatedTf.take(2)
        // ترتيب داخل المستوى حتمي أيضاً (نفس المستوى = نفس التجربة دائماً)
        val levelRnd = java.util.Random(stage.toLong() * 1000L + level.toLong())
        quiz = (chosenMcq + chosenTf).shuffled(levelRnd).map { QuizItem(it) }
        qIndex = 0; hearts = 3; score = 0; runStreak = 0; bestStreak = 0
        selected = -1; shakeFlag = false
        answeredFill = -1; answeredOrder = -1; answeredSort = -1
        // v1.9: الفراغ/الترتيب/التصنيف بمؤشر تراكمي مستقل لكل نوع (لا تكرار قبل اكتمال الدورة)
        val comp = st.component
        val fillsAll = QuestionBankExtra.fillBlanks.filter { it.component == comp }.shuffled(stageRnd)
        val ordersAll = QuestionBankExtra.orderItems.filter { it.component == comp }.shuffled(stageRnd)
        val sortsAll = QuestionBankExtra.sortItems.filter { it.component == comp }.shuffled(stageRnd)
        val fillCursor = ((level - 1) / 4 * 2) % maxOf(fillsAll.size, 1)     // مستويات التعميق فقط (1 من كل 4)
        val orderCursor = ((level - 1) / 4 * 1) % maxOf(ordersAll.size, 1)   // مستويات الترتيب فقط
        val sortCursor = ((level - 1) / 4 * 1) % maxOf(sortsAll.size, 1)     // مستويات التصنيف فقط
        fillTasks = if (nFill > 0) (fillsAll.drop(fillCursor) + fillsAll.take(fillCursor)).take(nFill) else emptyList()
        orderTasks = if (nOrder > 0) (ordersAll.drop(orderCursor) + ordersAll.take(orderCursor)).take(nOrder) else emptyList()
        sortTasks = if (nSort > 0) (sortsAll.drop(sortCursor) + sortsAll.take(sortCursor)).take(nSort) else emptyList()
        phase = "play"
    }

    /** إجابة سؤال تفاعلي (فراغ/ترتيب/تصنيف): احتساب النقاط والقلوب */
    fun answerInteractive(correct: Boolean, xp: Int) {
        if (correct) {
            score += xp
            runStreak++
            bestStreak = maxOf(bestStreak, runStreak)
            SoundManager.play(SoundManager.Sfx.CORRECT)
            confettiTrigger++
        } else {
            hearts--
            runStreak = 0
            shakeFlag = true
            SoundManager.play(SoundManager.Sfx.WRONG)
            SoundManager.vibrate(60)
        }
    }

    // ============ مشهد الخريطة: اختيار المرحلة ============
    if (phase == "map") {
        Column(
            Modifier.fillMaxSize().animatedGameBackground().verticalScroll(rememberScrollState()).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("🗺️ خريطة المغامرة", color = Color.White, style = HeadingStyles.screenTitle, textAlign = TextAlign.Center)
            Text(
                "60 مرحلة × 20 مستوى — كل مستوى 10 أسئلة\n35 مرحلة دروس المقرر + 25 مرحلة مراجعة مركّبة",
                color = Color(0xFFD7DEE8), fontSize = 12.sp, textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(14.dp))
            // شبكة المراحل: 6 أعمدة (10 صفوف) داخل ارتفاع مضبوط — تمرير داخلي مريح
            LazyVerticalGrid(
                columns = GridCells.Fixed(6),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth().height(620.dp)
            ) {
                items(AdventureMap.stages) { st ->
                    val clearedAll = levelIndex(st.id, LEVELS_PER_STAGE) < player.adventureLevel
                    val anyUnlocked = st.id <= player.adventureStage
                    val isChosen = st.id == currentStage
                    StageBadge(
                        stage = st.id,
                        unlocked = anyUnlocked,
                        cleared = clearedAll,
                        modifier = Modifier
                            .pulse(minScale = 1f, maxScale = if (isChosen) 1.12f else 1f, period = if (isChosen) 900 else 6000)
                            .border(
                                width = if (isChosen) 3.dp else 0.dp,
                                color = if (isChosen) Color(0xFFFFD54F) else Color.Transparent,
                                shape = RoundedCornerShape(8.dp)
                            ),
                        onClick = if (anyUnlocked) {
                            {
                                SoundManager.play(SoundManager.Sfx.CLICK)
                                currentStage = st.id
                            }
                        } else null
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            // زر واحد يحمل اسم المرحلة المختارة (v1.8: داكن بإطار ذهبي ونص فاتح ساطع)
            val chosen = AdventureMap.stageAt(currentStage)
            val statusLabel = when {
                levelIndex(chosen.id, LEVELS_PER_STAGE) < player.adventureLevel ->
                    "منجزة ✓ — أعد أي مستوى للمراجعة"
                levelIndex(chosen.id, 1) <= player.adventureLevel -> "أكملت بعض مستوياتها"
                else -> "متاحة الآن ▶"
            }
            Button(
                onClick = {
                    SoundManager.play(SoundManager.Sfx.START)
                    phase = "levels"
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (levelIndex(chosen.id, LEVELS_PER_STAGE) < player.adventureLevel) Color(0xFF1E3A2A) else Color(0xFF1C2640)
                ),
                border = androidx.compose.foundation.BorderStroke(2.5.dp, Color(0xFFFFB300)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 76.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "▶ ${chosen.kind.label} ${chosen.id}: ${chosen.title}",
                        fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold, maxLines = 2, overflow = TextOverflow.Ellipsis,
                        color = Color(0xFFFFECB3), textAlign = TextAlign.Center, lineHeight = 20.sp
                    )
                    Text(statusLabel, fontSize = 10.5.sp, color = Color(0xFFB0BEC5))
                }
            }
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = onExit) { Text("⬅ رجوع", color = Color(0xFF9FA8DA)) }
        }
        return
    }

    // ============ مشهد المستويات داخل المرحلة ============
    if (phase == "levels") {
        val st = currentStage.coerceIn(1, AdventureMap.size)
        val stg = AdventureMap.stageAt(st)
        Column(
            Modifier.fillMaxSize().animatedGameBackground().verticalScroll(rememberScrollState()).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "🗺️ ${if (stg.kind == StageKind.REVIEW) "مرحلة مراجعة" else "المرحلة $st"}: ${stg.title}",
                color = Color.White, style = HeadingStyles.sectionTitle, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                "${stg.component.label} — 20 مستوى × 10 أسئلة",
                color = Color(0xFFD7DEE8), fontSize = 12.sp, textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(14.dp))

            // v1.8: عرض 20 مستوى في شبكة عمودين (بطاقات مدمجة قابلة للتمرير)
            (1..LEVELS_PER_STAGE).chunked(2).forEach { rowLevels ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    rowLevels.forEach { lv ->
                        val unlocked = levelIndex(st, lv) <= player.adventureLevel
                        val cleared = levelIndex(st, lv) < player.adventureLevel
                        LevelTile(
                            level = lv,
                            title = levelTitle(lv),
                            unlocked = unlocked,
                            cleared = cleared,
                            onClick = if (unlocked) { { startLevel(st, lv) } } else null,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (rowLevels.size == 1) Spacer(Modifier.weight(1f))
                }
                Spacer(Modifier.height(8.dp))
            }

            Spacer(Modifier.height(6.dp))
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1C2640)), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text("📘 ملخص ${if (stg.kind == StageKind.REVIEW) "المرحلة" else "الدرس"}", color = Color(0xFFFFD54F), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Spacer(Modifier.height(4.dp))
                    Text(stg.summary, color = Color.White, fontSize = 12.sp, lineHeight = 19.sp)
                    if (stg.keyTerms.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Text("🔑 ${stg.keyTerms.joinToString(" • ")}", color = Color(0xFFFFD54F), fontSize = 11.sp)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            TextButton(onClick = { SoundManager.play(SoundManager.Sfx.WHOOSH); phase = "map" }) {
                Text("⬅ رجوع للخريطة", color = Color(0xFF9FA8DA))
            }
        }
        return
    }

    // ============ مشهد النتيجة ============
    if (phase == "result") {
        val passed = hearts > 0
        val xpGain = score
        val coinsGain = score / 2
        val answeredTotal = quiz.size
        LaunchedEffect(Unit) {
            if (passed) {
                SoundManager.play(SoundManager.Sfx.WIN)
                SoundManager.vibrateVictory()
                onFinishedStage(playingStage, xpGain, coinsGain, bestStreak)
            } else {
                SoundManager.play(SoundManager.Sfx.LOSE)
                SoundManager.vibrate(120)
            }
        }
        Box(Modifier.fillMaxSize().animatedGameBackground()) {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                val stg = AdventureMap.stageAt(playingStage)
                ResultBoard(
                    emoji = if (passed) "🎉" else "💪",
                    title = if (passed) "أنجزت المستوى $playingLevel من المرحلة $playingStage" else "استنفدت القلوب",
                    subtitle = stg.title,
                    stars = if (passed && answeredTotal > 0) ((quiz.count { it.answeredCorrectly } + fillTasks.size + orderTasks.size + sortTasks.size) * 5 / (answeredTotal + fillTasks.size + orderTasks.size + sortTasks.size)).coerceIn(0, 5) else 0,
                    stats = listOf(
                        "$score" to "النقاط المكتسبة",
                        "$xpGain" to "مكسب الخبرة XP",
                        "${hearts.coerceAtLeast(0)}/3" to "القلوب المتبقية",
                        "$bestStreak" to "أفضل متتالية"
                    ),
                    success = passed,
                    extraContent = {
                        if (passed) {
                            Spacer(Modifier.height(8.dp))
                            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF26304E))) {
                                Column(Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("📘 ملخص ${if (stg.kind == StageKind.REVIEW) "المرحلة" else "الدرس"}", color = Color(0xFFFFD54F), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Spacer(Modifier.height(6.dp))
                                    Text(stg.summary, color = Color.White, fontSize = 13.sp, lineHeight = 21.sp, textAlign = TextAlign.Center)
                                    if (stg.keyTerms.isNotEmpty()) {
                                        Spacer(Modifier.height(8.dp))
                                        Text("🔑 ${stg.keyTerms.joinToString(" • ")}", color = Color(0xFFFFD54F), fontSize = 11.sp, textAlign = TextAlign.Center)
                                    }
                                }
                            }
                        }
                    },
                    primaryLabel = "↩ رجوع إلى المستويات",
                    onPrimary = {
                        SoundManager.play(SoundManager.Sfx.CLICK)
                        phase = "levels"
                    },
                    shareText = "🎓 مغامرة الاجتماعيات\n" +
                        (if (passed) "🎉 أنجزت المستوى $playingLevel من المرحلة $playingStage" else "💪 جاّد في المستوى $playingLevel من المرحلة $playingStage") +
                        "\n📋 الدرس: " + (stg.title) +
                        "\n⭐ النقاط: $score | 🔥 أفضل متتالية: $bestStreak" +
                        "\n🗺️ مستوياتي المنجزة: ${player.adventureLevel}/${totalLevels()}" +
                        "\n📱 جرّب التطبيق: مغامرة الاجتماعيات — السنة الثالثة إعدادي"
                )
            }
            ConfettiOverlay(trigger = if (passed) 1 else 0)
        }
        return
    }

    // ============ مشهد اللعب ============
    // تسلسل موحد: QCM/TF أولاً ثم الفراغ ثم الترتيب ثم التصنيف
    val totalItems = quiz.size + fillTasks.size + orderTasks.size + sortTasks.size
    val currentFill = fillTasks.getOrNull(qIndex - quiz.size)
    val currentOrder = orderTasks.getOrNull(qIndex - quiz.size - fillTasks.size)
    val currentSort = sortTasks.getOrNull(qIndex - quiz.size - fillTasks.size - orderTasks.size)
    val q = quiz.getOrNull(qIndex)
    if (qIndex >= totalItems) {
        phase = "result"
        return
    }

    // مؤقت الأسئلة الاختيارية فقط
    val isChoiceQ = q != null
    if (isChoiceQ) {
        LaunchedEffect(qIndex) {
            timeLeft = 30
            while (timeLeft > 0 && selected == -1 && phase == "play") {
                delay(1000)
                timeLeft--
                if (timeLeft in 1..5) SoundManager.play(SoundManager.Sfx.TICK)
            }
            if (timeLeft == 0 && selected == -1 && phase == "play") {
                selected = -2
                hearts--
                shakeFlag = true
                SoundManager.play(SoundManager.Sfx.WRONG)
                SoundManager.vibrate(60)
            }
        }
    }

    Box(Modifier.fillMaxSize().animatedGameBackground()) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // شريط أعلى
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("❤️".repeat(hearts.coerceAtLeast(0)), fontSize = 16.sp)
                Spacer(Modifier.weight(1f))
                Text("م$playingLevel • سؤال ${qIndex + 1}/$totalItems", color = Color.White, fontSize = 13.sp)
                Spacer(Modifier.weight(1f))
                Text("⭐ $score", color = Color(0xFFFFD54F), fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(10.dp))
            if (isChoiceQ) TimerBar(timeLeft, 30)
            Spacer(Modifier.height(14.dp))

            // ===== سؤال QCM / صح-خطأ =====
            if (q != null) {
                QuestionCard(
                    text = q.question.prompt,
                    tag = "${q.question.component.label} • ${q.question.difficulty.label} • ${AdventureMap.stageAt(playingStage).title}"
                )
                Spacer(Modifier.height(16.dp))
                q.question.choices.forEachIndexed { i, choice ->
                    val isCorrect = i == q.question.correctIndex
                    val bg = when {
                        selected == -1 || selected == -2 -> Color(0xFF283593)
                        i == selected && isCorrect -> Color(0xFF2E7D32)
                        i == selected && !isCorrect -> Color(0xFFC62828)
                        isCorrect -> Color(0xFF2E7D32)
                        else -> Color(0xFF283593)
                    }
                    Button(
                        onClick = {
                            if (selected != -1) return@Button
                            selected = i
                            q.answeredCorrectly = (i == q.question.correctIndex)
                            if (q.answeredCorrectly) {
                                score += q.question.difficulty.xp
                                runStreak++
                                bestStreak = maxOf(bestStreak, runStreak)
                                SoundManager.play(SoundManager.Sfx.CORRECT)
                                confettiTrigger++
                            } else {
                                hearts--
                                runStreak = 0
                                shakeFlag = true
                                SoundManager.play(SoundManager.Sfx.WRONG)
                                SoundManager.vibrate(60)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = bg),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 5.dp)
                            .heightIn(min = 56.dp)
                            .shake(shakeFlag && selected == i && i != q.question.correctIndex)
                    ) {
                        // v1.8: النص الطويل يلتف على عدة أسطر بدل الاقتصاد — لا اختفاء بعد الآن
                        Text(
                            choice, color = Color.White, fontSize = 15.5.sp, textAlign = TextAlign.Center,
                            lineHeight = 21.sp, modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // ===== إكمال الفراغ =====
            if (currentFill != null) {
                FillBlankCard(
                    fill = currentFill,
                    answered = answeredFill == currentFill.id,
                    onAnswered = { correct ->
                        answeredFill = currentFill.id
                        answerInteractive(correct, currentFill.difficulty.xp)
                    }
                )
            }

            // ===== ترتيب زمني (سحب وإفلات) =====
            if (currentOrder != null) {
                OrderCard(
                    order = currentOrder,
                    answered = answeredOrder == currentOrder.id,
                    onAnswered = { correct ->
                        answeredOrder = currentOrder.id
                        answerInteractive(correct, 30)
                    }
                )
            }

            // ===== تصنيف (سحب وإفلات) =====
            if (currentSort != null) {
                SortCard(
                    sort = currentSort,
                    answered = answeredSort == currentSort.id,
                    onAnswered = { correct ->
                        answeredSort = currentSort.id
                        answerInteractive(correct, 30)
                    }
                )
            }

            // زر «التالي» بعد إجابة أي نوع
            val answeredNow = (q != null && (selected != -1)) || (currentFill != null && answeredFill == currentFill.id) ||
                    (currentOrder != null && answeredOrder == currentOrder.id) || (currentSort != null && answeredSort == currentSort.id)
            if (answeredNow) {
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        SoundManager.play(SoundManager.Sfx.WHOOSH)
                        selected = -1
                        shakeFlag = false
                        if (hearts <= 0 || qIndex + 1 >= totalItems) {
                            phase = "result"
                        } else {
                            qIndex++
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00BFA5)),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
                ) {
                    Text(
                        if (qIndex + 1 >= totalItems || hearts <= 0) "🏁 النتيجة" else "التالي ➡",
                        fontSize = 16.sp
                    )
                }
            }
        }
        ConfettiOverlay(trigger = confettiTrigger)
    }
}

/**
 * بطاقة مستوى داخل المرحلة (v1.8: بطاقة داكنة قارية بإطار ملوّن ونص فاتح ساطع،
 * شارة رقمية داكنة بحد ملوّن ورقم فاتح — بناء على طلب المستخدم)
 */
@Composable
private fun LevelTile(
    level: Int,
    title: String,
    unlocked: Boolean,
    cleared: Boolean,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    // ألوان الحالة: إطار ملوّن حاد يميز البطاقة الداكنة عن الخلفية الداكنة
    val bg = when {
        cleared -> Color(0xFF1E3A2A)      // داكن مخضرّ (منجز)
        unlocked -> Color(0xFF20304F)      // داكن كحلي (متاح)
        else -> Color(0xFF141A28)          // داكن أعمق (مقفل)
    }
    val accent = when {
        cleared -> Color(0xFF66BB6A)      // أخضر ساطع
        unlocked -> Color(0xFFFFB300)     // كهرماني ساطع
        else -> Color(0xFF546E7A)         // رمادي مزرق باهت
    }
    Card(
        onClick = { onClick?.invoke() },
        enabled = onClick != null,
        colors = CardDefaults.cardColors(containerColor = bg),
        shape = RoundedCornerShape(14.dp),
        elevation = CardDefaults.cardElevation(4.dp),
        border = androidx.compose.foundation.BorderStroke(2.dp, accent),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // شارة رقمية داكنة بحد ملوّن ورقم فاتح ساطع
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .background(Color(0xFF0D1117), RoundedCornerShape(10.dp))
                    .border(1.5.dp, accent, RoundedCornerShape(10.dp))
            ) {
                Text(
                    if (cleared) "✓" else if (unlocked) "$level" else "🔒",
                    color = accent, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                // v1.8: الاسم يظهر فاتحاً ساطعاً ويلتف لسطرين إن طال
                Text(
                    title, color = Color(0xFFF4F6FB), fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold,
                    lineHeight = 17.sp, maxLines = 2, overflow = TextOverflow.Ellipsis
                )
                Text(
                    if (cleared) "منجز ✓" else "10 أسئلة • 3 قلوب",
                    color = Color(0xFFB0BEC5), fontSize = 10.sp, fontWeight = FontWeight.Medium
                )
            }
        }
    }
}
