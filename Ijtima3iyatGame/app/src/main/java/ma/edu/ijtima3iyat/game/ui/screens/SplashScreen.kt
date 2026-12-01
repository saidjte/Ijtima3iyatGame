package ma.edu.ijtima3iyat.game.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import ma.edu.ijtima3iyat.game.audio.SoundManager
import ma.edu.ijtima3iyat.game.ui.*

/**
 * شاشة البداية (Splash) مع شعار متحرك ثم انتقال تلقائي
 */
@Composable
fun SplashScreen(onDone: () -> Unit) {
    LaunchedEffect(Unit) {
        SoundManager.play(SoundManager.Sfx.START)
        delay(2200)
        onDone()
    }
    Box(
        Modifier
            .fillMaxSize()
            .animatedGameBackground(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("🎓", fontSize = 80.sp, modifier = Modifier.pulse(1f, 1.18f, 800))
            Spacer(Modifier.height(10.dp))
            Text("مغامرة الاجتماعيات", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Text("السنة الثالثة إعدادي", color = Color(0xFF9FA8DA), fontSize = 18.sp)
            Spacer(Modifier.height(24.dp))
            Text(
                "تاريخ • جغرافيا • التربية على المواطنة",
                color = Color(0xFFFFD54F), fontSize = 14.sp
            )
            Spacer(Modifier.height(40.dp))
            CircularProgressIndicator(color = Color(0xFF7C4DFF))
        }
    }
}
