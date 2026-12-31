package com.hidaya.app.reminders

import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Offline-first audio playback engine with strict single-playback mutex,
 * DND/silent-mode awareness, and fallback chain:
 * custom local URI (mp3/m4a) -> res/raw/salawat_voice.m4a -> Arabic TTS -> chime.
 */
@Singleton
class TtsAudioService @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private var tts: TextToSpeech? = null
    private var mediaPlayer: MediaPlayer? = null
    private val isPlayingLock = AtomicBoolean(false)

    fun isPlaybackActive(): Boolean = isPlayingLock.get()

    fun isDeviceSilentOrDnd(): Boolean {
        val audioManager = context.getSystemService(AudioManager::class.java)
        val ringerMuted = audioManager?.ringerMode == AudioManager.RINGER_MODE_SILENT ||
            audioManager?.ringerMode == AudioManager.RINGER_MODE_VIBRATE
        val notificationManager = context.getSystemService(NotificationManager::class.java)
        val dndActive = notificationManager != null &&
            notificationManager.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL
        return ringerMuted || dndActive
    }

    /**
     * Plays Salawat reminder using the guaranteed offline fallback chain while
     * preventing overlapping double audio.
     */
    fun playSalawatWithFallback(
        customAudioUri: String? = null,
        respectSilentMode: Boolean = true,
        fallbackText: String = "صَلِّ عَلَى مُحَمَّدٍ"
    ): Boolean {
        if (respectSilentMode && isDeviceSilentOrDnd()) return false
        if (!isPlayingLock.compareAndSet(false, true)) return false

        // 1. Custom imported local audio (mp3 / m4a via SAF URI)
        if (!customAudioUri.isNullOrBlank()) {
            val started = runCatching {
                playUriInternal(Uri.parse(customAudioUri)) {
                    // Fallback to bundled raw audio if custom URI becomes unreadable
                    isPlayingLock.set(false)
                    playBundledSalawatOrTts(fallbackText)
                }
            }.getOrDefault(false)
            if (started) return true
        }

        // 2. Bundled res/raw/salawat_voice.m4a
        isPlayingLock.set(false)
        return playBundledSalawatOrTts(fallbackText)
    }

    private fun playBundledSalawatOrTts(fallbackText: String): Boolean {
        if (!isPlayingLock.compareAndSet(false, true)) return false
        val resId = context.resources.getIdentifier("salawat_voice", "raw", context.packageName)

        if (resId != 0) {
            val started = runCatching {
                mediaPlayer?.release()
                mediaPlayer = MediaPlayer.create(context, resId)?.apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    setOnCompletionListener {
                        it.release()
                        if (mediaPlayer === it) mediaPlayer = null
                        isPlayingLock.set(false)
                    }
                    setOnErrorListener { mp, _, _ ->
                        mp.release()
                        if (mediaPlayer === mp) mediaPlayer = null
                        isPlayingLock.set(false)
                        speakArabicInternal(fallbackText)
                        true
                    }
                    start()
                }
                mediaPlayer != null
            }.getOrDefault(false)
            if (started) return true
        }

        // 3. Arabic Text-to-Speech fallback
        speakArabicInternal(fallbackText)
        return true
    }

    private fun playUriInternal(uri: Uri, onFailure: () -> Unit): Boolean {
        mediaPlayer?.release()
        val player = MediaPlayer().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            setDataSource(context, uri)
            setOnCompletionListener {
                it.release()
                if (mediaPlayer === it) mediaPlayer = null
                isPlayingLock.set(false)
            }
            setOnErrorListener { mp, _, _ ->
                mp.release()
                if (mediaPlayer === mp) mediaPlayer = null
                onFailure()
                true
            }
            prepare()
            start()
        }
        mediaPlayer = player
        return true
    }

    fun speakArabic(text: String, respectSilentMode: Boolean = true) {
        if (respectSilentMode && isDeviceSilentOrDnd()) return
        if (!isPlayingLock.compareAndSet(false, true)) return
        speakArabicInternal(text)
    }

    private fun speakArabicInternal(text: String) {
        runCatching {
            tts?.shutdown()
            tts = TextToSpeech(context) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    tts?.language = Locale("ar", "SA")
                    tts?.setSpeechRate(0.92f)
                    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) = Unit
                        override fun onDone(utteranceId: String?) {
                            isPlayingLock.set(false)
                        }
                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            isPlayingLock.set(false)
                            playSoftChime()
                        }
                    })
                    tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "hidaya-tts")
                } else {
                    isPlayingLock.set(false)
                    playSoftChime()
                }
            }
        }.onFailure {
            isPlayingLock.set(false)
            playSoftChime()
        }
    }

    fun playPrayerAdhanWithFallback(
        customAudioUri: String? = null,
        respectSilentMode: Boolean = true
    ): Boolean {
        if (respectSilentMode && isDeviceSilentOrDnd()) return false
        if (!customAudioUri.isNullOrBlank()) {
            if (!isPlayingLock.compareAndSet(false, true)) return false
            val started = runCatching {
                playUriInternal(Uri.parse(customAudioUri)) {
                    isPlayingLock.set(false)
                    playSoftChime(respectSilentMode = respectSilentMode)
                }
            }.getOrDefault(false)
            if (started) return true
            isPlayingLock.set(false)
        }
        playSoftChime(respectSilentMode = respectSilentMode)
        return true
    }

    fun playSoftChime(respectSilentMode: Boolean = true) {
        if (respectSilentMode && isDeviceSilentOrDnd()) return
        runCatching {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            RingtoneManager.getRingtone(context, uri)?.play()
        }
    }

    fun stopAll() {
        runCatching {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        }
        mediaPlayer = null
        runCatching { tts?.stop() }
        isPlayingLock.set(false)
    }

    fun shutdown() {
        stopAll()
        runCatching { tts?.shutdown() }
        tts = null
    }
}
