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
    val adventureStage: Int = 1,      // أعلى مرحلة مفتوحة في المغامرة (1..35)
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
    private const val K_QUICK = "quick"
    private const val K_BLITZ = "blitz"
    private const val K_DUEL = "duel"
    private const val K_MATCH = "match"
    private const val K_STREAK = "streak"

    fun load(context: Context): PlayerState {
        val p: SharedPreferences = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return PlayerState(
            xp = p.getInt(K_XP, 0),
            coins = p.getInt(K_COINS, 0),
            adventureStage = p.getInt(K_STAGE, 1),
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
            .putInt(K_QUICK, s.bestQuickScore)
            .putInt(K_BLITZ, s.bestBlitzScore)
            .putInt(K_DUEL, s.bestDuelWins)
            .putInt(K_MATCH, s.matchedBest)
            .putInt(K_STREAK, s.streak)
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
