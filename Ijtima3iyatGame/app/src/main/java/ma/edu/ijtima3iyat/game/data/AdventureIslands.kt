package ma.edu.ijtima3iyat.game.data

/**
 * نمط المغامرة v2.0 — أرخبيل الجزر:
 *
 * 🏛 جزيرة التاريخ (11 مرحلة = 11 درساً)
 * 🌍 جزيرة الجغرافيا (12 مرحلة = 12 درساً)
 * 🤝 جزيرة التربية على المواطنة (12 مرحلة = 12 درساً)
 * ⚖️ جزيرة التعايش (تجمع تاريخ + جغرافيا + مواطنة):
 *     11 مرحلة مركّبة (كل مرحلة تخلط 3 دروس من المكونات الثلاثة) + التحدي الأعظم.
 *
 * كل مرحلة درس لها مستويات = محاور الدرس (من ReviewBank).
 * كل مستوى به أسئلة بقدر ما يمكن استخراجه من درسه دون تكرار داخل المرحلة.
 */

/** نوع الجزيرة */
enum class IslandKind(val emoji: String, val label: String) {
    HISTORY("🏛", "جزيرة التاريخ"),
    GEOGRAPHY("🌍", "جزيرة الجغرافيا"),
    CITIZENSHIP("🤝", "جزيرة التربية على المواطنة"),
    COEXISTENCE("⚖️", "جزيرة التعايش")
}

enum class StageKind(val label: String) {
    LESSON("درس"),
    MIXED("مراجعة مركّبة"),
    FINAL("تحدٍّ أعظم")
}

/** مستوى واحد داخل مرحلة: محور من درس المقرر (أو درس داخل مراحل التعايش المركبة) */
data class IslandLevel(
    val indexInStage: Int,          // 0-based داخل المرحلة
    val title: String,              // اسم المحور (أو اسم الدرس في المراحل المركبة)
    val lessonTitle: String,        // الدرس الذي تُسحب منه أسئلة المستوى
    val component: Component
)

/** مرحلة من خريطة الجزيرة: درس واحد أو مركّب تعايش */
data class IslandStage(
    val id: Int,                    // 1-based عبر كل الجزر
    val islandId: Int,              // 1-based
    val kind: StageKind,
    val title: String,
    val summary: String,
    val keyTerms: List<String>,
    val lessonTitles: List<String>, // دروس المصدر التي تُسحب منها أسئلة المرحلة
    val levels: List<IslandLevel>
) {
    val component: Component
        get() = levels.first().component
}

/** جزيرة كاملة */
data class AdventureIsland(
    val id: Int,                    // 1-based
    val kind: IslandKind,
    val tagline: String,
    val color: Long,
    val stages: List<IslandStage>
) {
    val levelCount: Int get() = stages.sumOf { it.levels.size }
}

object AdventureIslands {

    /** أسماء بديلة تستعملها بعض أسئلة البنك لدروس لها (تجعل المطابقة ممكنة) */
    private val LESSON_ALIASES = mapOf(
        "الحرب الأولى" to "الحرب العالمية الأولى",
        "العثمانيون" to "انهيار الإمبراطورية العثمانية",
        "بناء الدولة الحديثة" to "بناء الدولة المغربية الحديثة",
        "البرامج الإعلامية" to "برامج إعلامية لقيم المواطنة"
    )

    private val lessonCompByTitle: Map<String, Component> =
        QuestionBank.lessons.associate { it.title to it.component }

    /**
     * مطابقة درس سؤال بعنوان درس المقرر — تحسين مطابقة v1.9:
     * يشترط تطابق المكون، ويمنع الأسماء القصيرة (مثل «المغرب») من التطابق الزائف
     * مع كل درس يحتويها، مع جدول أسماء بديلة للأسئلة المختصرة.
     */
    fun questionMatchesLesson(questionLesson: String, questionComponent: Component, lessonTitle: String): Boolean {
        if (lessonCompByTitle[lessonTitle] != questionComponent) return false
        val ql = LESSON_ALIASES[questionLesson.trim()] ?: questionLesson.trim()
        val qc = ql.substringBefore(':').trim()
        val tc = lessonTitle.substringBefore(':').trim()
        if (qc == tc) return true
        // احتواء متبادل بأسماء كافية الطول (تجنّب التطابق الزائف للأسماء القصيرة)
        if (qc.length >= 6 && tc.length >= 6) return qc.contains(tc) || tc.contains(qc)
        return false
    }

