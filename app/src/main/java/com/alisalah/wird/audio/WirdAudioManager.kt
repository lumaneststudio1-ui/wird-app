package com.alisalah.wird.audio

import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.alisalah.wird.data.model.QuranSection
import com.alisalah.wird.data.model.ReciterOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

data class AudioPlaybackState(
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val activeDhikrId: String? = null,
    val activeQuranSectionId: String? = null,
    val activeAyahNumber: Int? = null,
    val modeLabel: String = "",
    val errorMessage: String? = null,
    val downloadingSectionId: String? = null,
    val downloadProgress: Float = 0f,
    val cachedBytes: Long = 0L
)

class WirdAudioManager(private val context: Context) {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val _state = MutableStateFlow(AudioPlaybackState(cachedBytes = calculateCacheBytes()))
    val state: StateFlow<AudioPlaybackState> = _state.asStateFlow()

    private var exoPlayer: ExoPlayer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var pendingTtsAction: (() -> Unit)? = null

    private var continuousSection: QuranSection? = null
    private var continuousReciter: ReciterOption = ReciterOption.ALAFASY
    private var continuousIndex: Int = -1

    private fun ensurePlayer(): ExoPlayer {
        val existing = exoPlayer
        if (existing != null) return existing
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
            .build()
        return ExoPlayer.Builder(context)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .build().also { player ->
                player.addListener(object : Player.Listener {
                    override fun onPlaybackStateChanged(playbackState: Int) {
                        when (playbackState) {
                            Player.STATE_BUFFERING -> {
                                _state.update { it.copy(isBuffering = true, errorMessage = null) }
                            }
                            Player.STATE_READY -> {
                                _state.update { it.copy(isBuffering = false, isPlaying = player.isPlaying) }
                            }
                            Player.STATE_ENDED -> {
                                val sec = continuousSection
                                if (sec != null && continuousIndex + 1 < sec.ayahs.size) {
                                    continuousIndex += 1
                                    playQuranAyahInternal(sec, continuousIndex, continuousReciter, continuous = true)
                                } else {
                                    continuousSection = null
                                    continuousIndex = -1
                                    _state.update {
                                        it.copy(
                                            isPlaying = false,
                                            isBuffering = false,
                                            activeDhikrId = null,
                                            activeQuranSectionId = null,
                                            activeAyahNumber = null
                                        )
                                    }
                                }
                            }
                            else -> Unit
                        }
                    }

                    override fun onIsPlayingChanged(isPlaying: Boolean) {
                        _state.update { it.copy(isPlaying = isPlaying) }
                    }

                    override fun onPlayerError(error: PlaybackException) {
                        continuousSection = null
                        _state.update {
                            it.copy(
                                isPlaying = false,
                                isBuffering = false,
                                errorMessage = "تعذّر تشغيل الصوت؛ تحقّق من الاتصال أو حمّل السورة للعمل دون إنترنت."
                            )
                        }
                    }
                })
                exoPlayer = player
            }
    }

