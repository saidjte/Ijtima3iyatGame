package ma.edu.ijtima3iyat.game

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import ma.edu.ijtima3iyat.game.audio.SoundManager
import ma.edu.ijtima3iyat.game.data.*
import ma.edu.ijtima3iyat.game.ui.screens.*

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
    var player by remember { mutableStateOf(GameRepository.load(context)) }
    var screen by remember { mutableStateOf("splash") }
    // splash | home | adventure | quick | blitz | duel | match

    if (screen == "splash") {
        SplashScreen(onDone = { screen = "home" })
        return
    }

    if (screen == "home") {
        HomeScreen(
            player = player,
            onPlayAdventure = { screen = "adventure" },
            onPlayQuick = { screen = "quick" },
            onPlayBlitz = { screen = "blitz" },
            onPlayDuel = { screen = "duel" },
            onPlayMatch = { screen = "match" }
        )
        return
    }

    if (screen == "adventure") {
        AdventureScreen(
            player = player,
            onExit = { screen = "home" },
            onFinishedStage = { stage, xp, coins ->
                player = player.copy(
                    xp = player.xp + xp,
                    coins = player.coins + coins,
                    adventureStage = maxOf(player.adventureStage, stage + 1)
                )
                GameRepository.save(context, player)
            }
        )
        return
    }

    if (screen == "quick") {
        QuickQuizScreen(
            onExit = { screen = "home" },
            onFinished = { score, xp, coins ->
                player = player.copy(
                    xp = player.xp + xp,
                    coins = player.coins + coins,
                    bestQuickScore = maxOf(player.bestQuickScore, score)
                )
                GameRepository.save(context, player)
                screen = "home"
            }
        )
        return
    }

    if (screen == "blitz") {
        TrueFalseBlitzScreen(
            onExit = { screen = "home" },
            onFinished = { score, correct, xp, coins ->
                player = player.copy(
                    xp = player.xp + xp,
                    coins = player.coins + coins,
                    bestBlitzScore = maxOf(player.bestBlitzScore, score)
                )
                GameRepository.save(context, player)
                screen = "home"
            }
        )
        return
    }

    if (screen == "duel") {
        DuelScreen(
            onExit = { screen = "home" },
            onFinished = { winner ->
                player = player.copy(
                    bestDuelWins = player.bestDuelWins + if (winner == 1) 1 else 0
                )
                GameRepository.save(context, player)
            }
        )
        return
    }

    if (screen == "match") {
        MatchTermsScreen(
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
        return
    }
}
