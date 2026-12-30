package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.example.R
import com.example.data.model.AnimalEntity
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.util.Locale
import java.util.UUID
import kotlin.math.sin

enum class AudioStage {
    IDLE,
    PLAYING_SOUND,
    SPEAKING_NAME
}

data class AudioPlaybackState(
    val activeAnimalId: String? = null,
    val stage: AudioStage = AudioStage.IDLE,
    val mouthAmplitude: Float = 0f,
    val noticeMessage: String? = null
)

/**
 * Centralized sequential audio engine for My First Animals.
 * Guarantees strictly ONE sound plays at a time:
 * 1) Animal sound (custom MP3/WAV or bundled real recording from res/raw; never substitutes another animal's sound)
 * 2) Soft 180ms pause
 * 3) Indonesian Text-to-Speech announcing the animal name gently & slowly
 */
class AnimalAudioManager(private val context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _state = MutableStateFlow(AudioPlaybackState())
    val state: StateFlow<AudioPlaybackState> = _state.asStateFlow()

    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var currentUtteranceDeferred: CompletableDeferred<Unit>? = null

    private var currentJob: Job? = null
    private var activeMediaPlayer: MediaPlayer? = null

    init {
        initTts()
    }

    private fun initTts() {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val idLocale = Locale.forLanguageTag("id-ID")
                val res = tts?.setLanguage(idLocale)
                if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                    tts?.setLanguage(Locale("id", "ID"))
                }
                tts?.setSpeechRate(0.78f) // Gentle & slow for ages 1-3
                tts?.setPitch(1.10f)      // Warm friendly pitch
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}
                    override fun onDone(utteranceId: String?) {
                        currentUtteranceDeferred?.complete(Unit)
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        currentUtteranceDeferred?.complete(Unit)
                    }
                })
                ttsReady = true
            }
        }
    }

    fun playAnimalInteraction(
        animal: AnimalEntity,
        volume: Float,
        ttsEnabled: Boolean
    ) {
        stopAll()
        val safeVolume = volume.coerceIn(0f, 1f)

        currentJob = scope.launch {
            val hasCustomAudio = !animal.customAudioPath.isNullOrBlank() && File(animal.customAudioPath).exists()
            val builtInRawRes = animal.soundProfileId?.let(::resolveBuiltInRawRes)
            val hasBuiltInAudio = builtInRawRes != null

            if (!hasCustomAudio && !hasBuiltInAudio) {
                _state.value = AudioPlaybackState(
                    activeAnimalId = animal.id,
                    stage = AudioStage.IDLE,
                    mouthAmplitude = 0f,
                    noticeMessage = "Audio hewan ini belum diunggah."
                )
            } else {
                _state.value = AudioPlaybackState(
                    activeAnimalId = animal.id,
                    stage = AudioStage.PLAYING_SOUND,
                    mouthAmplitude = 0.6f,
                    noticeMessage = null
                )
                if (hasCustomAudio) {
                    playMediaSource(safeVolume) { player ->
                        player.setDataSource(animal.customAudioPath!!)
                    }
                } else {
                    playRawResource(builtInRawRes!!, safeVolume)
                }
            }

            if (!isActive) return@launch

            if (ttsEnabled && safeVolume > 0.01f) {
                _state.value = _state.value.copy(
                    activeAnimalId = animal.id,
                    stage = AudioStage.SPEAKING_NAME,
                    mouthAmplitude = 0.25f
                )
                delay(180L)
                if (!isActive) return@launch
                speakNameIndonesian(animal.name, safeVolume)
            }

            if (isActive) {
                _state.value = AudioPlaybackState(
                    activeAnimalId = animal.id,
                    stage = AudioStage.IDLE,
                    mouthAmplitude = 0f,
                    noticeMessage = if (!hasCustomAudio && !hasBuiltInAudio) "Audio belum lengkap" else null
                )
            }
        }
    }

    private suspend fun playRawResource(resId: Int, volume: Float) {
        playMediaSource(volume) { player ->
            val afd = context.resources.openRawResourceFd(resId)
            try {
                player.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            } finally {
                runCatching { afd.close() }
            }
        }
    }

    private suspend fun playMediaSource(
        volume: Float,
        configureSource: (MediaPlayer) -> Unit
    ) {
        val done = CompletableDeferred<Unit>()
        val player = MediaPlayer()
        activeMediaPlayer = player
        try {
            player.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            configureSource(player)
            player.setVolume(volume, volume)
            player.setOnCompletionListener { done.complete(Unit) }
            player.setOnErrorListener { _, _, _ ->
                done.complete(Unit)
                true
            }
            withContext(Dispatchers.IO) {
                player.prepare()
            }
            player.start()

            // Pulse mouth amplitude gently while real audio plays so open-mouth frames & waves stay synced
            val animJob = scope.launch {
                var tick = 0
                while (isActive && !done.isCompleted) {
                    val pulse = 0.38f + 0.57f * ((sin(tick * 0.65) + 1.0) / 2.0).toFloat()
                    _state.value = _state.value.copy(mouthAmplitude = pulse)
                    tick++
                    delay(55L)
                }
            }

            withTimeoutOrNull(8000L) { done.await() }
            animJob.cancel()
        } catch (_: Exception) {
            // Gracefully finish without crashing
        } finally {
            runCatching {
                if (player.isPlaying) player.stop()
                player.release()
            }
            if (activeMediaPlayer === player) activeMediaPlayer = null
        }
    }

    private fun resolveBuiltInRawRes(profileId: String): Int? = when (profileId) {
        "sapi" -> R.raw.snd_sapi
        "ayam" -> R.raw.snd_ayam
        "domba" -> R.raw.snd_domba
        "kambing" -> R.raw.snd_kambing
        "bebek" -> R.raw.snd_bebek
        "babi" -> R.raw.snd_babi
        "kucing" -> R.raw.snd_kucing
        "anjing" -> R.raw.snd_anjing
        "burung" -> R.raw.snd_burung
        "kuda" -> R.raw.snd_kuda
        "kelinci" -> R.raw.snd_kelinci
        "singa" -> R.raw.snd_singa
        "gajah" -> R.raw.snd_gajah
        "jerapah" -> R.raw.snd_jerapah
        "monyet" -> R.raw.snd_monyet
        "zebra" -> R.raw.snd_zebra
        "harimau" -> R.raw.snd_harimau
        "beruang" -> R.raw.snd_beruang
        "katak" -> R.raw.snd_katak
        "ular" -> R.raw.snd_ular
        "dinosaurus" -> R.raw.snd_dinosaurus
        "tokek" -> R.raw.snd_tokek
        "cicak" -> R.raw.snd_cicak
        "tikus" -> R.raw.snd_tikus
        "nyamuk" -> R.raw.snd_nyamuk
        "merpati" -> R.raw.snd_merpati
        "tupai" -> R.raw.snd_tupai
        "lebah" -> R.raw.snd_lebah
        "jangkrik" -> R.raw.snd_jangkrik
        "angsa" -> R.raw.snd_angsa
        "burung_hantu" -> R.raw.snd_burung_hantu
        else -> null
    }

    private suspend fun speakNameIndonesian(name: String, volume: Float) {
        if (!ttsReady || tts == null) {
            // Still animate mouth softly even if device has no TTS engine
            repeat(12) { idx ->
                val amp = 0.25f + 0.55f * ((sin(idx * 0.9) + 1.0) / 2.0).toFloat()
                _state.value = _state.value.copy(mouthAmplitude = amp)
                delay(55L)
            }
            return
        }

        val deferred = CompletableDeferred<Unit>()
        currentUtteranceDeferred = deferred
        val utteranceId = UUID.randomUUID().toString()
        val params = Bundle().apply {
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, volume)
        }
        tts?.speak(name, TextToSpeech.QUEUE_FLUSH, params, utteranceId)

        val lipJob = scope.launch {
            var tick = 0
            while (isActive && !deferred.isCompleted) {
                val amp = 0.22f + 0.65f * ((sin(tick * 0.85) + 1.0) / 2.0).toFloat()
                _state.value = _state.value.copy(mouthAmplitude = amp)
                tick++
                delay(50L)
            }
        }

        withTimeoutOrNull(2800L) { deferred.await() }
        lipJob.cancel()
        currentUtteranceDeferred = null
    }

    fun stopAll() {
        currentJob?.cancel()
        currentJob = null
        runCatching {
            activeMediaPlayer?.let {
                if (it.isPlaying) it.stop()
                it.release()
            }
        }
        activeMediaPlayer = null
        runCatching { tts?.stop() }
        currentUtteranceDeferred?.complete(Unit)
        currentUtteranceDeferred = null
        _state.value = AudioPlaybackState()
    }

    fun release() {
        stopAll()
        runCatching { tts?.shutdown() }
        tts = null
    }
}