    private fun ensureTts(onReady: () -> Unit) {
        if (ttsReady && tts != null) {
            onReady()
            return
        }
        pendingTtsAction = onReady
        if (tts == null) {
            tts = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val engine = tts
                    if (engine != null) {
                        val arLocale = Locale.forLanguageTag("ar")
                        val res = engine.setLanguage(arLocale)
                        if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                            engine.language = Locale.getDefault()
                        }
                        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                            override fun onStart(utteranceId: String?) {
                                _state.update { it.copy(isPlaying = true, isBuffering = false, errorMessage = null) }
                            }

                            override fun onDone(utteranceId: String?) {
                                _state.update {
                                    it.copy(
                                        isPlaying = false,
                                        activeDhikrId = null,
                                        activeQuranSectionId = null,
                                        activeAyahNumber = null
                                    )
                                }
                            }

                            @Deprecated("Deprecated in Java")
                            override fun onError(utteranceId: String?) {
                                _state.update {
                                    it.copy(
                                        isPlaying = false,
                                        errorMessage = "محرّك النطق العربي غير مفعّل في إعدادات الهاتف."
                                    )
                                }
                            }
                        })
                        ttsReady = true
                        mainHandler.post {
                            pendingTtsAction?.invoke()
                            pendingTtsAction = null
                        }
                    }
                } else {
                    _state.update {
                        it.copy(
                            isPlaying = false,
                            errorMessage = "تعذّر تهيئة محرّك النطق الصوتي بالنظام."
                        )
                    }
                }
            }
        }
    }

    fun audioCacheDir(): File = File(context.filesDir, "audio").apply { mkdirs() }

    fun ayahCacheFile(reciter: ReciterOption, surahNumber: Int, ayahNumber: Int): File {
        val dir = File(audioCacheDir(), reciter.id).apply { mkdirs() }
        val s = surahNumber.toString().padStart(3, '0')
        val a = ayahNumber.toString().padStart(3, '0')
        return File(dir, "$s$a.mp3")
    }

    fun isAyahDownloaded(reciter: ReciterOption, surahNumber: Int, ayahNumber: Int): Boolean {
        val f = ayahCacheFile(reciter, surahNumber, ayahNumber)
        return f.exists() && f.length() > 1024L
    }

    fun isSectionDownloaded(reciter: ReciterOption, section: QuranSection): Boolean {
        return section.ayahs.all { isAyahDownloaded(reciter, section.surahNumber, it.numberInSurah) }
    }

    fun downloadedCountForSection(reciter: ReciterOption, section: QuranSection): Int {
        return section.ayahs.count { isAyahDownloaded(reciter, section.surahNumber, it.numberInSurah) }
    }

    fun customDhikrAudioFile(dhikrId: String): File {
        val dir = File(audioCacheDir(), "custom_dhikr").apply { mkdirs() }
        return File(dir, "$dhikrId.audio")
    }

    fun hasCustomDhikrAudio(dhikrId: String): Boolean {
        val f = customDhikrAudioFile(dhikrId)
        return f.exists() && f.length() > 1024L
    }

    suspend fun importCustomDhikrAudio(dhikrId: String, sourceUri: Uri): Boolean = withContext(Dispatchers.IO) {
        try {
            val dest = customDhikrAudioFile(dhikrId)
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                dest.outputStream().use { output -> input.copyTo(output) }
            } ?: return@withContext false
            refreshCacheSize()
            true
        } catch (_: Throwable) {
            false
        }
    }

    fun togglePlayDhikr(dhikrId: String, text: String, ttsSpeed: Float) {
        val current = _state.value
        if (current.isPlaying && current.activeDhikrId == dhikrId) {
            stopAll()
            return
        }
        stopAll()

        val customFile = customDhikrAudioFile(dhikrId)
        if (customFile.exists() && customFile.length() > 1024L) {
            mainHandler.post {
                val player = ensurePlayer()
                player.setMediaItem(MediaItem.fromUri(Uri.fromFile(customFile)))
                player.prepare()
                player.play()
                _state.update {
                    it.copy(
                        isPlaying = true,
                        isBuffering = false,
                        activeDhikrId = dhikrId,
                        modeLabel = "ملف صوتي محلي (Media3)",
                        errorMessage = null
                    )
                }
            }
            return
        }

        val cleanText = cleanForTts(text)
        _state.update {
            it.copy(
                activeDhikrId = dhikrId,
                isBuffering = true,
                modeLabel = "قراءة صوتية بدون إنترنت",
                errorMessage = null
            )
        }
        ensureTts {
            val engine = tts ?: return@ensureTts
            engine.setSpeechRate(ttsSpeed.coerceIn(0.65f, 1.30f))
            engine.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, "dhikr_$dhikrId")
        }
    }

    fun playQuranAyah(
        section: QuranSection,
        ayahIndex: Int,
        reciter: ReciterOption,
        continuous: Boolean
    ) {
        val ayah = section.ayahs.getOrNull(ayahIndex) ?: return
        val current = _state.value
        if (current.isPlaying && current.activeQuranSectionId == section.id && current.activeAyahNumber == ayah.numberInSurah) {
            stopAll()
            return
        }
        stopAll()
        continuousSection = if (continuous) section else null
        continuousReciter = reciter
        continuousIndex = ayahIndex
        playQuranAyahInternal(section, ayahIndex, reciter, continuous)
    }

    private fun playQuranAyahInternal(
        section: QuranSection,
        ayahIndex: Int,
        reciter: ReciterOption,
        continuous: Boolean
    ) {
        val ayah = section.ayahs.getOrNull(ayahIndex) ?: return
        val localFile = ayahCacheFile(reciter, section.surahNumber, ayah.numberInSurah)
        val isLocal = localFile.exists() && localFile.length() > 1024L
        val mediaItem = if (isLocal) {
            MediaItem.fromUri(Uri.fromFile(localFile))
        } else {
            MediaItem.fromUri(reciter.ayahAudioUrl(section.surahNumber, ayah.numberInSurah))
        }

        mainHandler.post {
            val player = ensurePlayer()
            player.setMediaItem(mediaItem)
            player.prepare()
            player.play()
            _state.update {
                it.copy(
                    isPlaying = true,
                    isBuffering = !isLocal,
                    activeQuranSectionId = section.id,
                    activeAyahNumber = ayah.numberInSurah,
                    modeLabel = if (isLocal) "${reciter.arabicName} (محفوظ بدون نت)" else "${reciter.arabicName} (بث Media3)",
                    errorMessage = null
                )
            }
        }
    }

    fun speakQuranAyahOfflineTts(section: QuranSection, ayahNumber: Int, text: String, ttsSpeed: Float) {
        stopAll()
        _state.update {
            it.copy(
                activeQuranSectionId = section.id,
                activeAyahNumber = ayahNumber,
                isBuffering = true,
                modeLabel = "نطق فوري بدون إنترنت",
                errorMessage = null
            )
        }
        ensureTts {
            val engine = tts ?: return@ensureTts
            engine.setSpeechRate(ttsSpeed.coerceIn(0.65f, 1.30f))
            engine.speak(cleanForTts(text), TextToSpeech.QUEUE_FLUSH, null, "ayah_${section.id}_$ayahNumber")
        }
    }

    suspend fun downloadSectionForOffline(section: QuranSection, reciter: ReciterOption): Boolean =
        withContext(Dispatchers.IO) {
            _state.update {
                it.copy(
                    downloadingSectionId = section.id,
                    downloadProgress = 0f,
                    errorMessage = null
                )
            }
            var successCount = 0
            val total = section.ayahs.size.coerceAtLeast(1)
            try {
                section.ayahs.forEachIndexed { idx, ayah ->
                    val target = ayahCacheFile(reciter, section.surahNumber, ayah.numberInSurah)
                    if (!target.exists() || target.length() <= 1024L) {
                        val tmp = File(target.parentFile, "${target.name}.tmp")
                        val url = URL(reciter.ayahAudioUrl(section.surahNumber, ayah.numberInSurah))
                        val conn = (url.openConnection() as HttpURLConnection).apply {
                            connectTimeout = 15_000
                            readTimeout = 20_000
                            setRequestProperty("User-Agent", "WirdAndroid/1.0")
                        }
                        try {
                            if (conn.responseCode == 200) {
                                conn.inputStream.use { input ->
                                    tmp.outputStream().use { output -> input.copyTo(output) }
                                }
                                if (tmp.length() > 1024L) {
                                    tmp.renameTo(target)
                                    successCount++
                                } else {
                                    tmp.delete()
                                }
                            }
                        } finally {
                            conn.disconnect()
                        }
                    } else {
                        successCount++
                    }
                    _state.update {
                        it.copy(
                            downloadProgress = (idx + 1).toFloat() / total.toFloat(),
                            cachedBytes = calculateCacheBytes()
                        )
                    }
                }
                val allOk = successCount == total
                _state.update {
                    it.copy(
                        downloadingSectionId = null,
                        downloadProgress = 0f,
                        cachedBytes = calculateCacheBytes(),
                        errorMessage = if (allOk) null else "اكتمل تحميل $successCount من $total آية فقط."
                    )
                }
                allOk
            } catch (_: Throwable) {
                _state.update {
                    it.copy(
                        downloadingSectionId = null,
                        downloadProgress = 0f,
                        cachedBytes = calculateCacheBytes(),
                        errorMessage = "تعذّر تحميل الصوت؛ تحقّق من الاتصال بالإنترنت."
                    )
                }
                false
            }
        }

    fun clearDownloadedAudio() {
        stopAll()
        audioCacheDir().listFiles()?.forEach { child ->
            if (child.name != "custom_dhikr") {
                child.deleteRecursively()
            }
        }
        refreshCacheSize()
    }

    fun refreshCacheSize() {
        _state.update { it.copy(cachedBytes = calculateCacheBytes()) }
    }

    private fun calculateCacheBytes(): Long {
        val dir = audioCacheDir()
        return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    fun stopAll() {
        continuousSection = null
        continuousIndex = -1
        mainHandler.post {
            exoPlayer?.stop()
            tts?.stop()
        }
        _state.update {
            it.copy(
                isPlaying = false,
                isBuffering = false,
                activeDhikrId = null,
                activeQuranSectionId = null,
                activeAyahNumber = null
            )
        }
    }

    fun clearError() {
        _state.update { it.copy(errorMessage = null) }
    }

    fun release() {
        stopAll()
        mainHandler.post {
            exoPlayer?.release()
            exoPlayer = null
            tts?.shutdown()
            tts = null
            ttsReady = false
        }
    }

    private fun cleanForTts(raw: String): String {
        return raw
            .replace("۝", "، ")
            .replace("﴿", " ")
            .replace("﴾", " ")
            .replace("ﷺ", "صلى الله عليه وسلم")
            .replace(Regex("\\s+"), " ")
            .trim()
    }
}
