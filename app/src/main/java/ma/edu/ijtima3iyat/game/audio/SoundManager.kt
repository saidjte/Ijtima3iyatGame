package ma.edu.ijtima3iyat.game.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.VibrationEffect
import android.os.Vibrator
import ma.edu.ijtima3iyat.game.R
import ma.edu.ijtima3iyat.game.data.GameRepository

/**
 * مدير المؤثرات الصوتية - SoundPool للنقر والإجابات والفوز
 * أصوات synth توليدية (بدون ملفات خارجية) لتحفيز المتعلم
 * + اهتزاز خفيف عند الخطأ (إن فعّله المستخدم في الإعدادات)
 */
object SoundManager {
    private var soundPool: SoundPool? = null
    private var ready = false
    private val ids = mutableMapOf<Sfx, Int>()
    private val loaded = mutableSetOf<Int>()   // أصوات اكتمل تحميلها فعلاً
    private var appContext: Context? = null

    enum class Sfx { CLICK, CORRECT, WRONG, TICK, WIN, LOSE, GAMEOVER, COIN, LEVELUP, WHOOSH, START, TURN }

    fun init(context: Context) {
        if (ready) return
        appContext = context.applicationContext
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        soundPool = SoundPool.Builder()
            .setMaxStreams(4)
            .setAudioAttributes(attrs)
            .build()

        // لا نشغّل الصوت إلا بعد اكتمال تحميله (وإلا يُقص أوله أو لا يسمع)
        soundPool?.setOnLoadCompleteListener { _, sampleId, status ->
            if (status == 0) synchronized(loaded) { loaded.add(sampleId) }
        }

        ids[Sfx.CLICK] = soundPool!!.load(context, R.raw.sfx_click, 1)
        ids[Sfx.CORRECT] = soundPool!!.load(context, R.raw.sfx_correct, 1)
        ids[Sfx.WRONG] = soundPool!!.load(context, R.raw.sfx_wrong, 1)
        ids[Sfx.TICK] = soundPool!!.load(context, R.raw.sfx_tick, 1)
        ids[Sfx.WIN] = soundPool!!.load(context, R.raw.sfx_win, 1)
        ids[Sfx.LOSE] = soundPool!!.load(context, R.raw.sfx_lose, 1)
        ids[Sfx.GAMEOVER] = soundPool!!.load(context, R.raw.sfx_gameover, 1)
        ids[Sfx.COIN] = soundPool!!.load(context, R.raw.sfx_coin, 1)
        ids[Sfx.LEVELUP] = soundPool!!.load(context, R.raw.sfx_levelup, 1)
        ids[Sfx.WHOOSH] = soundPool!!.load(context, R.raw.sfx_whoosh, 1)
        ids[Sfx.START] = soundPool!!.load(context, R.raw.sfx_start, 1)
        ids[Sfx.TURN] = soundPool!!.load(context, R.raw.sfx_turn, 1)
        ready = true
    }

    /** هل الأصوات مفعّلة في إعدادات المستخدم؟ (يُقرأ عند كل تشغيل ليُحترم فوراً) */
    private fun soundEnabled(): Boolean {
        val ctx = appContext ?: return true
        return GameRepository.soundOn(ctx)
    }

    fun play(sfx: Sfx, volume: Float = 1f) {
        if (!ready) return
        if (!soundEnabled()) return          // المستخدم كتم الأصوات من الإعدادات
        val sampleId = ids[sfx] ?: return
        val isLoaded = synchronized(loaded) { loaded.contains(sampleId) }
        if (!isLoaded) return   // الصوت غير جاهز بعد؛ نتجاهل بدل تشغيله مقطوعاً
        soundPool?.play(sampleId, volume, volume, 1, 0, 1f)
    }

    /** اهتزاز قصير — يستدعى عند الخطأ والنصر إن فعّله المستخدم */
    fun vibrate(ms: Long = 60) {
        val ctx = appContext ?: return
        if (!GameRepository.vibrateOn(ctx)) return
        val vibrator = ctx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator ?: return
        if (!vibrator.hasVibrator()) return
        // VibrationEffect متوفر منذ Android 8 (API 26)؛ الأقدم يستعمل الاهتزاز التقليدي
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(ms)
        }
    }

    /** اهتزاز مزدوج للنصر */
    fun vibrateVictory() {
        val ctx = appContext ?: return
        if (!GameRepository.vibrateOn(ctx)) return
        val vibrator = ctx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator ?: return
        if (!vibrator.hasVibrator()) return
        val pattern = longArrayOf(0, 50, 80, 50)
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createWaveform(pattern, -1))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(pattern, -1)
        }
    }

    fun release() {
        soundPool?.release()
        soundPool = null
        ready = false
        ids.clear()
        synchronized(loaded) { loaded.clear() }
    }
}
