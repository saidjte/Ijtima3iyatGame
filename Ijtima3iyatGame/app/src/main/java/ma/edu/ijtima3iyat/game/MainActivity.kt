package ma.edu.ijtima3iyat.game

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import ma.edu.ijtima3iyat.game.audio.SoundManager
import ma.edu.ijtima3iyat.game.data.*
import ma.edu.ijtima3iyat.game.ui.CairoTypography
import ma.edu.ijtima3iyat.game.ui.screens.*

/**
 * v2.0: تحميل حالة اللاعب وترحيل تقدم المغامرة من النسخة القديمة:
 * مقياس v1.11 (60×20=1200 مستوى) يُحوّل نسبياً إلى مقياس الجزر الجديد.
 */
private fun migratedPlayer(context: android.content.Context): PlayerState {
    val loaded = GameRepository.load(context)
    val oldScale = 1200   // إجمالي مستويات v1.11
    val newScale = AdventureIslands.totalLevels
    val migrated = if (loaded.adventureLevel > newScale) {
        // ترحيل نسبي: نفس نسبة التقدم من البداية الجديدة
        val ratio = (loaded.adventureLevel - 1).toFloat() / (oldScale - 1)
        loaded.copy(adventureLevel = (1 + (ratio * (newScale - 1)).toInt()).coerceIn(1, newScale))
    } else loaded
    val stage = AdventureIslands.stageOfAbsoluteLevel((migrated.adventureLevel - 1).coerceIn(0, newScale - 1)).id
    return if (stage != migrated.adventureStage) migrated.copy(adventureStage = stage) else migrated
}

/**
 * النشاط الرئيسي - يعمل كجسر بين الأنماط الخمسة
 * يجمع حالة اللاعب ويحفظها بين الجلسات
 */
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        SoundManager.init(this)
        setContent {
            Ijtima3iyatApp()
        }
    }

    override fun onDestroy() {
        SoundManager.release()
        super.onDestroy()
    }
}

@Composable
fun Ijtima3iyatApp() {
    val context = androidx.compose.ui.platform.LocalContext.current
    var player by remember { mutableStateOf(migratedPlayer(context)) }
    var screen by remember { mutableStateOf("splash") }
    // splash | home | adventure | quick | blitz | duel | match | settings | about | review

    /** v2.0: تحميل التقدم وترحيله من مقياس v1.11 القديم (1200 مستوى) إلى مقياس الجزر */
    fun reloadPlayer() { player = migratedPlayer(context) }

    // ثيم اللعبة: خط Cairo + واجهة عربية كاملة الاتجاه من اليمين لليسار
    androidx.compose.material3.MaterialTheme(
        typography = CairoTypography
    ) {
        // فرض اتجاه RTL على كل المحتويات — أساس الكتابة العربية السليمة
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.ui.platform.LocalLayoutDirection provides
                    androidx.compose.ui.unit.LayoutDirection.Rtl
        ) {
            // زر الرجوع يخرج للقائمة الرئيسية بدل إغلاق التطبيق
            androidx.activity.compose.BackHandler(enabled = screen != "splash") {
                if (screen != "home") {
                    SoundManager.play(SoundManager.Sfx.WHOOSH)
                    screen = "home"
                } else {
                    (context as? MainActivity)?.finish()
                }
            }

            when (screen) {
                "splash" -> SplashScreen(onDone = { screen = "home" })

                "home" -> HomeScreen(
                    player = player,
                    onPlayAdventure = { screen = "adventure" },
                    onPlayQuick = { screen = "quick" },
                    onPlayBlitz = { screen = "blitz" },
                    onPlayDuel = { screen = "duel" },
                    onPlayMatch = { screen = "match" },
                    onOpenSettings = { screen = "settings" },
                    onOpenAbout = { screen = "about" },
                    onOpenReview = { screen = "review" }
                )

                "settings" -> SettingsScreen(
                    player = player,
                    onReset = {
                        GameRepository.resetProgress(context)
                        reloadPlayer()
                    },
                    onExit = { screen = "home" }
                )

                "about" -> AboutScreen(onExit = { screen = "home" })

                "review" -> ReviewScreen(onExit = { screen = "home" })

                "adventure" -> AdventureScreen(
                    player = player,
                    onExit = { screen = "home" },
                    onFinishedStage = { stage, xp, coins, streak ->
                        // v2.0: المستوى المنجز يفتح الذي يليه في سلسلة الجزر المطلقة
                        val newLevel = (player.adventureLevel + 1).coerceAtMost(AdventureIslands.totalLevels)
                        val stageOfNewLevel = AdventureIslands.stageOfAbsoluteLevel(newLevel - 1)
                        player = player.copy(
                            xp = player.xp + xp,
                            coins = player.coins + coins,
                            adventureLevel = newLevel,
                            adventureStage = maxOf(player.adventureStage, stageOfNewLevel.id),
                            streak = maxOf(player.streak, streak)
                        )
                        GameRepository.save(context, player)
                    }
                )

                "quick" -> QuickQuizScreen(
                    onExit = { screen = "home" },
                    onFinished = { score, xp, coins, streak ->
                        player = player.copy(
                            xp = player.xp + xp,
                            coins = player.coins + coins,
                            bestQuickScore = maxOf(player.bestQuickScore, score),
                            streak = maxOf(player.streak, streak)
                        )
                        GameRepository.save(context, player)
                        screen = "home"
                    }
                )

                "blitz" -> TrueFalseBlitzScreen(
                    onExit = { screen = "home" },
                    onFinished = { score, correct, xp, coins, streak ->
                        player = player.copy(
                            xp = player.xp + xp,
                            coins = player.coins + coins,
                            bestBlitzScore = maxOf(player.bestBlitzScore, score),
                            streak = maxOf(player.streak, streak)
                        )
                        GameRepository.save(context, player)
                        screen = "home"
                    }
                )

                "duel" -> DuelScreen(
                    onExit = { screen = "home" },
                    onFinished = { winner ->
                        player = player.copy(
                            bestDuelWins = player.bestDuelWins + if (winner == 1) 1 else 0
                        )
                        GameRepository.save(context, player)
                    }
                )

                "match" -> MatchTermsScreen(
                    onExit = { screen = "home" },
                    onFinished = { matched, attempts, xp, coins ->
                        player = player.copy(
                            xp = player.xp + xp,
                            coins = player.coins + coins,
                            matchedBest = maxOf(player.matchedBest, matched)
                        )
                        GameRepository.save(context, player)
                        screen = "home"
                    }
                )
            }
        }
    }
}
