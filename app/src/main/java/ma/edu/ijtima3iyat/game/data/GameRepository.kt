package ma.edu.ijtima3iyat.game.data

import android.content.Context
import android.content.SharedPreferences

/**
 * تقدم اللاعب: النقاط (XP)، المستوى، العملات، أفضل النتائج
 * محفوظة في SharedPreferences
 */
data class PlayerState(
    val xp: Int = 0,
    val coins: Int = 0,
    val adventureStage: Int = 1,      // أعلى مرحلة مفتوحة (1..35)
    val adventureLevel: Int = 1,      // أعلى مستوى مفتوح عبر كل المراحل (1..105) — v1.5
    val bestQuickScore: Int = 0,
    val bestBlitzScore: Int = 0,
    val bestDuelWins: Int = 0,
    val matchedBest: Int = 0,
    val streak: Int = 0               // أفضل سلسلة إجابات صحيحة متتالية
) {
    val level: Int get() = 1 + xp / 100
    val levelProgress: Int get() = xp % 100

    fun addXp(amount: Int) = copy(xp = xp + amount)
    fun addCoins(amount: Int) = copy(coins = coins + amount)
}

object GameRepository {
    private const val PREFS = "ijtima3iyat_prefs"
    private const val K_XP = "xp"
    private const val K_COINS = "coins"
    private const val K_STAGE = "stage"
    private const val K_LEVEL = "level_adv"
    private const val K_QUICK = "quick"
    private const val K_BLITZ = "blitz"
    private const val K_DUEL = "duel"
    private const val K_MATCH = "match"
    private const val K_STREAK = "streak"

    // إعدادات المستخدم: الأصوات والاهتزاز (مشتركة لكل الأنماط)
    private const val K_SOUND = "sound_on"
    private const val K_VIBRATE = "vibrate_on"

    /** حالة ابتدائية نظيفة — تُستعمل عند «إعادة تعيين التقدم» */
    fun defaultPlayer(): PlayerState = PlayerState()

    fun load(context: Context): PlayerState {
        val p: SharedPreferences = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return PlayerState(
            xp = p.getInt(K_XP, 0),
            coins = p.getInt(K_COINS, 0),
            adventureStage = p.getInt(K_STAGE, 1),
            adventureLevel = p.getInt(K_LEVEL, 1),
            bestQuickScore = p.getInt(K_QUICK, 0),
            bestBlitzScore = p.getInt(K_BLITZ, 0),
            bestDuelWins = p.getInt(K_DUEL, 0),
            matchedBest = p.getInt(K_MATCH, 0),
            streak = p.getInt(K_STREAK, 0)
        )
    }

    fun save(context: Context, s: PlayerState) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putInt(K_XP, s.xp)
            .putInt(K_COINS, s.coins)
            .putInt(K_STAGE, s.adventureStage)
            .putInt(K_LEVEL, s.adventureLevel)
            .putInt(K_QUICK, s.bestQuickScore)
            .putInt(K_BLITZ, s.bestBlitzScore)
            .putInt(K_DUEL, s.bestDuelWins)
            .putInt(K_MATCH, s.matchedBest)
            .putInt(K_STREAK, s.streak)
            .apply()
    }

    // ====== إعدادات الأصوات والاهتزاز ======

    fun soundOn(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(K_SOUND, true)

    fun setSoundOn(context: Context, on: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean(K_SOUND, on).apply()
    }

    fun vibrateOn(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(K_VIBRATE, true)

    fun setVibrateOn(context: Context, on: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean(K_VIBRATE, on).apply()
    }

    /** إعادة تعيين التقدم: كل النقاط والمراحل والسجلات — الإعدادات تبقى كما هي */
    fun resetProgress(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putInt(K_XP, 0)
            .putInt(K_COINS, 0)
            .putInt(K_STAGE, 1)
            .putInt(K_LEVEL, 1)
            .putInt(K_QUICK, 0)
            .putInt(K_BLITZ, 0)
            .putInt(K_DUEL, 0)
            .putInt(K_MATCH, 0)
            .putInt(K_STREAK, 0)
            .apply()
    }
}

/** ألقاب التحفيز حسب المستوى */
fun levelTitle(level: Int): String = when {
    level >= 30 -> "أسطورة الاجتماعيات 🏆"
    level >= 25 -> "مؤرخ بارز 🌟"
    level >= 20 -> "جغرافي خبير 🗺️"
    level >= 15 -> "مواطن مثالي 🤝"
    level >= 10 -> "باحث مجتهد 📚"
    level >= 5 -> "متعلّم فضولي 🔍"
    else -> "مبتدئ متحمس 🌱"
}
