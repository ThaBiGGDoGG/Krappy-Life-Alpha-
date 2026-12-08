package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import com.example.model.GameSettings
import com.example.model.WeatherType
import com.example.simulation.ScannerAgency
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/**
 * Distinct generated Android TTS voice profiles for Krappy and every street/apartment NPC.
 */
enum class CharacterVoiceProfile(
    val voiceKeys: List<String>,
    val pitch: Float,
    val rate: Float,
) {
    KRAPPY(listOf("MALE", "MALE_PATROL"), pitch = 0.96f, rate = 1.08f),
    DET_ALUOTTO(listOf("DEEP_MALE", "FIRE_BASS"), pitch = 0.72f, rate = 0.98f),
    SWAT_COMMAND(listOf("TACTICAL_RAPID", "DEEP_MALE"), pitch = 0.80f, rate = 1.18f),
    PATROL_OFFICER(listOf("MALE_PATROL", "MALE"), pitch = 0.88f, rate = 1.04f),
    DET_RAND(listOf("MALE_SOUTHERN", "MALE"), pitch = 0.84f, rate = 1.00f),
    DASHER(listOf("TACTICAL_RAPID", "MALE"), pitch = 1.14f, rate = 1.16f),
    NEIGHBOR_FEMALE(listOf("FEMALE", "FEMALE_MEDIC"), pitch = 1.18f, rate = 1.04f),
    NEIGHBOR_MALE(listOf("MALE_SOUTHERN", "MALE"), pitch = 0.90f, rate = 1.02f),
    WILLY_G(listOf("TACTICAL_RAPID", "MALE"), pitch = 1.06f, rate = 1.15f),
}

/**
 * Distinct live procedural acoustic environments synchronized to where Krappy is playing.
 */
enum class GameplaySoundEnvironment {
    APARTMENT,
    STREET_HUSTLE,
    TRASH_SORT_DEPOT,
    SCAVENGER_YARD,
    METRO_PLATFORM,
    FREESTYLE_STAGE,
    BACK_ALLEY_DICE,
    LA_POUBELLE_PATIO,
}

/**
 * Procedural urban, indoor apartment & retro sound synthesizer using Android [AudioTrack],
 * paired with zero-permission [TextToSpeech] for live Police Scanner radio dispatch & character voices.
 */
class SoundManager(context: Context? = null) {

    private val _isMuted = MutableStateFlow(false)
    val isMuted: StateFlow<Boolean> = _isMuted.asStateFlow()