    // ============ بناء الأرخبيل ============

    /** محاور كل درس من ReviewBank (مطابقة بالموقع داخل المكون) */
    private fun axesForLesson(lesson: QuestionBank.Lesson): List<String> {
        val sameCompBank = QuestionBank.lessons.filter { it.component == lesson.component }
        val idx = sameCompBank.indexOfFirst { it.title == lesson.title }
        val sameCompReview = ReviewBank.lessons.filter { it.component == lesson.component }
        return if (idx in sameCompReview.indices) sameCompReview[idx].axes.filter { it.isNotBlank() } else emptyList()
    }

    private fun lessonStage(id: Int, islandId: Int, lesson: QuestionBank.Lesson): IslandStage {
        val axes = axesForLesson(lesson).ifEmpty { listOf(lesson.title) }
        return IslandStage(
            id = id, islandId = islandId, kind = StageKind.LESSON,
            title = lesson.title, summary = lesson.summary, keyTerms = lesson.keyTerms,
            lessonTitles = listOf(lesson.title),
            levels = axes.mapIndexed { i, axis ->
                IslandLevel(i, axis, lesson.title, lesson.component)
            }
        )
    }

    private fun mixedStage(id: Int, islandId: Int, title: String, theme: String,
                           lessons: List<QuestionBank.Lesson>): IslandStage = IslandStage(
        id = id, islandId = islandId, kind = StageKind.MIXED,
        title = title,
        summary = theme,
        keyTerms = lessons.flatMap { it.keyTerms }.distinct().take(6),
        lessonTitles = lessons.map { it.title },
        levels = lessons.mapIndexed { i, ls -> IslandLevel(i, ls.title, ls.title, ls.component) }
    )

    private fun finalStage(id: Int, islandId: Int): IslandStage {
        val comps = listOf(Component.HISTORY, Component.GEOGRAPHY, Component.CITIZENSHIP)
        val names = mapOf(
            Component.HISTORY to "المستوى الشامل للتاريخ",
            Component.GEOGRAPHY to "المستوى الشامل للجغرافيا",
            Component.CITIZENSHIP to "المستوى الشامل للمواطنة"
        )
        return IslandStage(
            id = id, islandId = islandId, kind = StageKind.FINAL,
            title = "التحدي الأعظم — تعايش كل المكونات",
            summary = "المرحلة الختامية لجزيرة التعايش: مستوى شامل لكل مكون (تاريخ، جغرافيا، مواطنة) " +
                    "يجمع أسئلة كل دروس المكون في اختبار ختامي واحد.",
            keyTerms = listOf("مراجعة عامة", "كل المكونات"),
            lessonTitles = QuestionBank.lessons.map { it.title },
            levels = comps.mapIndexed { i, c -> IslandLevel(i, names[c]!!, "كل دروس ${c.label}", c) }
        )
    }

    val islands: List<AdventureIsland> = buildList {
        // ===== 1) جزيرة التاريخ =====
        add(AdventureIsland(
            1, IslandKind.HISTORY,
            "11 درساً: من ازدهار الرأسمالية إلى بناء الدولة الحديثة",
            0xFF3949AB,
            QuestionBank.lessons.filter { it.component == Component.HISTORY }
                .mapIndexed { i, ls -> lessonStage(i + 1, 1, ls) }
        ))
        // ===== 2) جزيرة الجغرافيا =====
        // v2.3: معرفات المراحل تتابع عالمياً (لا تتراكب مع التاريخ) — أساس الفتح الصحيح
        val geoBase = sumOf { it.stages.size }
        add(AdventureIsland(
            2, IslandKind.GEOGRAPHY,
            "12 درساً: المغرب العربي، التكتلات، القوى الاقتصادية والنماذج التنموية",
            0xFF00695C,
            QuestionBank.lessons.filter { it.component == Component.GEOGRAPHY }
                .mapIndexed { i, ls -> lessonStage(geoBase + i + 1, 2, ls) }
        ))
        // ===== 3) جزيرة التربية على المواطنة =====
        val citBase = sumOf { it.stages.size }
        add(AdventureIsland(
            3, IslandKind.CITIZENSHIP,
            "12 درساً: من المشاركة إلى البرامج الإعلامية لقيم المواطنة",
            0xFF6A1B9A,
            QuestionBank.lessons.filter { it.component == Component.CITIZENSHIP }
                .mapIndexed { i, ls -> lessonStage(citBase + i + 1, 3, ls) }
        ))
        // ===== 4) جزيرة التعايش (تاريخ + جغرافيا + مواطنة) =====
        // v2.3: معرفات مراحل التعايش تبدأ بعد كل مراحل الجزر الثلاث (لا من الصفر)
        // فتبقى الجزيرة مقفلة حتى إتمام الجزر الثلاث — كانت تتراكب مع معرفات التاريخ فتفتح من البداية
        val mixBase = sumOf { it.stages.size }
        val hist = QuestionBank.lessons.filter { it.component == Component.HISTORY }
        val geo = QuestionBank.lessons.filter { it.component == Component.GEOGRAPHY }
        val cit = QuestionBank.lessons.filter { it.component == Component.CITIZENSHIP }
        val trios = listOf(
            Triple("التعايش 1: التطور والمجتمع", "من ازدهار الرأسمالية إلى عناصر الوحدة بالمغرب العربي، وحقوق التلاميذ ومشاركيتهم.", listOf(hist[0], geo[0], cit[0])),
            Triple("التعايش 2: الضغوط والمشاكل الاجتماعية", "الإمبريالية والتوسع مقابل تحديات التكامل، ومعالجة المشاكل الاجتماعية بشبكة معالجة منظمة.", listOf(hist[1], geo[1], cit[1])),
            Triple("التعايش 3: المغرب الكبير", "الضغط الاستعماري على المغرب، اتحاد المغرب العربي، ومسؤولية الدولة في حل مشاكل المجتمع.", listOf(hist[2], geo[2], cit[2])),
            Triple("التعايش 4: أوروبا: حرب واندماج وتضامن", "الحرب العالمية الأولى، إمكانيات الاتحاد الأوربي، ومؤسسة محمد الخامس للتضامن نموذجاً للأعمال الاجتماعية.", listOf(hist[3], geo[3], cit[3])),
            Triple("التعايش 5: التحولات الكبرى", "انهيار الإمبراطورية العثمانية، اندماج ومنافسة الاتحاد الأوربي، وتخليق الحياة العامة بالشفافية والنزاهة.", listOf(hist[4], geo[4], cit[4])),
            Triple("التعايش 6: الأزمات والحقوق", "أزمة 1929 الاقتصادية، معيقات التكتلات الجهوية، وحماية الحقوق الدستورية بمؤسساتها.", listOf(hist[5], geo[5], cit[5])),
            Triple("التعايش 7: القوى والذاكرة", "النازية كنظام دكتاتوري، الولايات المتحدة قوة عالمية، والحفاظ على التراث المغربي وتطويره.", listOf(hist[6], geo[6], cit[6])),
            Triple("التعايش 8: الحرب والقوة والموارد", "الحرب العالمية الثانية، اليابان قوة تكنولوجية، والحفاظ على الموارد الطبيعية وترشيدها.", listOf(hist[7], geo[7], cit[7])),
            Triple("التعايش 9: قضايا عالمية مشتركة", "القضية الفلسطينية، روسيا ورهانات التحول، ونتقاسم الكرة الأرضية بقضاياها البيئية.", listOf(hist[8], geo[8], cit[8])),
            Triple("التعايش 10: الاستقلال والتنمية والحوار", "الكفاح من أجل الاستقلال، مصر نموذج تنموي عربي، والمغرب وحوار الأديان.", listOf(hist[9], geo[9], cit[9])),
            Triple("التعايش 11: دولة وإعلام ومنهج", "بناء الدولة الحديثة، النهج الجغرافي، وبرامج إعلامية لقيم المواطنة.", listOf(hist[10], geo[10], cit[10]))
        )
        add(AdventureIsland(
            4, IslandKind.COEXISTENCE,
            "تجمع تاريخ + جغرافيا + مواطنة: 11 مرحلة مركّبة + التحدي الأعظم",
            0xFFEF6C00,
            // v2.3: mixBase محسوب في البناء الخارجي (35 مرحلة قبل التعايش) — المعرفات 36..47
            buildList {
                trios.forEach { (t, theme, ls) -> add(mixedStage(mixBase + size + 1, 4, t, theme, ls)) }
                add(finalStage(mixBase + size + 1, 4))
            }
        ))
    }

    // ============ أدوات الفهرسة ============

    val stages: List<IslandStage> = islands.flatMap { it.stages }
    val stageCount: Int get() = stages.size
    val totalLevels: Int get() = stages.sumOf { it.levels.size }