    private val executor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "krappy-sfx-thread").apply { isDaemon = true }
    }
    private val activeTracks = ConcurrentLinkedQueue<AudioTrack>()
    private val utteranceCounter = AtomicLong(0L)

    @Volatile
    private var released = false

    @Volatile
    private var appPaused = false

    @Volatile
    private var ambientStarted = false

    @Volatile
    private var currentWeather: WeatherType = WeatherType.CLEAR

    @Volatile
    private var currentDayProgress: Float = 0.3f

    @Volatile
    private var isSleepingMode: Boolean = false

    @Volatile
    private var isRaidActive: Boolean = false

    @Volatile
    private var ttsReady = false

    @Volatile
    private var availableVoices: Map<String, Voice> = emptyMap()

    @Volatile
    private var masterVolume: Float = 1.0f

    @Volatile
    private var sfxVolume: Float = 0.8f

    @Volatile
    private var weatherVolume: Float = 0.8f

    @Volatile
    private var radioVolume: Float = 0.85f

    @Volatile
    private var streamerSafeAudio: Boolean = false

    @Volatile
    private var backgroundScannerActive: Boolean = false

    @Volatile
    private var boomboxPlaying: Boolean = false

    @Volatile
    private var boomboxStation: LaRadioStation = LaRadioStation.POWER_106

    @Volatile
    private var gameplayEnvironment: GameplaySoundEnvironment = GameplaySoundEnvironment.APARTMENT

    @Volatile
    private var lastCanSlideSfxMs: Long = 0L

    private var tts: TextToSpeech? = null
    private var ambientThread: Thread? = null

    @Volatile
    var onScannerSpeakingChanged: ((Boolean) -> Unit)? = null

    private fun invokeScannerSpeaking(speaking: Boolean) {
        onScannerSpeakingChanged?.invoke(speaking)
    }

    init {
        val appContext = context?.applicationContext
        if (appContext != null) {
            runCatching {
                var engine: TextToSpeech? = null
                engine = TextToSpeech(appContext) { status ->
                    if (status == TextToSpeech.SUCCESS && !released) {
                        runCatching {
                            val activeEngine = engine ?: tts
                            activeEngine?.let { t ->
                                t.language = Locale.US
                                t.setAudioAttributes(
                                    AudioAttributes.Builder()
                                        .setUsage(AudioAttributes.USAGE_GAME)
                                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                                        .build()
                                )
                                t.setSpeechRate(1.14f)
                                t.setPitch(0.88f)
                                t.setOnUtteranceProgressListener(
                                    object : UtteranceProgressListener() {
                                        override fun onStart(utteranceId: String?) {
                                            if (utteranceId?.startsWith("scan_") == true) {
                                                invokeScannerSpeaking(true)
                                            }
                                        }
                                        override fun onDone(utteranceId: String?) {
                                            if (utteranceId?.startsWith("scan_") == true) {
                                                invokeScannerSpeaking(false)
                                                if (!released &&
                                                    !_isMuted.value &&
                                                    (!appPaused || backgroundScannerActive)
                                                ) {
                                                    enqueuePlay(scannerRepeaterTailPcm, isScannerChannel = true)
                                                }
                                            }
                                        }
                                        @Deprecated("Deprecated in Java")
                                        override fun onError(utteranceId: String?) {
                                            if (utteranceId?.startsWith("scan_") == true) {
                                                invokeScannerSpeaking(false)
                                            }
                                        }
                                        override fun onError(utteranceId: String?, errorCode: Int) {
                                            if (utteranceId?.startsWith("scan_") == true) {
                                                invokeScannerSpeaking(false)
                                            }
                                        }
                                    }
                                )

                                // Catalog and index available Android TTS voices across dispatcher roles
                                runCatching {
                                    val voices = t.voices
                                    if (!voices.isNullOrEmpty()) {
                                        val enVoices = voices.filter { it.locale.language == "en" }
                                        val pool = if (enVoices.isNotEmpty()) enVoices else voices.toList()
                                        val females = pool.filter {
                                            it.name.contains("female", ignoreCase = true) ||
                                            it.name.contains("f0", ignoreCase = true) ||
                                            it.name.contains("woman", ignoreCase = true)
                                        }
                                        val males = pool.filter {
                                            it.name.contains("male", ignoreCase = true) ||
                                            it.name.contains("m0", ignoreCase = true) ||
                                            it.name.contains("man", ignoreCase = true)
                                        }
                                        val map = mutableMapOf<String, Voice>()
                                        females.firstOrNull()?.let {
                                            map["FEMALE"] = it
                                            map["FEMALE_MEDIC"] = it
                                        }
                                        females.getOrNull(1)?.let { map["FEMALE_TRAUMA"] = it }
                                            ?: females.firstOrNull()?.let { map["FEMALE_TRAUMA"] = it }

                                        males.firstOrNull()?.let {
                                            map["MALE"] = it
                                            map["MALE_PATROL"] = it
                                        }
                                        males.getOrNull(1)?.let {
                                            map["DEEP_MALE"] = it
                                            map["FIRE_BASS"] = it
                                        } ?: males.firstOrNull()?.let { map["FIRE_BASS"] = it }
                                        males.getOrNull(2)?.let { map["MALE_SOUTHERN"] = it }
                                        males.getOrNull(3)?.let { map["TACTICAL_RAPID"] = it }
                                        pool.getOrNull(4)?.let { map["BROADCAST_WX"] = it }
                                        pool.getOrNull(5)?.let { map["PILOT_HELO"] = it }
                                        pool.getOrNull(6)?.let { map["MALE_RAIL"] = it }
                                        availableVoices = map
                                    }
                                }

                                ttsReady = true
                            }
                        }
                    }
                }
                tts = engine
            }
        }
        startAmbienceIfNeeded()
    }

    private val pokePcm by lazy { synthSweep(startHz = 360f, endHz = 620f, durationMs = 90, wave = Wave.SQUARE, amp = 0.28f) }
    private val throwPcm by lazy {
        concat(
            synthSweep(startHz = 520f, endHz = 140f, durationMs = 110, wave = Wave.NOISE, amp = 0.26f),
            synthSweep(startHz = 150f, endHz = 65f, durationMs = 90, wave = Wave.TRIANGLE, amp = 0.34f),
        )
    }
    private val thumpPcm by lazy {
        concat(
            synthSweep(startHz = 110f, endHz = 32f, durationMs = 150, wave = Wave.TRIANGLE, amp = 0.45f),
            synthSweep(startHz = 85f, endHz = 22f, durationMs = 180, wave = Wave.NOISE, amp = 0.40f),
        )
    }
    private val chairCreakPcm by lazy {
        concat(
            synthSweep(startHz = 190f, endHz = 145f, durationMs = 105, wave = Wave.SAW, amp = 0.25f),
            synthSweep(startHz = 155f, endHz = 210f, durationMs = 95, wave = Wave.SAW, amp = 0.22f),
        )
    }
    private val chairPickupPcm by lazy {
        concat(
            synthSweep(startHz = 130f, endHz = 240f, durationMs = 70, wave = Wave.SAW, amp = 0.20f),
            synthTone(hz = 290f, durationMs = 45, wave = Wave.TRIANGLE, amp = 0.16f),
        )
    }
    private val chairDropPcm by lazy {
        concat(
            synthSweep(startHz = 150f, endHz = 52f, durationMs = 110, wave = Wave.TRIANGLE, amp = 0.34f),
            synthSweep(startHz = 220f, endHz = 75f, durationMs = 65, wave = Wave.NOISE, amp = 0.22f),
        )
    }
    private val feedPcm by lazy {
        concat(
            synthTone(hz = 330f, durationMs = 65, wave = Wave.SQUARE, amp = 0.26f),
            synthTone(hz = 495f, durationMs = 85, wave = Wave.SQUARE, amp = 0.28f),
        )
    }
    private val washPcm by lazy {
        concat(
            synthSweep(startHz = 900f, endHz = 420f, durationMs = 140, wave = Wave.NOISE, amp = 0.22f),
            synthSweep(startHz = 440f, endHz = 880f, durationMs = 95, wave = Wave.TRIANGLE, amp = 0.26f),
        )
    }
    private val sleepPcm by lazy {
        concat(
            synthTone(hz = 392f, durationMs = 110, wave = Wave.TRIANGLE, amp = 0.26f),
            synthTone(hz = 293.66f, durationMs = 150, wave = Wave.TRIANGLE, amp = 0.24f),
        )
    }
    private val shopOpenPcm by lazy {
        concat(
            synthTone(hz = 987.77f, durationMs = 80, wave = Wave.SQUARE, amp = 0.24f),
            synthTone(hz = 1318.51f, durationMs = 170, wave = Wave.TRIANGLE, amp = 0.30f),
        )
    }
    private val shopBuyPcm by lazy {
        concat(
            synthTone(hz = 523.25f, durationMs = 65, wave = Wave.SQUARE, amp = 0.24f),
            synthTone(hz = 659.25f, durationMs = 65, wave = Wave.SQUARE, amp = 0.24f),
            synthTone(hz = 1046.50f, durationMs = 130, wave = Wave.SQUARE, amp = 0.28f),
        )
    }
    private val equipPcm by lazy {
        synthSweep(startHz = 480f, endHz = 820f, durationMs = 75, wave = Wave.SQUARE, amp = 0.22f)
    }
    private val coinCatchPcm by lazy {
        concat(
            synthTone(hz = 987.77f, durationMs = 45, wave = Wave.SQUARE, amp = 0.22f),
            synthTone(hz = 1318.51f, durationMs = 75, wave = Wave.SQUARE, amp = 0.24f),
        )
    }
    private val brickHitPcm by lazy {
        synthSweep(startHz = 180f, endHz = 62f, durationMs = 160, wave = Wave.SAW, amp = 0.34f)
    }
    private val windowShatterPcm by lazy {
        concat(
            synthDualTone(hzA = 210f, hzB = 95f, durationMs = 42, amp = 0.38f),
            synthFilteredNoiseBurst(startCutoffHz = 4200f, endCutoffHz = 1800f, durationMs = 145, amp = 0.34f),
            synthDualTone(hzA = 2480f, hzB = 3420f, durationMs = 55, amp = 0.16f),
            ShortArray(SAMPLE_RATE / 45),
            synthFilteredNoiseBurst(startCutoffHz = 3600f, endCutoffHz = 1200f, durationMs = 90, amp = 0.22f),
        )
    }
    private val doorBreachPcm by lazy {
        concat(
            synthDualTone(hzA = 95f, hzB = 185f, durationMs = 95, amp = 0.56f),
            synthFilteredNoiseBurst(startCutoffHz = 1400f, endCutoffHz = 280f, durationMs = 135, amp = 0.42f),
            synthSweep(startHz = 360f, endHz = 72f, durationMs = 110, wave = Wave.SAW, amp = 0.32f),
        )
    }
    private val repairFixPcm by lazy {
        concat(
            synthDualTone(hzA = 520f, hzB = 780f, durationMs = 36, amp = 0.28f),
            ShortArray(SAMPLE_RATE / 24),
            synthDualTone(hzA = 640f, hzB = 960f, durationMs = 46, amp = 0.32f),
            ShortArray(SAMPLE_RATE / 24),
            synthTone(hz = 1046.50f, durationMs = 75, wave = Wave.TRIANGLE, amp = 0.26f),
        )
    }
    private val doorKnockPcm by lazy {
        // Realistic wooden hollow-core apartment door knocks: woody low thud + knuckle tap + cavity resonance
        concat(
            mixPcm(
                synthSweep(startHz = 128f, endHz = 54f, durationMs = 55, wave = Wave.TRIANGLE, amp = 0.56f),
                synthFilteredNoiseBurst(startCutoffHz = 650f, endCutoffHz = 220f, durationMs = 36, amp = 0.28f),
                synthTone(hz = 295f, durationMs = 26, wave = Wave.TRIANGLE, amp = 0.20f),
            ),
            ShortArray(SAMPLE_RATE / 11),
            mixPcm(
                synthSweep(startHz = 136f, endHz = 56f, durationMs = 52, wave = Wave.TRIANGLE, amp = 0.58f),
                synthFilteredNoiseBurst(startCutoffHz = 700f, endCutoffHz = 240f, durationMs = 34, amp = 0.30f),
                synthTone(hz = 315f, durationMs = 24, wave = Wave.TRIANGLE, amp = 0.22f),
            ),
            ShortArray(SAMPLE_RATE / 11),
            mixPcm(
                synthSweep(startHz = 142f, endHz = 52f, durationMs = 64, wave = Wave.TRIANGLE, amp = 0.62f),
                synthFilteredNoiseBurst(startCutoffHz = 740f, endCutoffHz = 210f, durationMs = 42, amp = 0.32f),
                synthTone(hz = 305f, durationMs = 32, wave = Wave.TRIANGLE, amp = 0.22f),
            ),
        )
    }
    private val heavyPoliceKnockPcm by lazy {
        // Heavy LAPD / SWAT fist-pounding on wooden/steel-framed apartment door
        concat(
            mixPcm(
                synthSweep(startHz = 104f, endHz = 42f, durationMs = 72, wave = Wave.TRIANGLE, amp = 0.68f),
                synthFilteredNoiseBurst(startCutoffHz = 820f, endCutoffHz = 180f, durationMs = 52, amp = 0.38f),
                synthDualTone(hzA = 195f, hzB = 390f, durationMs = 34, amp = 0.24f),
            ),
            ShortArray(SAMPLE_RATE / 14),
            mixPcm(
                synthSweep(startHz = 110f, endHz = 44f, durationMs = 70, wave = Wave.TRIANGLE, amp = 0.70f),
                synthFilteredNoiseBurst(startCutoffHz = 860f, endCutoffHz = 190f, durationMs = 50, amp = 0.40f),
                synthDualTone(hzA = 205f, hzB = 410f, durationMs = 34, amp = 0.25f),
            ),
            ShortArray(SAMPLE_RATE / 14),
            mixPcm(
                synthSweep(startHz = 114f, endHz = 40f, durationMs = 82, wave = Wave.TRIANGLE, amp = 0.74f),
                synthFilteredNoiseBurst(startCutoffHz = 920f, endCutoffHz = 160f, durationMs = 60, amp = 0.42f),
                synthDualTone(hzA = 210f, hzB = 420f, durationMs = 42, amp = 0.28f),
            ),
        )
    }
    private val brickClatterPcm by lazy {
        concat(
            mixPcm(
                synthSweep(startHz = 185f, endHz = 68f, durationMs = 58, wave = Wave.TRIANGLE, amp = 0.46f),
                synthFilteredNoiseBurst(startCutoffHz = 1800f, endCutoffHz = 420f, durationMs = 65, amp = 0.36f),
            ),
            ShortArray(SAMPLE_RATE / 26),
            mixPcm(
                synthSweep(startHz = 155f, endHz = 62f, durationMs = 38, wave = Wave.TRIANGLE, amp = 0.30f),
                synthFilteredNoiseBurst(startCutoffHz = 1400f, endCutoffHz = 360f, durationMs = 42, amp = 0.22f),
            ),
        )
    }
    private val boomboxTuneStaticPcm by lazy {
        concat(
            synthTone(hz = 480f, durationMs = 18, wave = Wave.SQUARE, amp = 0.24f),
            synthFilteredNoiseBurst(startCutoffHz = 3200f, endCutoffHz = 1400f, durationMs = 140, amp = 0.26f),
            synthSweep(startHz = 1400f, endHz = 620f, durationMs = 65, wave = Wave.TRIANGLE, amp = 0.14f),
        )
    }
    private val radioClockBeepsPcm by lazy {
        concat(
            synthTone(hz = 880f, durationMs = 55, wave = Wave.SQUARE, amp = 0.24f),
            ShortArray(SAMPLE_RATE / 24),
            synthTone(hz = 880f, durationMs = 55, wave = Wave.SQUARE, amp = 0.24f),
            ShortArray(SAMPLE_RATE / 24),
            synthTone(hz = 1174.66f, durationMs = 110, wave = Wave.SQUARE, amp = 0.28f),
        )
    }
    private val turntableScratchPcm by lazy {
        concat(
            synthSweep(startHz = 320f, endHz = 820f, durationMs = 75, wave = Wave.SAW, amp = 0.26f),
            synthSweep(startHz = 820f, endHz = 240f, durationMs = 85, wave = Wave.SAW, amp = 0.28f),
            synthSweep(startHz = 260f, endHz = 690f, durationMs = 70, wave = Wave.SAW, amp = 0.24f),
        )
    }
    private val gamingPcBootPcm by lazy {
        concat(
            synthTone(hz = 523.25f, durationMs = 55, wave = Wave.TRIANGLE, amp = 0.24f),
            synthTone(hz = 659.25f, durationMs = 55, wave = Wave.TRIANGLE, amp = 0.26f),
            synthTone(hz = 783.99f, durationMs = 55, wave = Wave.TRIANGLE, amp = 0.28f),
            synthTone(hz = 1046.50f, durationMs = 135, wave = Wave.TRIANGLE, amp = 0.30f),
        )
    }
    private val lightSwitchClickPcm by lazy {
        concat(
            synthTone(hz = 1650f, durationMs = 16, wave = Wave.SQUARE, amp = 0.28f),
            synthSweep(startHz = 240f, endHz = 440f, durationMs = 55, wave = Wave.TRIANGLE, amp = 0.22f),
        )
    }
    private val airMattressPumpPcm by lazy {
        concat(
            synthFilteredNoiseBurst(startCutoffHz = 520f, endCutoffHz = 1480f, durationMs = 145, amp = 0.24f),
            synthSweep(startHz = 140f, endHz = 220f, durationMs = 110, wave = Wave.TRIANGLE, amp = 0.20f),
        )
    }
    private val microwaveBeepPcm by lazy {
        concat(
            synthTone(hz = 2040f, durationMs = 85, wave = Wave.TRIANGLE, amp = 0.24f),
            ShortArray(SAMPLE_RATE / 20),
            synthTone(hz = 2040f, durationMs = 110, wave = Wave.TRIANGLE, amp = 0.26f),
        )
    }
    private val fridgeDoorPcm by lazy {
        concat(
            synthFilteredNoiseBurst(startCutoffHz = 400f, endCutoffHz = 950f, durationMs = 70, amp = 0.22f),
            synthSweep(startHz = 140f, endHz = 82f, durationMs = 95, wave = Wave.TRIANGLE, amp = 0.30f),
        )
    }
    private val neonBuzzSwitchPcm by lazy {
        concat(
            synthTone(hz = 120f, durationMs = 35, wave = Wave.SAW, amp = 0.22f),
            ShortArray(SAMPLE_RATE / 45),
            synthTone(hz = 120f, durationMs = 110, wave = Wave.SAW, amp = 0.24f),
        )
    }
    private val fanSpinStartPcm by lazy {
        synthFilteredNoiseBurst(startCutoffHz = 280f, endCutoffHz = 960f, durationMs = 190, amp = 0.24f)
    }
    private val tvChannelStaticPcm by lazy {
        concat(
            synthTone(hz = 1120f, durationMs = 22, wave = Wave.SQUARE, amp = 0.20f),
            synthFilteredNoiseBurst(startCutoffHz = 2600f, endCutoffHz = 1100f, durationMs = 120, amp = 0.24f),
        )
    }
    private val stereoBassDropPcm by lazy {
        concat(
            synthSweep(startHz = 115f, endHz = 44f, durationMs = 210, wave = Wave.TRIANGLE, amp = 0.44f),
            synthTone(hz = 880f, durationMs = 45, wave = Wave.TRIANGLE, amp = 0.16f),
        )
    }
    private val doorOpenPcm by lazy {
        concat(
            synthTone(hz = 620f, durationMs = 22, wave = Wave.SQUARE, amp = 0.20f),
            synthTone(hz = 410f, durationMs = 28, wave = Wave.TRIANGLE, amp = 0.24f),
            synthFilteredNoiseBurst(startCutoffHz = 500f, endCutoffHz = 1400f, durationMs = 55, amp = 0.14f),
            synthSweep(startHz = 240f, endHz = 365f, durationMs = 135, wave = Wave.SAW, amp = 0.16f),
            synthSweep(startHz = 350f, endHz = 295f, durationMs = 85, wave = Wave.TRIANGLE, amp = 0.14f),
        )
    }
    private val doorShutPcm by lazy {
        concat(
            synthFilteredNoiseBurst(startCutoffHz = 900f, endCutoffHz = 180f, durationMs = 45, amp = 0.24f),
            synthSweep(startHz = 135f, endHz = 42f, durationMs = 120, wave = Wave.TRIANGLE, amp = 0.48f),
            ShortArray(SAMPLE_RATE / 55),
            synthDualTone(hzA = 320f, hzB = 780f, durationMs = 34, amp = 0.22f),
        )
    }
    private val policeRadioPcm by lazy {
        concat(
            synthMdc1200Burst(durationMs = 90, amp = 0.16f),
            synthTone(hz = 1780f, durationMs = 45, wave = Wave.SQUARE, amp = 0.14f),
            synthFilteredNoiseBurst(startCutoffHz = 2200f, endCutoffHz = 950f, durationMs = 85, amp = 0.14f),
        )
    }
    private val policeSirenBlipPcm by lazy {
        concat(
            synthSweep(startHz = 660f, endHz = 1180f, durationMs = 120, wave = Wave.TRIANGLE, amp = 0.20f),
            ShortArray(SAMPLE_RATE / 18),
            synthSweep(startHz = 700f, endHz = 1220f, durationMs = 120, wave = Wave.TRIANGLE, amp = 0.20f),
        )
    }
    private val sprayPaintHissPcm by lazy {
        // Pressurized spray nozzle 'shhh' burst: bright filtered aerosol hiss
        mixPcm(
            synthFilteredNoiseBurst(startCutoffHz = 5200f, endCutoffHz = 3400f, durationMs = 190, amp = 0.34f),
            synthFilteredNoiseBurst(startCutoffHz = 2600f, endCutoffHz = 2100f, durationMs = 190, amp = 0.20f),
        )
    }
    private val sprayCanClackPcm by lazy {
        // Rhythmic steel mixing-ball 'clack-clack' inside rattle can
        concat(
            mixPcm(
                synthDualTone(hzA = 2140f, hzB = 3480f, durationMs = 18, amp = 0.36f),
                synthFilteredNoiseBurst(startCutoffHz = 4600f, endCutoffHz = 1900f, durationMs = 14, amp = 0.28f),
            ),
            ShortArray(SAMPLE_RATE / 42),
            mixPcm(
                synthDualTone(hzA = 1960f, hzB = 3190f, durationMs = 20, amp = 0.32f),
                synthFilteredNoiseBurst(startCutoffHz = 4200f, endCutoffHz = 1700f, durationMs = 16, amp = 0.24f),
            ),
        )
    }
    private val deliveryBellPcm by lazy {
        concat(
            synthTone(hz = 880f, durationMs = 90, wave = Wave.TRIANGLE, amp = 0.26f),
            ShortArray(SAMPLE_RATE / 28),
            synthTone(hz = 1174.66f, durationMs = 140, wave = Wave.TRIANGLE, amp = 0.28f),
        )
    }
    private val stormShiftPcm by lazy {
        concat(
            synthSweep(startHz = 160f, endHz = 48f, durationMs = 220, wave = Wave.NOISE, amp = 0.35f),
            synthSweep(startHz = 110f, endHz = 52f, durationMs = 180, wave = Wave.SAW, amp = 0.28f),
        )
    }
    private val rainShiftPcm by lazy {
        concat(
            synthSweep(startHz = 600f, endHz = 320f, durationMs = 170, wave = Wave.NOISE, amp = 0.20f),
            synthTone(hz = 392f, durationMs = 120, wave = Wave.TRIANGLE, amp = 0.22f),
        )
    }
    private val smogShiftPcm by lazy {
        synthSweep(startHz = 135f, endHz = 95f, durationMs = 260, wave = Wave.SAW, amp = 0.24f)
    }
    private val sunnyShiftPcm by lazy {
        concat(
            synthTone(hz = 523.25f, durationMs = 90, wave = Wave.TRIANGLE, amp = 0.26f),
            synthTone(hz = 659.25f, durationMs = 130, wave = Wave.TRIANGLE, amp = 0.28f),
        )
    }
    private val clearShiftPcm by lazy {
        synthTone(hz = 440f, durationMs = 150, wave = Wave.TRIANGLE, amp = 0.22f)
    }
    private val trashClankPcm by lazy {
        concat(
            synthSweep(startHz = 280f, endHz = 110f, durationMs = 80, wave = Wave.SAW, amp = 0.32f),
            synthTone(hz = 540f, durationMs = 60, wave = Wave.SQUARE, amp = 0.22f),
            synthSweep(startHz = 190f, endHz = 75f, durationMs = 100, wave = Wave.NOISE, amp = 0.28f),
        )
    }
    private val trashChimePcm by lazy {
        concat(
            synthTone(hz = 1046.50f, durationMs = 90, wave = Wave.TRIANGLE, amp = 0.30f),
            synthTone(hz = 1318.51f, durationMs = 120, wave = Wave.TRIANGLE, amp = 0.32f),
            synthTone(hz = 1567.98f, durationMs = 180, wave = Wave.TRIANGLE, amp = 0.35f),
        )
    }
    private val trashSortRecyclePcm by lazy {
        // Crisp aluminum/bottle clink into blue recycle bin + bright confirmation chime
        concat(
            mixPcm(
                synthDualTone(hzA = 1480f, hzB = 2210f, durationMs = 48, amp = 0.24f),
                synthFilteredNoiseBurst(startCutoffHz = 2400f, endCutoffHz = 4200f, durationMs = 36, amp = 0.18f),
            ),
            ShortArray(SAMPLE_RATE / 50),
            synthTone(hz = 1174.66f, durationMs = 60, wave = Wave.TRIANGLE, amp = 0.26f),
            synthTone(hz = 1567.98f, durationMs = 95, wave = Wave.TRIANGLE, amp = 0.28f),
        )
    }
    private val trashSortGarbagePcm by lazy {
        // Heavy plastic trash bag crinkle + rubber municipal bin drop thump
        concat(
            synthFilteredNoiseBurst(startCutoffHz = 950f, endCutoffHz = 2600f, durationMs = 55, amp = 0.26f),
            mixPcm(
                synthSweep(startHz = 135f, endHz = 48f, durationMs = 90, wave = Wave.TRIANGLE, amp = 0.42f),
                synthTone(hz = 493.88f, durationMs = 45, wave = Wave.TRIANGLE, amp = 0.16f),
            ),
        )
    }
    private val trashWrongCanPcm by lazy {
        // Hollow contaminated bin metallic rattle + error buzz
        concat(
            mixPcm(
                synthDualTone(hzA = 310f, hzB = 465f, durationMs = 90, amp = 0.26f),
                synthSweep(startHz = 165f, endHz = 78f, durationMs = 150, wave = Wave.SAW, amp = 0.30f),
            ),
        )
    }
    private val canSlidePcm by lazy {
        // Heavy municipal plastic & metal trash can dragged across gritty asphalt/concrete:
        // textured scraping friction + hollow resonant bin body rumble + pavement skipping
        mixPcm(
            synthFilteredNoiseBurst(startCutoffHz = 680f, endCutoffHz = 1600f, durationMs = 175, amp = 0.44f),
            synthSweep(startHz = 150f, endHz = 70f, durationMs = 185, wave = Wave.TRIANGLE, amp = 0.46f),
            synthSweep(startHz = 240f, endHz = 95f, durationMs = 150, wave = Wave.NOISE, amp = 0.38f),
            synthDualTone(hzA = 95f, hzB = 185f, durationMs = 165, amp = 0.28f),
        )
    }
    private val crowdCheerPcm by lazy {
        // Huge roaring club crowd cheering, whistling and clapping in freestyle audience
        mixPcm(
            synthFilteredNoiseBurst(startCutoffHz = 480f, endCutoffHz = 1650f, durationMs = 420, amp = 0.44f),
            synthFilteredNoiseBurst(startCutoffHz = 950f, endCutoffHz = 2800f, durationMs = 380, amp = 0.36f),
            synthSweep(startHz = 1750f, endHz = 2450f, durationMs = 280, wave = Wave.TRIANGLE, amp = 0.22f),
            synthSweep(startHz = 1920f, endHz = 2650f, durationMs = 310, wave = Wave.TRIANGLE, amp = 0.20f),
            synthDualTone(hzA = 340f, hzB = 680f, durationMs = 400, amp = 0.26f),
        )
    }
    private val crowdBooPcm by lazy {
        // Disappointed crowd reaction / boo & tomato splat
        mixPcm(
            synthSweep(startHz = 320f, endHz = 150f, durationMs = 360, wave = Wave.SAW, amp = 0.38f),
            synthFilteredNoiseBurst(startCutoffHz = 820f, endCutoffHz = 340f, durationMs = 320, amp = 0.34f),
            synthSweep(startHz = 210f, endHz = 60f, durationMs = 180, wave = Wave.TRIANGLE, amp = 0.42f),
        )
    }
    private val diceRollPcm by lazy {
        // Hard dice tumbling and rattling on alley pavement
        concat(
            mixPcm(
                synthDualTone(hzA = 1250f, hzB = 2180f, durationMs = 22, amp = 0.34f),
                synthFilteredNoiseBurst(startCutoffHz = 2200f, endCutoffHz = 4800f, durationMs = 20, amp = 0.25f),
            ),
            ShortArray(SAMPLE_RATE / 48),
            mixPcm(
                synthDualTone(hzA = 1420f, hzB = 2460f, durationMs = 26, amp = 0.36f),
                synthFilteredNoiseBurst(startCutoffHz = 2600f, endCutoffHz = 5200f, durationMs = 24, amp = 0.26f),
            ),
            ShortArray(SAMPLE_RATE / 40),
            synthTone(hz = 980f, durationMs = 35, wave = Wave.TRIANGLE, amp = 0.28f),
        )
    }
    private val carCrashPcm by lazy {
        // High-energy metal impact crunch + glass shatter + tire skid
        concat(
            synthSweep(startHz = 1600f, endHz = 620f, durationMs = 90, wave = Wave.SAW, amp = 0.32f),
            mixPcm(
                synthDualTone(hzA = 95f, hzB = 165f, durationMs = 240, amp = 0.58f),
                synthFilteredNoiseBurst(startCutoffHz = 3200f, endCutoffHz = 650f, durationMs = 280, amp = 0.52f),
                synthDualTone(hzA = 2800f, hzB = 4200f, durationMs = 110, amp = 0.28f),
            ),
            ShortArray(SAMPLE_RATE / 30),
            synthFilteredNoiseBurst(startCutoffHz = 2400f, endCutoffHz = 480f, durationMs = 180, amp = 0.30f),
        )
    }
    private val carHornPcm by lazy {
        // Dual-tone traffic jam horn blare
        concat(
            synthDualTone(hzA = 349.23f, hzB = 440.0f, durationMs = 160, amp = 0.38f),
            ShortArray(SAMPLE_RATE / 25),
            synthDualTone(hzA = 349.23f, hzB = 440.0f, durationMs = 240, amp = 0.42f),
        )
    }
    private val gunshotPcm by lazy {
        // Rapid drive-by firearm burst with urban slapback echo and tire screech
        concat(
            mixPcm(
                synthSweep(startHz = 420f, endHz = 60f, durationMs = 60, wave = Wave.TRIANGLE, amp = 0.65f),
                synthFilteredNoiseBurst(startCutoffHz = 4500f, endCutoffHz = 850f, durationMs = 75, amp = 0.55f),
            ),
            ShortArray(SAMPLE_RATE / 26),
            mixPcm(
                synthSweep(startHz = 440f, endHz = 65f, durationMs = 55, wave = Wave.TRIANGLE, amp = 0.68f),
                synthFilteredNoiseBurst(startCutoffHz = 4600f, endCutoffHz = 800f, durationMs = 70, amp = 0.58f),
            ),
            ShortArray(SAMPLE_RATE / 24),
            mixPcm(
                synthSweep(startHz = 410f, endHz = 55f, durationMs = 65, wave = Wave.TRIANGLE, amp = 0.70f),
                synthFilteredNoiseBurst(startCutoffHz = 4400f, endCutoffHz = 750f, durationMs = 85, amp = 0.60f),
            ),
            ShortArray(SAMPLE_RATE / 16),
            synthSweep(startHz = 1600f, endHz = 800f, durationMs = 140, wave = Wave.NOISE, amp = 0.28f),
        )
    }
    private val fireHornPcm by lazy {
        // Deep LAFD emergency air horn blast
        concat(
            synthDualTone(hzA = 220.0f, hzB = 311.13f, durationMs = 380, amp = 0.48f),
            ShortArray(SAMPLE_RATE / 25),
            synthDualTone(hzA = 220.0f, hzB = 311.13f, durationMs = 220, amp = 0.44f),
        )
    }
    private val handcuffClickPcm by lazy {
        // Metallic ratchet mechanism of police handcuffs
        concat(
            synthDualTone(hzA = 1850f, hzB = 3400f, durationMs = 18, amp = 0.38f),
            ShortArray(SAMPLE_RATE / 50),
            synthDualTone(hzA = 1920f, hzB = 3600f, durationMs = 22, amp = 0.42f),
            ShortArray(SAMPLE_RATE / 40),
            synthDualTone(hzA = 2100f, hzB = 3900f, durationMs = 25, amp = 0.45f),
        )
    }
    private val lakersCelebrationPcm by lazy {
        // Rhythmic "Let's Go Lakers!" fan car horn honk rhythm + celebratory cheers
        val honkLow = synthDualTone(hzA = 349.23f, hzB = 440.00f, durationMs = 100, amp = 0.42f)
        val honkQuick = synthDualTone(hzA = 392.00f, hzB = 493.88f, durationMs = 65, amp = 0.45f)
        val gapShort = ShortArray(SAMPLE_RATE * 80 / 1000)
        val gapLong = ShortArray(SAMPLE_RATE * 110 / 1000)
        val rhythmicHorns = concat(
            honkLow, gapShort,
            honkLow, gapShort,
            honkLow, gapLong,
            honkQuick, ShortArray(SAMPLE_RATE * 40 / 1000), honkQuick,
        )
        mixPcm(
            rhythmicHorns,
            crowdCheerPcm,
        )
    }
    private val scavengeRummagePcm by lazy {
        concat(
            synthFilteredNoiseBurst(startCutoffHz = 600f, endCutoffHz = 2200f, durationMs = 65, amp = 0.22f),
            synthTone(hz = 310f, durationMs = 35, wave = Wave.SAW, amp = 0.18f),
            ShortArray(SAMPLE_RATE / 40),
            synthFilteredNoiseBurst(startCutoffHz = 900f, endCutoffHz = 2800f, durationMs = 85, amp = 0.24f),
            synthTone(hz = 460f, durationMs = 30, wave = Wave.TRIANGLE, amp = 0.16f),
        )
    }
    private val scavengeJackpotPcm by lazy {
        concat(
            synthTone(hz = 659.25f, durationMs = 80, wave = Wave.TRIANGLE, amp = 0.28f),
            synthTone(hz = 880.00f, durationMs = 90, wave = Wave.TRIANGLE, amp = 0.30f),
            synthTone(hz = 1318.51f, durationMs = 140, wave = Wave.SQUARE, amp = 0.26f),
            synthTone(hz = 1760.00f, durationMs = 190, wave = Wave.TRIANGLE, amp = 0.32f),
        )
    }
    private val scavengeAlertWarningPcm by lazy {
        concat(
            synthSweep(startHz = 320f, endHz = 740f, durationMs = 110, wave = Wave.SAW, amp = 0.28f),
            ShortArray(SAMPLE_RATE / 35),
            synthSweep(startHz = 340f, endHz = 780f, durationMs = 120, wave = Wave.SAW, amp = 0.30f),
        )
    }
    private val scannerPowerOnPcm by lazy {
        concat(
            synthTone(hz = 920f, durationMs = 28, wave = Wave.SQUARE, amp = 0.22f),
            synthFilteredNoiseBurst(startCutoffHz = 1200f, endCutoffHz = 3200f, durationMs = 85, amp = 0.20f),
            synthTone(hz = 1140f, durationMs = 45, wave = Wave.TRIANGLE, amp = 0.16f),
        )
    }
    private val scannerPowerOffPcm by lazy {
        concat(
            synthFilteredNoiseBurst(startCutoffHz = 2600f, endCutoffHz = 700f, durationMs = 70, amp = 0.16f),
            synthTone(hz = 420f, durationMs = 35, wave = Wave.TRIANGLE, amp = 0.18f),
        )
    }
    private val scannerSquelchOpenPcm by lazy {
        concat(
            synthFilteredNoiseBurst(startCutoffHz = 1500f, endCutoffHz = 3400f, durationMs = 75, amp = 0.17f),
            synthMdc1200Burst(durationMs = 88, amp = 0.16f),
        )
    }
    private val scannerSquelchClosePcm by lazy {
        concat(
            synthTone(hz = 1050f, durationMs = 45, wave = Wave.TRIANGLE, amp = 0.14f),
            synthFilteredNoiseBurst(startCutoffHz = 2900f, endCutoffHz = 850f, durationMs = 85, amp = 0.16f),
        )
    }
    private val scannerRepeaterTailPcm by lazy {
        concat(
            ShortArray(SAMPLE_RATE / 36),
            synthTone(hz = 1046f, durationMs = 50, wave = Wave.TRIANGLE, amp = 0.14f),
            synthFilteredNoiseBurst(startCutoffHz = 2700f, endCutoffHz = 820f, durationMs = 95, amp = 0.15f),
        )
    }
    private val scannerPriorityIntroPcm by lazy {
        concat(
            synthFilteredNoiseBurst(startCutoffHz = 1700f, endCutoffHz = 3300f, durationMs = 60, amp = 0.15f),
            synthMdc1200Burst(durationMs = 85, amp = 0.16f),
            synthDualTone(hzA = 980f, hzB = 1960f, durationMs = 75, amp = 0.15f),
            ShortArray(SAMPLE_RATE / 55),
            synthDualTone(hzA = 1470f, hzB = 2205f, durationMs = 85, amp = 0.15f),
        )
    }
    private val scannerFireToneOutPcm by lazy {
        concat(
            synthFilteredNoiseBurst(startCutoffHz = 1400f, endCutoffHz = 2900f, durationMs = 45, amp = 0.14f),
            synthTone(hz = 855.0f, durationMs = 115, wave = Wave.TRIANGLE, amp = 0.22f),
            ShortArray(SAMPLE_RATE / 60),
            synthTone(hz = 1122.5f, durationMs = 155, wave = Wave.TRIANGLE, amp = 0.23f),
            synthMdc1200Burst(durationMs = 65, amp = 0.13f),
        )
    }
    private val scannerEmsToneOutPcm by lazy {
        concat(
            synthFilteredNoiseBurst(startCutoffHz = 1600f, endCutoffHz = 3100f, durationMs = 45, amp = 0.14f),
            synthTone(hz = 1420f, durationMs = 65, wave = Wave.TRIANGLE, amp = 0.19f),
            synthTone(hz = 960f, durationMs = 65, wave = Wave.TRIANGLE, amp = 0.18f),
            synthTone(hz = 1420f, durationMs = 80, wave = Wave.TRIANGLE, amp = 0.20f),
        )
    }
    private val scannerAirOpsPcm by lazy {
        concat(
            synthFilteredNoiseBurst(startCutoffHz = 1800f, endCutoffHz = 3400f, durationMs = 55, amp = 0.14f),
            synthTone(hz = 1920f, durationMs = 35, wave = Wave.TRIANGLE, amp = 0.14f),
            synthMdc1200Burst(durationMs = 60, amp = 0.13f),
        )
    }
    private val scannerQuindarBeepPcm by lazy {
        concat(
            synthDualTone(hzA = 2524f, hzB = 1980f, durationMs = 55, amp = 0.18f),
            ShortArray(SAMPLE_RATE / 45),
            synthDualTone(hzA = 2350f, hzB = 1760f, durationMs = 65, amp = 0.16f),
        )
    }
    private val scannerScanTickPcm by lazy {
        concat(
            synthTone(hz = 1480f, durationMs = 16, wave = Wave.TRIANGLE, amp = 0.050f),
            synthFilteredNoiseBurst(startCutoffHz = 2100f, endCutoffHz = 2600f, durationMs = 22, amp = 0.042f),
        )
    }

    fun startAmbienceIfNeeded() {
        if (released || ambientStarted) return
        ambientStarted = true
        val thread = Thread({ runAmbientLoop() }, "krappy-ambient-thread").apply {
            isDaemon = true
            priority = Thread.MIN_PRIORITY + 1
        }
        ambientThread = thread
        thread.start()
    }

    fun updateAmbience(weather: WeatherType, isSleeping: Boolean) {
        currentWeather = weather
        isSleepingMode = isSleeping
    }

    fun updateDayProgress(progress: Float) {
        currentDayProgress = progress.coerceIn(0f, 1f)
    }

    fun setRaidActive(active: Boolean) {
        isRaidActive = active
    }

    fun setAppPaused(paused: Boolean) {
        appPaused = paused
        if (paused && !backgroundScannerActive) {
            stopScannerVoice()
        }
    }

    fun setBackgroundScannerActive(active: Boolean) {
        backgroundScannerActive = active
        if (!active && appPaused) {
            stopScannerVoice()
        }
    }

    fun updateSettings(settings: GameSettings) {
        masterVolume = settings.masterVolume.coerceIn(0f, 1f)
        sfxVolume = settings.sfxVolume.coerceIn(0f, 1f)
        weatherVolume = settings.weatherVolume.coerceIn(0f, 1f)
        radioVolume = settings.radioVolume.coerceIn(0f, 1f)
        streamerSafeAudio = settings.streamerSafeAudio
        if (_isMuted.value != settings.muteAll) {
            _isMuted.value = settings.muteAll
            if (settings.muteAll) stopScannerVoice()
        }
    }

    fun toggleMute() {
        val next = !_isMuted.value
        _isMuted.value = next
        if (next) stopScannerVoice()
    }

    fun setMuted(muted: Boolean) {
        _isMuted.value = muted
        if (muted) stopScannerVoice()
    }

    fun playPoke() = enqueuePlay(pokePcm)
    fun playThrow() = enqueuePlay(throwPcm)
    fun playThump() = enqueuePlay(thumpPcm)
    fun playChairCreak() = enqueuePlay(chairCreakPcm)
    fun playChairPickup() = enqueuePlay(chairPickupPcm)
    fun playChairDrop() = enqueuePlay(chairDropPcm)
    fun playFeed() = enqueuePlay(feedPcm)
    fun playWash() = enqueuePlay(washPcm)
    fun playSleep() = enqueuePlay(sleepPcm)
    fun playShopOpen() = enqueuePlay(shopOpenPcm)
    fun playShopBuy() = enqueuePlay(shopBuyPcm)
    fun playEquip() = enqueuePlay(equipPcm)
    fun playCoinCatch() = enqueuePlay(coinCatchPcm)
    fun playBrickHit() = enqueuePlay(brickHitPcm)
    fun playWindowShatter() = enqueuePlay(windowShatterPcm)
    fun playDoorBreach() = enqueuePlay(doorBreachPcm, isScannerChannel = true)
    fun playRepairFix() = enqueuePlay(repairFixPcm)
    fun playDoorKnock(isPolice: Boolean = false) {
        enqueuePlay(if (isPolice) heavyPoliceKnockPcm else doorKnockPcm, isScannerChannel = true)
    }
    fun playBrickClatter() = enqueuePlay(brickClatterPcm)
    fun playBrickThrowWhoosh() = enqueuePlay(throwPcm)
    fun playDoorOpen() = enqueuePlay(doorOpenPcm)
    fun playDoorShut() = enqueuePlay(doorShutPcm)
    fun playPoliceRadio() = enqueuePlay(policeRadioPcm, isScannerChannel = true)
    fun playPoliceSirenBlip() = enqueuePlay(policeSirenBlipPcm, isScannerChannel = true)
    fun playDeliveryBell() = enqueuePlay(deliveryBellPcm)
    fun playTrashClank() = enqueuePlay(trashClankPcm)
    fun playTrashChime() = enqueuePlay(trashChimePcm)
    fun playTrashSortRecycle() = enqueuePlay(trashSortRecyclePcm)
    fun playTrashSortGarbage() = enqueuePlay(trashSortGarbagePcm)
    fun playTrashWrongCan() = enqueuePlay(trashWrongCanPcm)
    fun playCanSlide() {
        val now = android.os.SystemClock.elapsedRealtime()
        if (now - lastCanSlideSfxMs >= 95L) {
            lastCanSlideSfxMs = now
            enqueuePlay(canSlidePcm)
        }
    }
    fun playCrowdCheer() = enqueuePlay(crowdCheerPcm)
    fun playCrowdBoo() = enqueuePlay(crowdBooPcm)
    fun playDiceRoll() = enqueuePlay(diceRollPcm)
    fun setGameplayEnvironment(env: GameplaySoundEnvironment) {
        gameplayEnvironment = env
    }
    fun playScavengeRummage() = enqueuePlay(scavengeRummagePcm)
    fun playScavengeJackpot() = enqueuePlay(scavengeJackpotPcm)
    fun playScavengeAlertWarning() = enqueuePlay(scavengeAlertWarningPcm)
    fun playScannerPowerToggle(on: Boolean) {
        if (!on) stopScannerVoice()
        enqueuePlay(if (on) scannerPowerOnPcm else scannerPowerOffPcm, isScannerChannel = true)
    }
    fun playScannerSquelchOpen() = enqueuePlay(scannerSquelchOpenPcm, isScannerChannel = true)
    fun playScannerSquelchClose() = enqueuePlay(scannerSquelchClosePcm, isScannerChannel = true)
    fun playScannerQuindarBeep() = enqueuePlay(scannerQuindarBeepPcm, isScannerChannel = true)
    fun playScannerScanTick() = enqueuePlay(scannerScanTickPcm, isScannerChannel = true)
    fun playSprayPaintHiss() = enqueuePlay(sprayPaintHissPcm)
    fun playSprayCanClack() = enqueuePlay(sprayCanClackPcm)
    fun playCarCrash() = enqueuePlay(carCrashPcm)
    fun playCarHorn() = enqueuePlay(carHornPcm)
    fun playGunshots() = enqueuePlay(gunshotPcm)
    fun playFireHorn() = enqueuePlay(fireHornPcm)
    fun playHandcuffClick() = enqueuePlay(handcuffClickPcm)
    fun playLakersCelebration() = enqueuePlay(lakersCelebrationPcm)

    internal fun enqueuePcmWithGain(samples: ShortArray, gain: Float, isScannerChannel: Boolean = false) {
        if (released || _isMuted.value || samples.isEmpty()) return
        if (appPaused && !(backgroundScannerActive && isScannerChannel)) return
        val clampedGain = gain.coerceIn(0f, 1f)
        if (clampedGain <= 0.01f) return
        runCatching {
            executor.execute {
                if (released || _isMuted.value) return@execute
                if (appPaused && !(backgroundScannerActive && isScannerChannel)) return@execute
                playBufferBlocking(samples, clampedGain)
            }
        }
    }

    internal fun pcmBufferForCue(cueKey: String): ShortArray? = when (cueKey) {
        "POKE" -> pokePcm
        "THROW" -> throwPcm
        "THUMP" -> thumpPcm
        "CHAIR_CREAK" -> chairCreakPcm
        "CHAIR_PICKUP" -> chairPickupPcm
        "CHAIR_DROP" -> chairDropPcm
        "FEED" -> feedPcm
        "WASH" -> washPcm
        "SLEEP" -> sleepPcm
        "SHOP_OPEN" -> shopOpenPcm
        "SHOP_BUY" -> shopBuyPcm
        "EQUIP" -> equipPcm
        "COIN_CATCH" -> coinCatchPcm
        "BRICK_HIT" -> brickHitPcm
        "BRICK_CLATTER" -> brickClatterPcm
        "WINDOW_SHATTER" -> windowShatterPcm
        "DOOR_BREACH" -> doorBreachPcm
        "REPAIR_FIX" -> repairFixPcm
        "DOOR_KNOCK" -> doorKnockPcm
        "POLICE_DOOR_KNOCK" -> heavyPoliceKnockPcm
        "DOOR_OPEN" -> doorOpenPcm
        "DOOR_SHUT" -> doorShutPcm
        "POLICE_RADIO" -> policeRadioPcm
        "POLICE_SIREN" -> policeSirenBlipPcm
        "DELIVERY_BELL" -> deliveryBellPcm
        "TRASH_CLANK" -> trashClankPcm
        "TRASH_CHIME" -> trashChimePcm
        "SCRAP_SORT_RECYCLE" -> trashSortRecyclePcm
        "SCRAP_SORT_TRASH" -> trashSortGarbagePcm
        "SCRAP_WRONG_BIN" -> trashWrongCanPcm
        "BIN_SLIDE" -> canSlidePcm
        "CROWD_CHEER" -> crowdCheerPcm
        "CROWD_BOO" -> crowdBooPcm
        "DICE_ROLL" -> diceRollPcm
        "CAR_CRASH" -> carCrashPcm
        "CAR_HORN" -> carHornPcm
        "GUNSHOTS" -> gunshotPcm
        "FIRE_HORN" -> fireHornPcm
        "HANDCUFF_CLICK" -> handcuffClickPcm
        "LAKERS_CELEBRATION" -> lakersCelebrationPcm
        "SCAVENGE_RUMMAGE" -> scavengeRummagePcm
        "SCAVENGE_JACKPOT" -> scavengeJackpotPcm
        "SCAVENGE_ALERT" -> scavengeAlertWarningPcm
        "SCANNER_POWER_ON" -> scannerPowerOnPcm
        "SCANNER_POWER_OFF" -> scannerPowerOffPcm
        "SCANNER_SQUELCH_OPEN" -> scannerSquelchOpenPcm
        "SCANNER_SQUELCH_CLOSE" -> scannerSquelchClosePcm
        "SCANNER_QUINDAR" -> scannerQuindarBeepPcm
        "SCANNER_TICK" -> scannerScanTickPcm
        "SPRAY_PAINT_HISS" -> sprayPaintHissPcm
        "SPRAY_CAN_CLACK" -> sprayCanClackPcm
        else -> null
    }

    fun setBoomboxState(playing: Boolean, stationIndex: Int) {
        boomboxPlaying = playing
        boomboxStation = LaRadioStation.byIndex(stationIndex)
    }

    fun playBoomboxTuneStatic(station: LaRadioStation, announceDjDrop: Boolean = true) {
        boomboxStation = station
        enqueuePlay(boomboxTuneStaticPcm, isScannerChannel = true)
        if (announceDjDrop && !streamerSafeAudio) {
            val drop = station.djDropLines[(utteranceCounter.incrementAndGet() % station.djDropLines.size).toInt()]
            val profile = when (station) {
                LaRadioStation.KNX_971 -> CharacterVoiceProfile.DET_RAND
                LaRadioStation.KJLH_1023 -> CharacterVoiceProfile.NEIGHBOR_FEMALE
                LaRadioStation.KDAY_935 -> CharacterVoiceProfile.NEIGHBOR_MALE
                else -> CharacterVoiceProfile.WILLY_G
            }
            speakCharacterLine(drop, profile, interrupt = false)
        }
    }

    fun playItemAudioFx(itemId: String) {
        when (itemId) {
            "furn_boombox" -> enqueuePlay(boomboxTuneStaticPcm, isScannerChannel = true)
            "furn_stereo_deck" -> enqueuePlay(stereoBassDropPcm, isScannerChannel = true)
            "furn_turntable" -> enqueuePlay(turntableScratchPcm, isScannerChannel = true)
            "furn_arcade_tv", "furn_smart_tv" -> enqueuePlay(tvChannelStaticPcm)
            "furn_gaming_pc" -> enqueuePlay(gamingPcBootPcm)
            "furn_alarm_radio", "furn_wall_clock", "furn_neon_clock" -> enqueuePlay(radioClockBeepsPcm)
            "furn_microwave" -> enqueuePlay(microwaveBeepPcm)
            "furn_mini_fridge" -> enqueuePlay(fridgeDoorPcm)
            "furn_box_fan" -> enqueuePlay(fanSpinStartPcm)
            "furn_crate_lamp", "furn_floor_lamp", "furn_lava_lamp" -> enqueuePlay(lightSwitchClickPcm)
            "furn_neon_sign" -> enqueuePlay(neonBuzzSwitchPcm)
            "furn_trash_can" -> enqueuePlay(trashClankPcm)
            "furn_air_mattress" -> enqueuePlay(airMattressPumpPcm)
            else -> enqueuePlay(shopBuyPcm)
        }
    }

    fun speakScannerDispatch(
        rawText: String,
        isPriority: Boolean,
        agency: ScannerAgency = ScannerAgency.POLICE,
        voicePitch: Float = 0.88f,
        voiceRate: Float = 1.14f,
        voiceType: String = "MALE_PATROL",
    ) {
        if (released || _isMuted.value || (appPaused && !backgroundScannerActive)) return
        if (!com.example.simulation.PoliceScannerEngine.shouldSpeakTransmission(rawText)) return
        val introPcm = when {
            isPriority -> scannerPriorityIntroPcm
            agency == ScannerAgency.FIRE -> scannerFireToneOutPcm
            agency == ScannerAgency.AMBULANCE -> scannerEmsToneOutPcm
            agency == ScannerAgency.TACTICAL || agency == ScannerAgency.URBAN -> scannerAirOpsPcm
            else -> scannerSquelchOpenPcm
        }
        enqueuePlay(introPcm, isScannerChannel = true)
        val stripped = com.example.simulation.PoliceScannerEngine.formatTransmissionForSpeech(rawText)
        val spoken = formatDispatchForSpeech(stripped)
        if (spoken.isBlank()) return
        val activeTts = tts
        if (activeTts != null && ttsReady) {
            runCatching {
                val mappedVoice = availableVoices[voiceType] ?: when {
                    voiceType.startsWith("FEMALE") -> availableVoices["FEMALE"]
                    voiceType.startsWith("FIRE") -> availableVoices["DEEP_MALE"]
                    else -> availableVoices["MALE"]
                }
                if (mappedVoice != null) {
                    activeTts.voice = mappedVoice
                }

                val (effectivePitch, effectiveRate) = resolvePitchAndRate(voiceType, voicePitch, voiceRate)
                activeTts.setPitch(effectivePitch.coerceIn(0.60f, 1.45f))
                activeTts.setSpeechRate(effectiveRate.coerceIn(0.80f, 1.45f))
                val id = "scan_${utteranceCounter.incrementAndGet()}"
                val baseSleepVol = if (isSleepingMode) 0.45f else 0.90f
                val effectiveVol = (baseSleepVol * masterVolume * radioVolume).coerceIn(0.0f, 1.0f)
                if (effectiveVol <= 0.01f) return
                val params = Bundle().apply {
                    putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, effectiveVol)
                }
                activeTts.speak(spoken, TextToSpeech.QUEUE_FLUSH, params, id)
            }
        }
    }

    private fun resolvePitchAndRate(voiceType: String, basePitch: Float, baseRate: Float): Pair<Float, Float> {
        return when (voiceType) {
            "FEMALE_MEDIC" -> Pair(1.22f, 1.15f)
            "FEMALE_TRAUMA" -> Pair(1.28f, 1.28f)
            "FIRE_BASS" -> Pair(0.70f, 1.02f)
            "FIRE_URGENT" -> Pair(0.78f, 1.26f)
            "TACTICAL_RAPID" -> Pair(0.92f, 1.34f)
            "PILOT_HELO" -> Pair(0.84f, 1.06f)
            "MALE_SOUTHERN" -> Pair(0.82f, 0.98f)
            "MALE_RAIL" -> Pair(0.74f, 1.04f)
            "BROADCAST_WX" -> Pair(0.88f, 0.95f)
            "MALE_PATROL" -> Pair(0.90f, 1.14f)
            else -> Pair(basePitch, baseRate)
        }
    }

    fun speakCharacterLine(
        rawText: String,
        profile: CharacterVoiceProfile,
        interrupt: Boolean = true,
    ) {
        if (released || _isMuted.value || appPaused || rawText.isBlank()) return
        val spoken = formatCharacterSpeech(rawText)
        if (spoken.isBlank()) return
        val activeTts = tts ?: return
        if (!ttsReady) return

        runCatching {
            val mappedVoice = profile.voiceKeys.firstNotNullOfOrNull { availableVoices[it] }
                ?: availableVoices["MALE"]
            if (mappedVoice != null) {
                activeTts.voice = mappedVoice
            }
            activeTts.setPitch(profile.pitch.coerceIn(0.60f, 1.45f))
            activeTts.setSpeechRate(profile.rate.coerceIn(0.78f, 1.40f))
            val baseVol = if (isSleepingMode) 0.55f else 0.95f
            val voiceGain = maxOf(sfxVolume, 0.35f)
            val effectiveVol = (baseVol * masterVolume * voiceGain).coerceIn(0.0f, 1.0f)
            if (effectiveVol <= 0.01f) return
            val id = "char_${profile.name.lowercase()}_${utteranceCounter.incrementAndGet()}"
            val queueMode = if (interrupt) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            val params = Bundle().apply {
                putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, effectiveVol)
            }
            activeTts.speak(spoken, queueMode, params, id)
        }
    }

    private fun formatCharacterSpeech(raw: String): String {
        return raw
            .replace("\"", "")
            .replace("'", "'")
            .replace(Regex("""\([^)]*[+-]\d+[^)]*\)"""), "")
            .replace(Regex("""\$(\d+)"""), "$1 dollars")
            .replace("DET.", "Detective")
            .replace("OFC.", "Officer")
            .replace("SGT.", "Sergeant")
            .replace("MS.", "Miss")
            .replace("LAPD", "L A P D")
            .replace("E 6TH ST", "East Sixth Street")
            .replace("E 6TH", "East Sixth")
            .replace("6TH ST", "Sixth Street")
            .replace("6th St", "Sixth Street")
            .replace("240 E 6TH", "two forty East Sixth")
            .replace("DTLA", "Downtown L A")
            .replace("J'S", "Jays")
            .replace("•", ", ")
            .replace("—", ", ")
            .replace(Regex("""\s+"""), " ")
            .trim()
    }

    fun stopScannerVoice() {
        invokeScannerSpeaking(false)
        runCatching { tts?.stop() }
    }

    fun playWeatherShift(weather: WeatherType) {
        currentWeather = weather
        val pcm = when (weather) {
            WeatherType.STORM -> stormShiftPcm
            WeatherType.RAIN -> rainShiftPcm
            WeatherType.SMOG -> smogShiftPcm
            WeatherType.SUNNY -> sunnyShiftPcm
            WeatherType.CLEAR -> clearShiftPcm
        }
        val gain = (masterVolume * weatherVolume).coerceIn(0f, 1f)
        enqueuePcmWithGain(pcm, gain, isScannerChannel = false)
    }

    fun release() {
        released = true
        runCatching {
            ambientThread?.interrupt()
            ambientThread = null
            tts?.stop()
            tts?.shutdown()
            tts = null
            while (true) {
                val track = activeTracks.poll() ?: break
                runCatching {
                    if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                        track.stop()
                    }
                    track.release()
                }
            }
            executor.shutdownNow()
        }
    }

    private fun runAmbientLoop() {
        var streamTrack: AudioTrack? = null
        val chunkSamples = SAMPLE_RATE / 10 // 100ms chunks
        val buffer = ShortArray(chunkSamples)

        // Urban, weather & indoor room synthesis state
        var brownNoise = 0.0
        var lowPassRain = 0.0
        var humPhase = 0.0
        var fridgePhase = 0.0

        var carPhase = 0.0
        var carBassPhase = 0.0
        var carHasBass = false
        var carTimerSec = 2.4
        var carDurationSec = 0.0
        var carElapsedSec = 0.0
        var carActive = false
        var carBaseHz = 95.0

        var honkTimerSec = 5.5
        var honkElapsedSec = 0.0
        var honkDurationSec = 0.0
        var honkActive = false
        var honkDouble = true
        var honkFreqA = 415.0
        var honkFreqB = 515.0
        var honkPhaseA = 0.0
        var honkPhaseB = 0.0

        var thunderTimerSec = 7.0
        var thunderElapsedSec = 0.0
        var thunderDurationSec = 0.0
        var thunderActive = false
        var thunderLow = 0.0

        var sirenTimerSec = 14.0
        var sirenElapsedSec = 0.0
        var sirenDurationSec = 0.0
        var sirenActive = false
        var sirenPhase = 0.0

        var trainTimerSec = 11.5
        var trainElapsedSec = 0.0
        var trainDurationSec = 0.0
        var trainActive = false
        var trainRumblePhase = 0.0
        var trainLow = 0.0

        var truckTimerSec = 16.0
        var truckElapsedSec = 0.0
        var truckDurationSec = 0.0
        var truckActive = false
        var truckPhase = 0.0

        var birdTimerSec = 5.0
        var birdElapsedSec = 0.0
        var birdDurationSec = 0.0
        var birdActive = false
        var birdPhase = 0.0
        var birdBaseHz = 2200.0

        var pipeTimerSec = 9.0
        var pipeElapsedSec = 0.0
        var pipeDurationSec = 0.0
        var pipeActive = false
        var pipePhase = 0.0
        var pipeHz = 1280.0

        var chopperTimerSec = 13.0
        var chopperElapsedSec = 0.0
        var chopperDurationSec = 0.0
        var chopperActive = false
        var chopperPhase = 0.0

        // Nextdoor Neighbor Ambience (muffled wall bass, ceiling footsteps, muffled hallway door/voice)
        var neighborBassTimerSec = 4.2
        var neighborBassElapsedSec = 0.0
        var neighborBassDurationSec = 0.0
        var neighborBassActive = false
        var neighborBassPhase = 0.0
        var neighborFootTimerSec = 6.8
        var neighborFootStepIdx = 0
        var neighborFootElapsedSec = 0.0
        var neighborFootActive = false
        var neighborDoorTimerSec = 15.0
        var neighborDoorActive = false
        var neighborDoorElapsedSec = 0.0
        var neighborMurmurTimerSec = 9.5
        var neighborMurmurActive = false
        var neighborMurmurElapsedSec = 0.0
        var neighborMurmurPhase = 0.0
        var neighborArgueTimerSec = 13.5
        var neighborArgueActive = false
        var neighborArgueElapsedSec = 0.0
        var neighborArgueDurationSec = 4.2
        var neighborArguePhaseA = 0.0
        var neighborArguePhaseB = 0.0

        // Varied street vehicles outside window: 0=Sedan, 1=Lowrider, 2=Motorcycle, 3=LA Metro Bus
        var carVariant = 0
        var busBrakePhaseSec = 0.0

        // Live LA Radio Boombox Synth Phase State
        var radioElapsedSec = 0.0
        var radioBassPhase = 0.0
        var radioLeadPhase = 0.0
        var radioKickPhase = 0.0

        var dropTimerSec = 0.15

        // Sleeping Snore Synthesis State
        var snoreCycleSec = 0.0
        var snorePhase = 0.0
        var prevSleepingForSnore = false

        // Gameplay Environment Acoustic State (Sorting Yard, Alley, Metro, Freestyle Stage)
        var beltPhase = 0.0
        var depotAirTimerSec = 5.5
        var depotAirElapsedSec = 0.0
        var depotAirActive = false
        var stageCrowdPhase = 0.0
        var stageBeatElapsedSec = 0.0
        var stageBeatKickPhase = 0.0
        var yardClinkTimerSec = 4.0
        var yardClinkElapsedSec = 0.0
        var yardClinkActive = false
        var yardClinkHz = 1250.0
        var yardClinkPhase = 0.0

        try {
            val minBuf = AudioTrack.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
            ).coerceAtLeast(chunkSamples * 4)

            streamTrack = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setSampleRate(SAMPLE_RATE)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setTransferMode(AudioTrack.MODE_STREAM)
                .setBufferSizeInBytes(minBuf)
                .build()

            if (streamTrack.state != AudioTrack.STATE_INITIALIZED) {
                streamTrack.release()
                return
            }
            streamTrack.play()

            val dt = 1.0 / SAMPLE_RATE.toDouble()
            while (!released && !Thread.currentThread().isInterrupted) {
                if (_isMuted.value || appPaused) {
                    if (streamTrack.playState == AudioTrack.PLAYSTATE_PLAYING) {
                        runCatching {
                            streamTrack.pause()
                            streamTrack.flush()
                        }
                    }
                    Thread.sleep(160)
                    continue
                }
                if (streamTrack.playState != AudioTrack.PLAYSTATE_PLAYING) {
                    runCatching { streamTrack.play() }
                }

                val weather = currentWeather
                val mixProfile = com.example.simulation.AmbienceEngine.computeAmbienceMix(currentDayProgress, weather)
                val envMode = gameplayEnvironment
                val sleepingNow = isSleepingMode && envMode == GameplaySoundEnvironment.APARTMENT
                val sleepDamp = if (sleepingNow) 0.42 else 1.0
                if (sleepingNow && !prevSleepingForSnore) {
                    snoreCycleSec = 0.0
                }
                prevSleepingForSnore = sleepingNow

                for (i in 0 until chunkSamples) {
                    val white = Random.nextDouble() * 2.0 - 1.0
                    brownNoise = (brownNoise + 0.035 * white) / 1.035
                    lowPassRain = lowPassRain * 0.72 + white * 0.28

                    var mix = 0.0
                    var weatherMix = 0.0

                    // 1. Indoor Fridge / Outdoor Gameplay Environment Base Bed + LA Traffic & Street Bustle
                    if (envMode == GameplaySoundEnvironment.APARTMENT) {
                        fridgePhase += 60.0 * dt
                        val fridgeHum = (sin(fridgePhase * 2.0 * PI) * 0.65 + sin(fridgePhase * 4.0 * PI) * 0.25) * 0.008
                        val distantTraffic = (brownNoise * 0.5 + lowPassRain * 0.5) * 0.015 * mixProfile.trafficIntensity.toDouble()
                        val streetBustle = sin(i * 0.005) * 0.006 * mixProfile.streetBustleIntensity.toDouble()
                        mix += fridgeHum + distantTraffic + streetBustle
                    } else {
                        // Distinct active gameplay environment bed
                        when (envMode) {
                            GameplaySoundEnvironment.TRASH_SORT_DEPOT -> {
                                // 6th St Sorting Depot: conveyor roller hum + pneumatic hisses + scrap clinks
                                beltPhase += 52.0 * dt
                                stageBeatElapsedSec += dt
                                val rollerCycle = stageBeatElapsedSec % 0.38
                                val rollerTick = if (rollerCycle < 0.04) sin(rollerCycle * 220.0) * 0.014 else 0.0
                                mix += sin(beltPhase * 2.0 * PI) * 0.016 + brownNoise * 0.034 + rollerTick

                                depotAirTimerSec -= dt
                                if (!depotAirActive && depotAirTimerSec <= 0.0) {
                                    depotAirActive = true
                                    depotAirElapsedSec = 0.0
                                    depotAirTimerSec = 5.5 + Random.nextDouble() * 4.5
                                }
                                if (depotAirActive) {
                                    depotAirElapsedSec += dt
                                    if (depotAirElapsedSec > 0.42) {
                                        depotAirActive = false
                                    } else {
                                        val envAir = exp(-6.0 * depotAirElapsedSec)
                                        mix += lowPassRain * 0.052 * envAir
                                    }
                                }
                            }
                            GameplaySoundEnvironment.STREET_HUSTLE,
                            GameplaySoundEnvironment.BACK_ALLEY_DICE -> {
                                // Open-air DTLA night alley wind + neon transformer buzz
                                beltPhase += 120.0 * dt
                                val gustEnv = 0.55 + 0.45 * sin(stageBeatElapsedSec * 0.55)
                                stageBeatElapsedSec += dt
                                mix += lowPassRain * 0.030 * gustEnv + brownNoise * 0.038 + sin(beltPhase * 2.0 * PI) * 0.007
                            }
                            GameplaySoundEnvironment.SCAVENGER_YARD -> {
                                // Industrial yard wind + corrugated metal rattle
                                stageBeatElapsedSec += dt
                                val windEnv = 0.5 + 0.5 * sin(stageBeatElapsedSec * 0.72)
                                mix += brownNoise * 0.046 * windEnv + lowPassRain * 0.026 * windEnv
                            }
                            GameplaySoundEnvironment.METRO_PLATFORM -> {
                                // Underground station tunnel air rush + ballast hum
                                beltPhase += 60.0 * dt
                                mix += sin(beltPhase * 2.0 * PI) * 0.015 + brownNoise * 0.048
                            }
                            GameplaySoundEnvironment.FREESTYLE_STAGE -> {
                                // Street-corner crowd chatter + subtle boom-bap beat pulse
                                stageBeatElapsedSec += dt
                                stageCrowdPhase += 140.0 * dt
                                val crowdSwell = 0.65 + 0.35 * sin(stageBeatElapsedSec * 0.9)
                                mix += lowPassRain * 0.032 * crowdSwell + brownNoise * 0.026
                                val beatCycle = stageBeatElapsedSec % 0.52
                                if (!streamerSafeAudio && beatCycle < 0.14) {
                                    val kHz = 88.0 - 42.0 * (beatCycle / 0.14)
                                    stageBeatKickPhase += kHz * dt
                                    mix += sin(stageBeatKickPhase * 2.0 * PI) * 0.032 * exp(-10.0 * beatCycle)
                                }
                            }
                            GameplaySoundEnvironment.LA_POUBELLE_PATIO -> {
                                // Outdoor 5907 Franklin Ave sidewalk patio: warm breeze, muffled diner murmur, faint glass clink
                                stageBeatElapsedSec += dt
                                stageCrowdPhase += 195.0 * dt
                                val patioMurmur = 0.6 + 0.4 * sin(stageBeatElapsedSec * 0.65)
                                mix += lowPassRain * 0.024 * patioMurmur + brownNoise * 0.028 * mixProfile.trafficIntensity.toDouble()
                                val clinkSlot = stageBeatElapsedSec % 4.8
                                if (clinkSlot < 0.14) {
                                    val cEnv = exp(-22.0 * clinkSlot)
                                    mix += sin(stageCrowdPhase * 12.0 * PI) * 0.015 * cEnv
                                }
                            }
                            GameplaySoundEnvironment.APARTMENT -> Unit
                        }

                        // Periodic scrapyard/alley metallic bottle & tin clink in outdoor zones
                        if (envMode == GameplaySoundEnvironment.TRASH_SORT_DEPOT ||
                            envMode == GameplaySoundEnvironment.SCAVENGER_YARD ||
                            envMode == GameplaySoundEnvironment.BACK_ALLEY_DICE ||
                            envMode == GameplaySoundEnvironment.LA_POUBELLE_PATIO
                        ) {
                            yardClinkTimerSec -= dt
                            if (!yardClinkActive && yardClinkTimerSec <= 0.0) {
                                yardClinkActive = true
                                yardClinkElapsedSec = 0.0
                                yardClinkHz = 920.0 + Random.nextDouble() * 880.0
                                yardClinkTimerSec = 4.2 + Random.nextDouble() * 6.5
                            }
                            if (yardClinkActive) {
                                yardClinkElapsedSec += dt
                                if (yardClinkElapsedSec > 0.24) {
                                    yardClinkActive = false
                                } else {
                                    yardClinkPhase += yardClinkHz * dt
                                    val envClink = exp(-15.0 * yardClinkElapsedSec)
                                    mix += (sin(yardClinkPhase * 2.0 * PI) + sin(yardClinkPhase * 3.1 * PI) * 0.4) * 0.019 * envClink
                                }
                            }
                        }
                    }

                    when (weather) {
                        WeatherType.RAIN -> {
                            weatherMix += lowPassRain * 0.068 + brownNoise * 0.045
                            dropTimerSec -= dt
                            if (dropTimerSec <= 0.0) {
                                dropTimerSec = 0.05 + Random.nextDouble() * 0.14
                                weatherMix += (Random.nextDouble() * 2.0 - 1.0) * 0.052
                            }
                        }
                        WeatherType.STORM -> {
                            weatherMix += lowPassRain * 0.102 + brownNoise * 0.078
                            dropTimerSec -= dt
                            if (dropTimerSec <= 0.0) {
                                dropTimerSec = 0.03 + Random.nextDouble() * 0.09
                                weatherMix += (Random.nextDouble() * 2.0 - 1.0) * 0.068
                            }
                            thunderTimerSec -= dt
                            if (!thunderActive && thunderTimerSec <= 0.0) {
                                thunderActive = true
                                thunderElapsedSec = 0.0
                                thunderDurationSec = 2.6 + Random.nextDouble() * 1.6
                                thunderTimerSec = 9.0 + Random.nextDouble() * 8.5
                            }
                            if (thunderActive) {
                                thunderElapsedSec += dt
                                if (thunderElapsedSec >= thunderDurationSec) {
                                    thunderActive = false
                                } else {
                                    val p = thunderElapsedSec / thunderDurationSec
                                    val env = sin(p * PI) * exp(-1.6 * p)
                                    thunderLow = thunderLow * 0.94 + white * 0.06
                                    weatherMix += thunderLow * 0.52 * env
                                }
                            }
                        }
                        WeatherType.SMOG -> {
                            humPhase += 58.0 * dt
                            val fanHum = sin(humPhase * 2.0 * PI) * 0.017
                            weatherMix += brownNoise * 0.048 + fanHum
                        }
                        WeatherType.SUNNY -> {
                            humPhase += 48.0 * dt
                            weatherMix += brownNoise * 0.024 + lowPassRain * 0.014 + sin(humPhase * 2.0 * PI) * 0.007
                        }
                        WeatherType.CLEAR -> {
                            humPhase += 52.0 * dt
                            weatherMix += brownNoise * 0.026 + sin(humPhase * 2.0 * PI) * 0.009
                        }
                    }

                    // 2. Varied Vehicles Driving Outside Window (Sedan, Lowrider, Revving Motorcycle, LA Metro Bus + Air Brakes)
                    carTimerSec -= dt
                    if (!carActive && carTimerSec <= 0.0) {
                        carActive = true
                        carElapsedSec = 0.0
                        carVariant = Random.nextInt(4)
                        carDurationSec = when (carVariant) {
                            2 -> 1.7 + Random.nextDouble() * 0.9 // quick motorcycle pass
                            3 -> 3.6 + Random.nextDouble() * 1.4 // heavy LA Metro diesel bus
                            else -> 2.1 + Random.nextDouble() * 1.3
                        }
                        carBaseHz = when (carVariant) {
                            1 -> 64.0 + Random.nextDouble() * 18.0 // deep lowrider V8
                            2 -> 145.0 + Random.nextDouble() * 55.0 // motorcycle high rev
                            3 -> 52.0 + Random.nextDouble() * 14.0 // heavy bus diesel
                            else -> 82.0 + Random.nextDouble() * 34.0
                        }
                        carHasBass = (carVariant == 1) || (Random.nextDouble() < 0.35)
                        carTimerSec = 4.2 + Random.nextDouble() * 5.8
                    }
                    if (carActive) {
                        carElapsedSec += dt
                        if (carElapsedSec >= carDurationSec) {
                            carActive = false
                        } else {
                            val p = carElapsedSec / carDurationSec
                            val env = sin(p * PI)
                            val dopplerFactor = when (carVariant) {
                                2 -> 1.38 - 0.58 * p
                                3 -> 1.12 - 0.28 * p
                                else -> 1.24 - 0.46 * p
                            }
                            val freq = carBaseHz * dopplerFactor
                            carPhase += freq * dt
                            val engine = when (carVariant) {
                                2 -> sin(carPhase * 2.0 * PI) * 0.45 + sin(carPhase * 6.0 * PI) * 0.35 + lowPassRain * 0.25
                                3 -> sin(carPhase * 2.0 * PI) * 0.60 + brownNoise * 0.65 + lowPassRain * 0.30
                                else -> sin(carPhase * 2.0 * PI) * 0.50 + sin(carPhase * 4.0 * PI) * 0.25 + lowPassRain * 0.40
                            }
                            val ampScale = if (carVariant == 3) 0.082 else 0.068
                            mix += engine * ampScale * env * env
                            // Bus air brake hiss near curb stop
                            if (carVariant == 3 && p in 0.70..0.86) {
                                busBrakePhaseSec += dt
                                mix += lowPassRain * 0.055 * env
                            }
                            if (carHasBass && !streamerSafeAudio) {
                                carBassPhase += 52.0 * dt
                                val beatGate = if ((carElapsedSec % 0.46) < 0.14) 1.0 else 0.15
                                mix += sin(carBassPhase * 2.0 * PI) * 0.026 * env * env * beatGate
                            }
                        }
                    }

                    // 3. Distant Car Honks
                    honkTimerSec -= dt
                    if (!honkActive && honkTimerSec <= 0.0) {
                        honkActive = true
                        honkElapsedSec = 0.0
                        honkDouble = Random.nextBoolean()
                        honkDurationSec = if (honkDouble) 0.52 else 0.34
                        honkFreqA = 390.0 + Random.nextDouble() * 60.0
                        honkFreqB = honkFreqA * 1.24
                        honkTimerSec = 8.5 + Random.nextDouble() * 11.5
                    }
                    if (honkActive) {
                        honkElapsedSec += dt
                        if (honkElapsedSec >= honkDurationSec) {
                            honkActive = false
                        } else {
                            val gate = if (honkDouble) {
                                when {
                                    honkElapsedSec < 0.14 -> 1.0
                                    honkElapsedSec < 0.23 -> 0.0
                                    honkElapsedSec < 0.46 -> 1.0
                                    else -> 0.0
                                }
                            } else {
                                if (honkElapsedSec < 0.28) 1.0 else 0.0
                            }
                            if (gate > 0.0) {
                                honkPhaseA += honkFreqA * dt
                                honkPhaseB += honkFreqB * dt
                                val hornWave = (sin(honkPhaseA * 2.0 * PI) + sin(honkPhaseB * 2.0 * PI)) * 0.5 +
                                    sin(honkPhaseA * 4.0 * PI) * 0.18
                                mix += hornWave * 0.038 * gate
                            }
                        }
                    }

                    // 4. Elevated / Subway Train Pass-by Rumble & Rail Clack
                    trainTimerSec -= dt
                    if (!trainActive && trainTimerSec <= 0.0) {
                        trainActive = true
                        trainElapsedSec = 0.0
                        trainDurationSec = 4.6 + Random.nextDouble() * 2.4
                        trainTimerSec = 21.0 + Random.nextDouble() * 14.0
                    }
                    if (trainActive) {
                        trainElapsedSec += dt
                        if (trainElapsedSec >= trainDurationSec) {
                            trainActive = false
                        } else {
                            val p = trainElapsedSec / trainDurationSec
                            val env = sin(p * PI)
                            trainRumblePhase += 44.0 * dt
                            trainLow = trainLow * 0.90 + white * 0.10
                            val clackCycle = trainElapsedSec % 0.65
                            val clackBoost = if (clackCycle < 0.07 || (clackCycle in 0.16..0.22)) 1.45 else 1.0
                            val rumble = sin(trainRumblePhase * 2.0 * PI) * 0.45 +
                                sin(trainRumblePhase * 3.1 * PI) * 0.25 +
                                trainLow * 0.95
                            mix += rumble * 0.042 * env * clackBoost
                        }
                    }

                    // 5. Distant Delivery Truck Backing-Up Beeper
                    if (weather != WeatherType.STORM) {
                        truckTimerSec -= dt
                        if (!truckActive && truckTimerSec <= 0.0) {
                            truckActive = true
                            truckElapsedSec = 0.0
                            truckDurationSec = 2.6 + Random.nextDouble() * 1.2
                            truckTimerSec = 24.0 + Random.nextDouble() * 16.0
                        }
                        if (truckActive) {
                            truckElapsedSec += dt
                            if (truckElapsedSec >= truckDurationSec) {
                                truckActive = false
                            } else {
                                val p = truckElapsedSec / truckDurationSec
                                val env = sin(p * PI)
                                val cycle = truckElapsedSec % 0.44
                                if (cycle < 0.17) {
                                    truckPhase += 1040.0 * dt
                                    mix += sin(truckPhase * 2.0 * PI) * 0.012 * env
                                }
                            }
                        }
                    }

                    // 6. Urban Rooftop Pigeons / Daytime Birds (Sunny / Clear)
                    if (weather == WeatherType.SUNNY || weather == WeatherType.CLEAR) {
                        birdTimerSec -= dt
                        if (!birdActive && birdTimerSec <= 0.0) {
                            birdActive = true
                            birdElapsedSec = 0.0
                            birdDurationSec = 0.45 + Random.nextDouble() * 0.40
                            birdBaseHz = 1950.0 + Random.nextDouble() * 650.0
                            birdTimerSec = if (weather == WeatherType.SUNNY) {
                                8.0 + Random.nextDouble() * 9.0
                            } else {
                                15.0 + Random.nextDouble() * 14.0
                            }
                        }
                        if (birdActive) {
                            birdElapsedSec += dt
                            if (birdElapsedSec >= birdDurationSec) {
                                birdActive = false
                            } else {
                                val sub = birdElapsedSec % 0.22
                                if (sub < 0.11) {
                                    val sp = sub / 0.11
                                    val chirpHz = birdBaseHz + sin(sp * PI) * 420.0
                                    birdPhase += chirpHz * dt
                                    val chirpEnv = sin(sp * PI)
                                    mix += sin(birdPhase * 2.0 * PI) * 0.013 * chirpEnv
                                }
                            }
                        }
                    }

                    // 7. Indoor Apartment Steam Radiator Clink
                    pipeTimerSec -= dt
                    if (!pipeActive && pipeTimerSec <= 0.0) {
                        pipeActive = true
                        pipeElapsedSec = 0.0
                        pipeDurationSec = 0.22
                        pipeHz = 1120.0 + Random.nextDouble() * 420.0
                        pipeTimerSec = 17.0 + Random.nextDouble() * 16.0
                    }
                    if (pipeActive) {
                        pipeElapsedSec += dt
                        if (pipeElapsedSec >= pipeDurationSec) {
                            pipeActive = false
                        } else {
                            pipePhase += pipeHz * dt
                            val pingEnv = exp(-16.0 * pipeElapsedSec)
                            mix += (sin(pipePhase * 2.0 * PI) + sin(pipePhase * 4.7 * PI) * 0.35) * 0.022 * pingEnv
                        }
                    }

                    // 8. Distant City Patrol Siren + Active Raid Outside Curb Presence (scaled by AmbienceEngine time-of-day)
                    sirenTimerSec -= dt
                    if (!sirenActive && sirenTimerSec <= 0.0) {
                        sirenActive = true
                        sirenElapsedSec = 0.0
                        if (isRaidActive) {
                            sirenDurationSec = 3.2 + Random.nextDouble() * 1.8
                            sirenTimerSec = 0.6 + Random.nextDouble() * 1.4
                        } else {
                            sirenDurationSec = 2.8 + Random.nextDouble() * 1.4
                            sirenTimerSec = (19.0 + Random.nextDouble() * 15.0) / mixProfile.sirenFrequencyMultiplier.toDouble()
                        }
                    }
                    if (sirenActive) {
                        sirenElapsedSec += dt
                        if (sirenElapsedSec >= sirenDurationSec) {
                            sirenActive = false
                        } else {
                            val p = sirenElapsedSec / sirenDurationSec
                            val env = sin(p * PI)
                            val wailHz = if (isRaidActive) {
                                // Fast hi-lo patrol yelp & wail sweeping past apartment windows
                                val yelp = if ((sirenElapsedSec % 0.72) < 0.36) 760.0 else 1010.0
                                yelp + 115.0 * sin(sirenElapsedSec * 5.2)
                            } else {
                                680.0 + 230.0 * sin(sirenElapsedSec * 2.2)
                            }
                            sirenPhase += wailHz * dt
                            val sirenGain = if (isRaidActive) 0.028 else (0.012 * mixProfile.sirenFrequencyMultiplier.toDouble())
                            mix += sin(sirenPhase * 2.0 * PI) * sirenGain * env
                        }
                    }

                    // 9. Overhead Police Helicopter Rotor Thump & Distant Jet Pass
                    chopperTimerSec -= dt
                    if (!chopperActive && chopperTimerSec <= 0.0) {
                        chopperActive = true
                        chopperElapsedSec = 0.0
                        chopperDurationSec = 4.2 + Random.nextDouble() * 2.2
                        chopperTimerSec = 19.0 + Random.nextDouble() * 14.0
                    }
                    if (chopperActive) {
                        chopperElapsedSec += dt
                        if (chopperElapsedSec >= chopperDurationSec) {
                            chopperActive = false
                        } else {
                            val p = chopperElapsedSec / chopperDurationSec
                            val env = sin(p * PI)
                            chopperPhase += 11.5 * dt
                            val thump = if ((chopperPhase % 1.0) < 0.35) 1.0 else 0.15
                            mix += (brownNoise * 0.65 + sin(chopperPhase * 4.0 * PI) * 0.35) * 0.026 * env * thump
                        }
                    }

                    // 10. Nextdoor Neighbor Apartment Ambience (only when inside the apartment)
                    if (envMode == GameplaySoundEnvironment.APARTMENT && !streamerSafeAudio) {
                        neighborBassTimerSec -= dt
                        if (!neighborBassActive && neighborBassTimerSec <= 0.0) {
                            neighborBassActive = true
                            neighborBassElapsedSec = 0.0
                            neighborBassDurationSec = 4.0 + Random.nextDouble() * 3.5
                            neighborBassTimerSec = 9.0 + Random.nextDouble() * 11.0
                        }
                        if (neighborBassActive) {
                            neighborBassElapsedSec += dt
                            if (neighborBassElapsedSec >= neighborBassDurationSec) {
                                neighborBassActive = false
                            } else {
                                val p = neighborBassElapsedSec / neighborBassDurationSec
                                val env = sin(p * PI)
                                neighborBassPhase += 58.0 * dt
                                val pulse = if ((neighborBassElapsedSec % 0.52) < 0.18) 1.0 else 0.16
                                mix += sin(neighborBassPhase * 2.0 * PI) * 0.022 * env * pulse
                            }
                        }
                    }

                    if (envMode == GameplaySoundEnvironment.APARTMENT) {
                        neighborFootTimerSec -= dt
                        if (!neighborFootActive && neighborFootTimerSec <= 0.0) {
                        neighborFootActive = true
                        neighborFootElapsedSec = 0.0
                        neighborFootStepIdx = 0
                        neighborFootTimerSec = 8.0 + Random.nextDouble() * 10.0
                    }
                    if (neighborFootActive) {
                        neighborFootElapsedSec += dt
                        val stepSlot = neighborFootElapsedSec % 0.42
                        if (neighborFootElapsedSec > 2.1) {
                            neighborFootActive = false
                        } else if (stepSlot < 0.085) {
                            val thudEnv = exp(-28.0 * stepSlot)
                            mix += (brownNoise * 0.7 + sin(stepSlot * 240.0) * 0.3) * 0.040 * thudEnv
                        }
                    }

                    neighborDoorTimerSec -= dt
                    if (!neighborDoorActive && neighborDoorTimerSec <= 0.0) {
                        neighborDoorActive = true
                        neighborDoorElapsedSec = 0.0
                        neighborDoorTimerSec = 17.0 + Random.nextDouble() * 16.0
                    }
                    if (neighborDoorActive) {
                        neighborDoorElapsedSec += dt
                        if (neighborDoorElapsedSec > 0.25) {
                            neighborDoorActive = false
                        } else {
                            val env = exp(-18.0 * neighborDoorElapsedSec)
                            mix += (brownNoise * 0.8 + sin(neighborDoorElapsedSec * 170.0) * 0.2) * 0.048 * env
                        }
                    }

                    neighborMurmurTimerSec -= dt
                    if (!neighborMurmurActive && neighborMurmurTimerSec <= 0.0) {
                        neighborMurmurActive = true
                        neighborMurmurElapsedSec = 0.0
                        neighborMurmurTimerSec = 11.0 + Random.nextDouble() * 12.0
                    }
                    if (neighborMurmurActive) {
                        neighborMurmurElapsedSec += dt
                        if (neighborMurmurElapsedSec > 1.8) {
                            neighborMurmurActive = false
                        } else {
                            val syllableGate = if ((neighborMurmurElapsedSec % 0.26) < 0.15) 1.0 else 0.12
                            val voiceHz = 145.0 + sin(neighborMurmurElapsedSec * 5.2) * 26.0
                            neighborMurmurPhase += voiceHz * dt
                            val murmur = sin(neighborMurmurPhase * 2.0 * PI) * 0.55 +
                                sin(neighborMurmurPhase * 4.0 * PI) * 0.25
                            mix += murmur * 0.015 * syllableGate * sin((neighborMurmurElapsedSec / 1.8) * PI)
                        }
                    }

                    // Dual-voice muffled neighbors arguing through apartment drywall + occasional wall thump
                    neighborArgueTimerSec -= dt
                    if (!neighborArgueActive && neighborArgueTimerSec <= 0.0) {
                        neighborArgueActive = true
                        neighborArgueElapsedSec = 0.0
                        neighborArgueDurationSec = 3.2 + Random.nextDouble() * 2.2
                        neighborArgueTimerSec = 16.0 + Random.nextDouble() * 14.0
                    }
                    if (neighborArgueActive) {
                        neighborArgueElapsedSec += dt
                        if (neighborArgueElapsedSec >= neighborArgueDurationSec) {
                            neighborArgueActive = false
                        } else {
                            val p = neighborArgueElapsedSec / neighborArgueDurationSec
                            val fadeEnv = sin(p * PI)
                            val turnPhase = neighborArgueElapsedSec % 1.45
                            val speakerATalks = turnPhase < 0.65
                            val speakerBTalks = turnPhase in 0.60..1.35
                            val cadenceA = if ((neighborArgueElapsedSec % 0.19) < 0.12) 1.0 else 0.14
                            val cadenceB = if (((neighborArgueElapsedSec + 0.07) % 0.16) < 0.10) 1.0 else 0.15
                            if (speakerATalks) {
                                val pitchA = 132.0 + 34.0 * sin(neighborArgueElapsedSec * 8.4)
                                neighborArguePhaseA += pitchA * dt
                                val voiceA = sin(neighborArguePhaseA * 2.0 * PI) * 0.62 +
                                    sin(neighborArguePhaseA * 4.0 * PI) * 0.28
                                mix += voiceA * 0.019 * cadenceA * fadeEnv
                            }
                            if (speakerBTalks) {
                                val pitchB = 228.0 + 46.0 * sin(neighborArgueElapsedSec * 10.6 + 1.1)
                                neighborArguePhaseB += pitchB * dt
                                val voiceB = sin(neighborArguePhaseB * 2.0 * PI) * 0.56 +
                                    sin(neighborArguePhaseB * 3.0 * PI) * 0.24
                                mix += voiceB * 0.017 * cadenceB * fadeEnv
                            }
                            // Heated drywall thud at argument peak
                            val thumpSlot = neighborArgueElapsedSec % 1.45
                            if (thumpSlot in 0.58..0.70) {
                                val thumpDecay = exp(-26.0 * (thumpSlot - 0.58))
                                mix += (brownNoise * 0.72 + sin(thumpSlot * 160.0) * 0.28) * 0.032 * thumpDecay * fadeEnv
                            }
                        }
                    }
                    }

                    // 11. Live LA Radio Boombox Station Audio Mix (Now Playing Media)
                    val station = boomboxStation
                    val playRadio = boomboxPlaying &&
                        (!streamerSafeAudio || station == LaRadioStation.KNX_971)
                    var radioSample = 0.0
                    if (playRadio) {
                        radioElapsedSec += dt
                        val stepDurSec = 60.0 / (station.bpm.toDouble() * 2.0)
                        val stepIndex = (radioElapsedSec / stepDurSec).toInt()
                        val stepFrac = (radioElapsedSec % stepDurSec) / stepDurSec
                        val bassHz = station.bassNotesHz[stepIndex % station.bassNotesHz.size].toDouble()
                        val leadHz = station.leadNotesHz[stepIndex % station.leadNotesHz.size].toDouble()
                        if (bassHz > 1.0) {
                            radioBassPhase += bassHz * dt
                            val bassEnv = exp(-3.5 * stepFrac)
                            radioSample += (sin(radioBassPhase * 2.0 * PI) * 0.72 + sin(radioBassPhase * 4.0 * PI) * 0.18) * 0.095 * bassEnv
                        }
                        if (leadHz > 1.0) {
                            radioLeadPhase += leadHz * dt
                            val leadEnv = sin(stepFrac * PI) * exp(-2.2 * stepFrac)
                            val wave = if (station == LaRadioStation.KDAY_935) {
                                sin(radioLeadPhase * 2.0 * PI)
                            } else {
                                val frac = radioLeadPhase - radioLeadPhase.toLong()
                                1.0 - 4.0 * kotlin.math.abs(frac - 0.5)
                            }
                            radioSample += wave * 0.046 * leadEnv
                        }
                        // Punchy boombox kick on even 8th notes & hi-hat on odd 8th notes
                        if (station != LaRadioStation.KNX_971) {
                            if (stepIndex % 2 == 0 && stepFrac < 0.45) {
                                val kickHz = 95.0 - 50.0 * (stepFrac / 0.45)
                                radioKickPhase += kickHz * dt
                                radioSample += sin(radioKickPhase * 2.0 * PI) * 0.065 * exp(-8.0 * stepFrac)
                            } else if (stepIndex % 2 == 1 && stepFrac < 0.22) {
                                radioSample += lowPassRain * 0.032 * exp(-16.0 * stepFrac)
                            }
                        }
                    }

                    // 12. Krappy Sleeping Snore Synthesis (inhale flutter + breathy sigh exhale)
                    var snoreSample = 0.0
                    if (sleepingNow) {
                        snoreCycleSec = (snoreCycleSec + dt) % 3.4
                        if (snoreCycleSec < 1.35) {
                            val p = snoreCycleSec / 1.35
                            val env = sin(p * PI).coerceAtLeast(0.0).pow(0.78)
                            val flutter = 0.62 + 0.38 * sin(2.0 * PI * 24.5 * snoreCycleSec)
                            val snoreHz = 86.0 - 9.0 * p
                            snorePhase += snoreHz * dt
                            val buzz = sin(snorePhase * 2.0 * PI) * 0.56 +
                                sin(snorePhase * 4.0 * PI) * 0.28 +
                                sin(snorePhase * 6.0 * PI) * 0.14 +
                                lowPassRain * 0.34
                            snoreSample = buzz * 0.068 * env * flutter
                        } else if (snoreCycleSec in 1.75..2.85) {
                            val p = (snoreCycleSec - 1.75) / 1.10
                            val env = sin(p * PI)
                            snorePhase += 72.0 * dt
                            val sigh = lowPassRain * 0.68 + brownNoise * 0.32 + sin(snorePhase * 2.0 * PI) * 0.18
                            snoreSample = sigh * 0.030 * env
                        }
                    }

                    val sfxVolScale = (masterVolume * sfxVolume).toDouble().coerceIn(0.0, 1.0)
                    val weatherVolScale = (masterVolume * weatherVolume).toDouble().coerceIn(0.0, 1.0)
                    val radioVolScale = (masterVolume * radioVolume).toDouble().coerceIn(0.0, 1.0)
                    val totalSample = mix * sleepDamp * sfxVolScale +
                        weatherMix * sleepDamp * weatherVolScale +
                        radioSample * sleepDamp * radioVolScale +
                        snoreSample * sfxVolScale
                    val scaled = (totalSample * Short.MAX_VALUE)
                        .toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    buffer[i] = scaled.toShort()
                }

                streamTrack.write(buffer, 0, buffer.size)
            }
        } catch (_: InterruptedException) {
            // Normal exit on release
        } catch (_: Throwable) {
            // Ignore audio hardware init errors on headless/test devices
        } finally {
            runCatching {
                if (streamTrack?.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    streamTrack.stop()
                }
                streamTrack?.release()
            }
        }
    }

    private fun formatDispatchForSpeech(raw: String): String {
        return raw
            .replace(Regex("""^\[CH-\d+\]\s*"""), "")
            .replace("DISPATCH:", "Dispatch.")
            .replace("LAPD MORALES:", "L A P D Central Dispatch Morales.")
            .replace("DET. ALUOTTO:", "Detective Aluotto, L A P D.")
            .replace("DET. ALUOTTO", "Detective Aluotto")
            .replace("SWAT VASQUEZ:", "Metro SWAT Tactical Vasquez.")
            .replace("AIR-10 LAPD:", "L A P D Air Ten.")
            .replace("LAFD COLE:", "L A F D Metro Dispatch Cole.")
            .replace("BATT-1 REYES:", "Battalion One Reyes.")
            .replace("MEDCOM NORA:", "L A F D Med Com Nora.")
            .replace("TRAUMA DIAZ:", "Trauma Center Diaz.")
            .replace("LADOT OPS:", "L A D O T Traffic Operations.")
            .replace("NWS & TWR LEE:", "National Weather Service and Tower Lee.")
            .replace("NWS LOS ANG:", "National Weather Service Los Angeles.")
            .replace("NWS DTLA WX:", "National Weather Service Downtown L A Weather.")
            .replace("BUR/HWD TWR:", "Burbank and Hollywood Air Tower.")
            .replace("LA CITY EOC:", "L A City E O C.")
            .replace("CENTRAL EOC:", "Central L A E O C.")
            .replace("LAC-USC ER:", "L A C U S C Medical Center E R.")
            .replace("GOOD SAM ER:", "Good Samaritan E R.")
            .replace("CEDARS TRMA:", "Cedars Sinai Trauma Center.")
            .replace("E 6TH ST BEAT:", "East Sixth Street Beat.")
            .replace("6TH ST CURB:", "Sixth Street Curb.")
            .replace("6TH VIADUCT:", "Sixth Street Viaduct.")
            .replace("SWAT BREACH:", "SWAT Breach Team.")
            .replace("SKID ROW FTC:", "Skid Row Foot Patrol.")
            .replace("SKID ROW PW:", "Skid Row Public Works.")
            .replace("ALAMEDA CORR:", "Alameda Corridor.")
            .replace("ALAMEDA K9:", "Alameda K Nine Unit.")
            .replace("ARTS DIST PD:", "Arts District P D.")
            .replace("PERSHING SQ:", "Pershing Square Patrol.")
            .replace("BATT CHIEF 1:", "Battalion Chief One.")
            .replace("USAR 88 DTLA:", "U S A R Eighty Eight Downtown L A.")
            .replace("DTLA CODE 3:", "Downtown L A Code Three.")
            .replace("LAPD HLYWD-1:", "L A P D Hollywood One.")
            .replace("HLYWD & VINE:", "Hollywood and Vine.")
            .replace("SUNSET STRIP:", "Sunset Strip Patrol.")
            .replace("HLYWD K9-4:", "Hollywood K Nine Four.")
            .replace("BOWL PERIMTR:", "Hollywood Bowl Perimeter.")
            .replace("LAFD STA-27:", "L A F D Station Twenty Seven.")
            .replace("ENGINE 82 HW:", "Engine Eighty Two Hollywood.")
            .replace("RUNYON BRUSH:", "Runyon Canyon Brush Patrol.")
            .replace("RA-27 CAHUGA:", "Rescue Ambulance Twenty Seven Cahuenga.")
            .replace("RA-82 SUNSET:", "Rescue Ambulance Eighty Two Sunset.")
            .replace("HLYWD B-LINE:", "Hollywood Metro B Line.")
            .replace("CHP 101 HLYW:", "C H P One Oh One Hollywood.")
            .replace("LASD CTRL LA:", "L A Sheriff Central.")
            .replace("SKID RW", "Skid Row")
            .replace("HLYWD", "Hollywood")
            .replace("HLYW", "Hollywood")
            .replace("CAHUGA", "Cahuenga")
            .replace("DTLA", "Downtown L A")
            .replace("LAFD", "L A F D")
            .replace("LAPD", "L A P D")
            .replace("LADWP", "L A D W P")
            .replace("LADOT", "L A D O T")
            .replace("CHP", "C H P")
            .replace("USAR", "U S A R")
            .replace("RA-809", "Rescue Ambulance eight oh nine")
            .replace("RA-27", "Rescue Ambulance twenty seven")
            .replace("RA-82", "Rescue Ambulance eighty two")
            .replace("RA-9", "Rescue Ambulance nine")
            .replace("DOOR SMASH", "Door Smash")
            .replace("911 CALL:", "Nine one one call.")
            .replace("WARN:", "Warning.")
            .replace("LOCKED:", "Locked on.")
            .replace("10-4", "ten four")
            .replace("10-75", "ten seventy five")
            .replace("10-89", "ten eighty nine")
            .replace("ALS", "A L S")
            .replace("BLS", "B L S")
            .replace("MVA", "M V A")
            .replace("ETA", "E T A")
            .replace("FLIR", "fleer")
            .replace("BOLO", "bow low")
            .replace("I-10 / 110", "Eye ten and Harbor one ten")
            .replace("I-10/110", "Eye ten and Harbor one ten")
            .replace("I-10", "Eye ten")
            .replace("I-110", "Eye one ten")
            .replace("US-101", "U S one oh one")
            .replace("6th St", "Sixth Street")
            .replace("240 E 6th St", "two forty East Sixth Street")
            .replace("240 E 6th", "two forty East Sixth")
            .replace(Regex("""(\d+)s\b"""), "$1 seconds")
            .replace("MHz", "megahertz")
            .replace("•", ", ")
            .replace("—", ", ")
            .trim()
    }

    private fun enqueuePlay(samples: ShortArray, isScannerChannel: Boolean = false) {
        if (released || _isMuted.value || samples.isEmpty()) return
        if (appPaused && !(backgroundScannerActive && isScannerChannel)) return
        val gain = (masterVolume * if (isScannerChannel) radioVolume else sfxVolume).coerceIn(0f, 1f)
        if (gain <= 0.01f) return
        runCatching {
            executor.execute {
                if (released || _isMuted.value) return@execute
                if (appPaused && !(backgroundScannerActive && isScannerChannel)) return@execute
                playBufferBlocking(samples, gain)
            }
        }
    }

    private fun playBufferBlocking(samples: ShortArray, gain: Float = 1.0f) {
        cleanupFinishedTracks()
        runCatching {
            val byteSize = samples.size * 2
            val attributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val format = AudioFormat.Builder()
                .setSampleRate(SAMPLE_RATE)
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build()

            val track = AudioTrack.Builder()
                .setAudioAttributes(attributes)
                .setAudioFormat(format)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(byteSize)
                .build()

            if (track.state != AudioTrack.STATE_INITIALIZED) {
                track.release()
                return
            }
            track.setVolume(gain)
            track.write(samples, 0, samples.size)
            track.play()
            activeTracks.add(track)
        }
    }

    private fun cleanupFinishedTracks() {
        while (activeTracks.size > 4) {
            val oldest = activeTracks.poll() ?: break
            runCatching {
                if (oldest.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    oldest.stop()
                }
                oldest.release()
            }
        }
    }

    private enum class Wave { SQUARE, TRIANGLE, SAW, NOISE }

    private fun synthTone(
        hz: Float,
        durationMs: Int,
        wave: Wave,
        amp: Float,
    ): ShortArray = synthSweep(startHz = hz, endHz = hz, durationMs = durationMs, wave = wave, amp = amp)

    private fun synthSweep(
        startHz: Float,
        endHz: Float,
        durationMs: Int,
        wave: Wave,
        amp: Float,
    ): ShortArray {
        val count = ((SAMPLE_RATE * durationMs) / 1000).coerceAtLeast(1)
        val out = ShortArray(count)
        var phase = 0.0
        var noiseHold = 0.0
        val attackSamples = (count * 0.08f).coerceAtLeast(1f)
        for (i in 0 until count) {
            val t = i.toFloat() / count.toFloat()
            val freq = startHz + (endHz - startHz) * t
            phase += freq.toDouble() / SAMPLE_RATE.toDouble()
            val frac = phase - phase.toLong()
            val raw = when (wave) {
                Wave.SQUARE -> if (frac < 0.5) 1.0 else -1.0
                Wave.TRIANGLE -> 1.0 - 4.0 * kotlin.math.abs(frac - 0.5)
                Wave.SAW -> 2.0 * frac - 1.0
                Wave.NOISE -> {
                    if (i % 3 == 0) {
                        noiseHold = (Random.nextDouble() * 2.0 - 1.0)
                    }
                    noiseHold * 0.8 + sin(phase * 2.0 * PI) * 0.2
                }
            }
            val attack = (i / attackSamples).coerceAtMost(1f)
            val decay = exp((-3.2f * t).toDouble()).toFloat()
            val sample = (raw * amp * attack * decay * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            out[i] = sample.toShort()
        }
        return out
    }

    /**
     * Synthesizes a realistic MDC-1200 / FSK digital telemetry squawk heard at the start
     * of real-world police/dispatch radio key-ups.
     */
    private fun synthMdc1200Burst(
        durationMs: Int,
        amp: Float,
    ): ShortArray {
        val count = ((SAMPLE_RATE * durationMs) / 1000).coerceAtLeast(1)
        val out = ShortArray(count)
        var phase = 0.0
        val bitPattern = intArrayOf(1, 0, 1, 1, 0, 1, 0, 0, 1, 0, 1, 1)
        for (i in 0 until count) {
            val t = i.toFloat() / count.toFloat()
            val bitIdx = (t * bitPattern.size).toInt().coerceIn(0, bitPattern.lastIndex)
            val fskHz = if (bitPattern[bitIdx] == 1) 1800.0 else 1200.0
            phase += fskHz / SAMPLE_RATE.toDouble()
            val white = Random.nextDouble() * 2.0 - 1.0
            val tone = sin(phase * 2.0 * PI) * 0.78 + white * 0.22
            val env = sin(t * PI).coerceIn(0.25, 1.0).toFloat()
            val sample = (tone * amp * env * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            out[i] = sample.toShort()
        }
        return out
    }

    private fun synthFilteredNoiseBurst(
        startCutoffHz: Float,
        endCutoffHz: Float,
        durationMs: Int,
        amp: Float,
    ): ShortArray {
        val count = ((SAMPLE_RATE * durationMs) / 1000).coerceAtLeast(1)
        val out = ShortArray(count)
        var pink0 = 0.0
        var pink1 = 0.0
        var pink2 = 0.0
        var prevHp = 0.0
        var prevRaw = 0.0
        var lp = 0.0
        for (i in 0 until count) {
            val t = i.toFloat() / count.toFloat()
            val white = Random.nextDouble() * 2.0 - 1.0
            pink0 = 0.997 * pink0 + white * 0.029
            pink1 = 0.985 * pink1 + white * 0.032
            pink2 = 0.950 * pink2 + white * 0.048
            val pink = (pink0 + pink1 + pink2 + white * 0.18).coerceIn(-1.0, 1.0)

            val cutoff = startCutoffHz + (endCutoffHz - startCutoffHz) * t
            val alpha = (cutoff / (SAMPLE_RATE / 2f)).toDouble().coerceIn(0.05, 0.85)
            prevHp = 0.82 * (prevHp + pink - prevRaw)
            prevRaw = pink
            lp += alpha * (prevHp - lp)

            val env = sin(t * PI).toFloat()
            val sample = (lp * amp * env * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            out[i] = sample.toShort()
        }
        return out
    }

    private fun synthDualTone(
        hzA: Float,
        hzB: Float,
        durationMs: Int,
        amp: Float,
    ): ShortArray {
        val count = ((SAMPLE_RATE * durationMs) / 1000).coerceAtLeast(1)
        val out = ShortArray(count)
        var pA = 0.0
        var pB = 0.0
        val attackSamples = (count * 0.06f).coerceAtLeast(1f)
        for (i in 0 until count) {
            val t = i.toFloat() / count.toFloat()
            pA += hzA.toDouble() / SAMPLE_RATE.toDouble()
            pB += hzB.toDouble() / SAMPLE_RATE.toDouble()
            val mixed = (sin(pA * 2.0 * PI) + sin(pB * 2.0 * PI)) * 0.5
            val attack = (i / attackSamples).coerceAtMost(1f)
            val decay = exp((-2.4f * t).toDouble()).toFloat()
            val sample = (mixed * amp * attack * decay * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            out[i] = sample.toShort()
        }
        return out
    }

    private fun concat(vararg chunks: ShortArray): ShortArray {
        val total = chunks.sumOf { it.size }
        val result = ShortArray(total)
        var offset = 0
        for (chunk in chunks) {
            chunk.copyInto(result, destinationOffset = offset)
            offset += chunk.size
        }
        return result
    }

    private fun mixPcm(vararg layers: ShortArray): ShortArray {
        val maxLen = layers.maxOfOrNull { it.size } ?: return ShortArray(0)
        val out = ShortArray(maxLen)
        for (i in 0 until maxLen) {
            var sum = 0
            for (layer in layers) {
                if (i < layer.size) sum += layer[i].toInt()
            }
            out[i] = sum.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private companion object {
        const val SAMPLE_RATE = 22050
    }
}