    fun stageAt(stageId: Int): IslandStage = stages[((stageId - 1).coerceIn(0, stages.size - 1))]
    fun islandAt(islandId: Int): AdventureIsland = islands[((islandId - 1).coerceIn(0, islands.size - 1))]

    /** أول مستوى مطلق (0-based) لمرحلة معينة */
    fun firstLevelIndexOf(stageId: Int): Int =
        stages.subList(0, (stageId - 1).coerceIn(0, stages.size)).sumOf { it.levels.size }

    /** المستوى المطلق (0-based) لكل (مرحلة، مستوى داخل المرحلة) */
    fun absoluteLevelIndex(stageId: Int, levelInStage: Int): Int =
        firstLevelIndexOf(stageId) + levelInStage.coerceIn(0, stageAt(stageId).levels.size - 1)

    /** المرحلة التي يقع فيها مستوى مطلق (0-based) */
    fun stageOfAbsoluteLevel(abs: Int): IslandStage {
        var remaining = abs.coerceAtLeast(0)
        for (st in stages) {
            if (remaining < st.levels.size) return st
            remaining -= st.levels.size
        }
        return stages.last()
    }

    /** الجزيرة التي يقع فيها مستوى مطلق (0-based) */
    fun islandOfAbsoluteLevel(abs: Int): AdventureIsland =
        islandAt(stageOfAbsoluteLevel(abs).islandId)

    /** موضع المستوى المطلق داخل مرحلته (0-based) */
    fun levelInStageOf(abs: Int): Int {
        var remaining = abs.coerceAtLeast(0)
        for (st in stages) {
            if (remaining < st.levels.size) return remaining
            remaining -= st.levels.size
        }
        return stages.last().levels.size - 1
    }
}

// ============ تجهيز أسئلة المستوى (فريدة دون تكرار داخل المرحلة) ============

/** محتوى مستوى جاهز للّعب */
data class PreparedLevel(
    val quiz: List<Question>,        // QCM + صح/خطأ بترتيب مخلوط حتمي
    val fills: List<FillBlank>,
    val orders: List<OrderItem>,
    val sorts: List<SortItem>
)

object LevelContent {

    const val TARGET_CHOICES = 8     // عدد أسئلة الاختيار في المستوى
    const val MIN_CHOICES = 6        // أدنى عدد مقبول إن ضاق البنك

    /**
     * تجهيز أسئلة المستوى — أسئلة فريدة لا تتكرر داخل المرحلة الواحدة:
     *
     * 1) أسئلة الدرس المصدر (المؤلفة) تُقسم حصصاً حتمية بين مستويات المرحلة:
     *    مرحلة الدرس: حصة المستوى k = كل عنصر رقمه ≡ k (mod عدد المستويات) — لا مؤلف مكرر في المرحلة.
     *    مرحلة التعايش المركبة: كل مستوى يأخذ أسئلة درسه كاملة + إكمال خلطي من المكونات الثلاثة.
     *    التحدي الأعظم: أسئلة كل دروس المكون.
     * 2) الإكمال من بنك المكون (المصطلحات المولدة...) بأشرطة منضبطة: كل مستوى يستهلك شريطاً
     *    خاصاً من خلط المرحلة — لا سؤال إكمال مكرر داخل المرحلة.
     * 3) عنصر تفاعلي واحد (فراغ/ترتيب/تصنيف) حسب دورة المستوى إن توفر للمكون.
     */
    fun prepare(stage: IslandStage, level: IslandLevel, absLevel: Int): PreparedLevel {
        val stageRnd = java.util.Random(stage.id.toLong() * 7919L)
        val nLevels = maxOf(stage.levels.size, 1)

        fun poolOf(titles: List<String>): List<Question> =
            QuestionBank.allQuestions.filter { q ->
                titles.any { t -> AdventureIslands.questionMatchesLesson(q.lessonName, q.component, t) }
            }

        // مؤلفو المرحلة كافة (للحصص والاستبعاد من الإكمال)
        val stageAuthored = poolOf(stage.lessonTitles).shuffled(stageRnd)
        val authoredIds = stageAuthored.map { it.id }.toSet()

        // حصة هذا المستوى من المؤلفين
        val myAuthored: List<Question> = when (stage.kind) {
            StageKind.LESSON -> stageAuthored.filterIndexed { i, _ -> i % nLevels == level.indexInStage }
            StageKind.MIXED -> poolOf(listOf(level.lessonTitle)).shuffled(stageRnd)
            StageKind.FINAL -> poolOf(
                QuestionBank.lessons.filter { it.component == level.component }.map { it.title }
            ).shuffled(stageRnd)
        }

        // بنك الإكمال لكل مكون: أسئلة المكون خارج مؤلفي المرحلة، بخلط حتمي لكل (مرحلة، مكون)
        fun extraPool(c: Component): List<Question> =
            QuestionBank.allQuestions.filter { it.component == c && it.id !in authoredIds }
                .shuffled(java.util.Random(stage.id.toLong() * 31L + c.ordinal.toLong() * 131L))

        val need = (TARGET_CHOICES - myAuthored.size).coerceAtLeast(0)
        val topUps: List<Question> = when (stage.kind) {
            // مرحلة درس: شريط المستوى من بنك مكونه (شرائح متجاورة لا تتكرر بين المستويات)
            StageKind.LESSON -> {
                val p = extraPool(level.component)
                val from = level.indexInStage * TARGET_CHOICES
                p.subList(from.coerceAtMost(p.size), (from + need).coerceAtMost(p.size))
            }
            // مرحلة مركبة: خلط تعايشي — إكمال من مكون الدرس + المكونين الآخرين بالتناوب
            StageKind.MIXED -> {
                val others = Component.entries.filter { it != level.component }
                fun band(p: List<Question>): List<Question> =
                    p.subList(
                        (level.indexInStage * 6).coerceAtMost(p.size),
                        (level.indexInStage * 6 + 3).coerceAtMost(p.size)
                    )
                val own = band(extraPool(level.component))
                val cross1 = band(extraPool(others[0]))
                val cross2 = band(extraPool(others[1]))
                (0 until 3).flatMap { r ->
                    listOfNotNull(own.getOrNull(r), cross1.getOrNull(r), cross2.getOrNull(r))
                }.take(need)
            }
            // التحدي الأعظم: المؤلفون كثر؛ إكمال من بنك المكون عند اللزوم
            StageKind.FINAL -> {
                val p = extraPool(level.component)
                p.take(need)
            }
        }

        var choices = (myAuthored + topUps).distinctBy { it.id }
        if (choices.size < MIN_CHOICES) choices = choices + extraPool(level.component).take(MIN_CHOICES - choices.size)
        choices = choices.take(TARGET_CHOICES)

        // ضمان سؤال صح/خطأ واحد على الأقل إن توفر بالمكون
        if (choices.none { it.type == QuestionType.TRUE_FALSE }) {
            val tfPool = QuestionBank.allQuestions
                .filter { it.type == QuestionType.TRUE_FALSE && it.component == level.component }
                .shuffled(stageRnd)
            if (tfPool.isNotEmpty()) {
                val tf = tfPool[(absLevel * 3) % tfPool.size]
                if (tf.id !in choices.map { it.id }) choices = (choices + tf).take(TARGET_CHOICES)
            }
        }

        // خلط خيارات QCM فقط (صح/خطأ يبقى بترتيبه) ثم ترتيب حتمي داخل المستوى
        val levelRnd = java.util.Random(absLevel.toLong() * 104729L + 7L)
        val shuffledChoices = choices.map { if (it.type == QuestionType.MCQ) it.withShuffledChoices() else it }

        // عنصر تفاعلي واحد حسب دورة المستوى (فراغ → ترتيب → تصنيف) إن توفر للمكون
        val phaseKind = absLevel % 3
        val fills = if (phaseKind == 0) pickByComponent(QuestionBankExtra.fillBlanks, { it.component }, level.component, absLevel) else emptyList()
        val orders = if (phaseKind == 1) pickByComponent(QuestionBankExtra.orderItems, { it.component }, level.component, absLevel) else emptyList()
        val sorts = if (phaseKind == 2) pickByComponent(QuestionBankExtra.sortItems, { it.component }, level.component, absLevel) else emptyList()

        return PreparedLevel(
            quiz = shuffledChoices.shuffled(levelRnd),
            fills = fills, orders = orders, sorts = sorts
        )
    }

    /** أول عنصر متاح للمكون من بنك تفاعلي، بترتيب دوري حتمي عبر المستويات */
    private fun <T> pickByComponent(pool: List<T>, compOf: (T) -> Component, comp: Component, abs: Int): List<T> {
        val typed = pool.filter { compOf(it) == comp }
        if (typed.isEmpty()) return emptyList()
        return listOf(typed[abs % typed.size])
    }
}
