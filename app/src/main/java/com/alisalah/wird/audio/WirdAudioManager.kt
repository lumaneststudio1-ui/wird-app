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
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import com.alisalah.wird.data.model.DhikrItem
import com.alisalah.wird.data.model.QuranSection
import com.alisalah.wird.data.model.ReciterOption
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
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

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val _state = MutableStateFlow(AudioPlaybackState(cachedBytes = calculateCacheBytes()))
    val state: StateFlow<AudioPlaybackState> = _state.asStateFlow()

    private var exoPlayer: ExoPlayer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var ttsInitFailed = false
    private var pendingTtsAction: (() -> Unit)? = null
    private var activePrepareJob: Job? = null

    private var continuousSection: QuranSection? = null
    private var continuousReciter: ReciterOption = ReciterOption.ALAFASY
    private var continuousIndex: Int = -1

    private fun runOnMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block()
        } else {
            mainHandler.post(block)
        }
    }

    private fun ensurePlayer(): ExoPlayer {
        val existing = exoPlayer
        if (existing != null) return existing

        val httpFactory = DefaultHttpDataSource.Factory()
            .setUserAgent("WirdAndroid/1.0")
            .setConnectTimeoutMs(15_000)
            .setReadTimeoutMs(20_000)
            .setAllowCrossProtocolRedirects(true)
        val dataSourceFactory = DefaultDataSource.Factory(context, httpFactory)

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
            .build()

        return ExoPlayer.Builder(context)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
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
                                    playQuranAyahInternal(sec, continuousIndex, continuousReciter)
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
                                activeDhikrId = null,
                                activeQuranSectionId = null,
                                activeAyahNumber = null,
                                errorMessage = "تعذّر تشغيل الملف الصوتي (${error.errorCodeName})."
                            )
                        }
                    }
                })
                exoPlayer = player
            }
    }

    private fun ensureTts(onReady: (Boolean) -> Unit) {
        if (ttsReady && tts != null) {
            onReady(true)
            return
        }
        if (ttsInitFailed) {
            onReady(false)
            return
        }
        pendingTtsAction = { onReady(ttsReady) }
        if (tts == null) {
            tts = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val engine = tts
                    if (engine != null) {
                        val arLocale = Locale.forLanguageTag("ar")
                        val res = engine.setLanguage(arLocale)
                        if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                            val arVoice = runCatching {
                                engine.voices?.firstOrNull { it.locale?.language == "ar" }
                            }.getOrNull()
                            if (arVoice != null) {
                                engine.voice = arVoice
                            }
                        }
                        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                            override fun onStart(utteranceId: String?) {
                                _state.update { it.copy(isPlaying = true, isBuffering = false, errorMessage = null) }
                            }

                            override fun onDone(utteranceId: String?) {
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

                            @Deprecated("Deprecated in Java")
                            override fun onError(utteranceId: String?) {
                                _state.update {
                                    it.copy(
                                        isPlaying = false,
                                        isBuffering = false,
                                        activeDhikrId = null,
                                        errorMessage = "محرّك النطق العربي غير متاح؛ اتصل بالإنترنت مرة واحدة لحفظ صوت القارئ بدون نت."
                                    )
                                }
                            }
                        })
                        ttsReady = true
                        runOnMain {
                            val cb = pendingTtsAction
                            pendingTtsAction = null
                            cb?.invoke()
                        }
                    }
                } else {
                    ttsInitFailed = true
                    runOnMain {
                        val cb = pendingTtsAction
                        pendingTtsAction = null
                        cb?.invoke()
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

    fun dhikrCacheFile(audioUrl: String): File {
        val dir = File(audioCacheDir(), "adhkar").apply { mkdirs() }
        val hash = sha1Short(audioUrl)
        return File(dir, "$hash.mp3")
    }

    fun isAyahDownloaded(reciter: ReciterOption, surahNumber: Int, ayahNumber: Int): Boolean {
        val f = ayahCacheFile(reciter, surahNumber, ayahNumber)
        return f.exists() && f.length() > 1024L
    }

    fun isSectionDownloaded(reciter: ReciterOption, section: QuranSection): Boolean {
        return section.ayahs.all { isAyahDownloaded(reciter, section.surahNumber, it.numberInSurah) }
    }

    fun isCategoryAdhkarDownloaded(items: List<DhikrItem>): Boolean {
        val withUrls = items.filter { it.audioUrl.isNotBlank() }
        if (withUrls.isEmpty()) return false
        return withUrls.all {
            val f = dhikrCacheFile(it.audioUrl)
            f.exists() && f.length() > 1024L
        }
    }

    fun customDhikrAudioFile(dhikrId: String): File {
        val dir = File(audioCacheDir(), "custom_dhikr").apply { mkdirs() }
        return File(dir, "$dhikrId.audio")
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

    fun togglePlayDhikr(item: DhikrItem, ttsSpeed: Float) {
        val current = _state.value
        if ((current.isPlaying || current.isBuffering) && current.activeDhikrId == item.id) {
            stopAll()
            return
        }
        stopAll()

        // 1. User-imported local audio file (100% offline via Media3)
        val customFile = customDhikrAudioFile(item.id)
        if (customFile.exists() && customFile.length() > 1024L) {
            playLocalFileWithMedia3(
                file = customFile,
                activeDhikrId = item.id,
                label = "ملف صوتي محلي (Media3)"
            )
            return
        }

        // 2. Previously cached reciter MP3 (100% offline via Media3)
        if (item.audioUrl.isNotBlank()) {
            val cachedFile = dhikrCacheFile(item.audioUrl)
            if (cachedFile.exists() && cachedFile.length() > 1024L) {
                playLocalFileWithMedia3(
                    file = cachedFile,
                    activeDhikrId = item.id,
                    label = "صوت القارئ (محفوظ بدون نت)"
                )
                return
            }

            // 3. Download reciter MP3 to permanent cache and play immediately via Media3; fallback to TTS if offline
            _state.update {
                it.copy(
                    isPlaying = false,
                    isBuffering = true,
                    activeDhikrId = item.id,
                    modeLabel = "جارٍ تجهيز وحفظ صوت القارئ…",
                    errorMessage = null
                )
            }
            activePrepareJob = scope.launch {
                val downloaded = downloadUrlToFile(item.audioUrl, cachedFile)
                if (downloaded) {
                    refreshCacheSize()
                    playLocalFileWithMedia3(
                        file = cachedFile,
                        activeDhikrId = item.id,
                        label = "صوت القارئ (حُفظ للعمل بدون نت)"
                    )
                } else {
                    // Offline fallback: Android Arabic TTS
                    runOnMain {
                        speakWithTts(
                            text = item.text,
                            utteranceId = "dhikr_${item.id}",
                            ttsSpeed = ttsSpeed,
                            activeDhikrId = item.id,
                            offlineFallbackNote = true
                        )
                    }
                }
            }
            return
        }

        // 4. Direct TTS fallback
        speakWithTts(
            text = item.text,
            utteranceId = "dhikr_${item.id}",
            ttsSpeed = ttsSpeed,
            activeDhikrId = item.id,
            offlineFallbackNote = false
        )
    }

    fun playQuranAyah(
        section: QuranSection,
        ayahIndex: Int,
        reciter: ReciterOption,
        continuous: Boolean
    ) {
        val ayah = section.ayahs.getOrNull(ayahIndex) ?: return
        val current = _state.value
        if ((current.isPlaying || current.isBuffering) &&
            current.activeQuranSectionId == section.id &&
            current.activeAyahNumber == ayah.numberInSurah
        ) {
            stopAll()
            return
        }
        stopAll()
        continuousSection = if (continuous) section else null
        continuousReciter = reciter
        continuousIndex = ayahIndex
        playQuranAyahInternal(section, ayahIndex, reciter)
    }

    private fun playQuranAyahInternal(
        section: QuranSection,
        ayahIndex: Int,
        reciter: ReciterOption
    ) {
        val ayah = section.ayahs.getOrNull(ayahIndex) ?: return
        val localFile = ayahCacheFile(reciter, section.surahNumber, ayah.numberInSurah)

        if (localFile.exists() && localFile.length() > 1024L) {
            playLocalFileWithMedia3(
                file = localFile,
                activeQuranSectionId = section.id,
                activeAyahNumber = ayah.numberInSurah,
                label = "${reciter.arabicName} (محفوظ بدون نت)"
            )
            prefetchNextAyahIfContinuous(section, ayahIndex + 1, reciter)
            return
        }

        _state.update {
            it.copy(
                isPlaying = false,
                isBuffering = true,
                activeQuranSectionId = section.id,
                activeAyahNumber = ayah.numberInSurah,
                modeLabel = "جارٍ تجهيز تلاوة ${reciter.arabicName}…",
                errorMessage = null
            )
        }
        val url = reciter.ayahAudioUrl(section.surahNumber, ayah.numberInSurah)
        activePrepareJob = scope.launch {
            val ok = downloadUrlToFile(url, localFile)
            if (ok) {
                refreshCacheSize()
                playLocalFileWithMedia3(
                    file = localFile,
                    activeQuranSectionId = section.id,
                    activeAyahNumber = ayah.numberInSurah,
                    label = "${reciter.arabicName} (حُفظ للعمل بدون نت)"
                )
                prefetchNextAyahIfContinuous(section, ayahIndex + 1, reciter)
            } else {
                continuousSection = null
                _state.update {
                    it.copy(
                        isPlaying = false,
                        isBuffering = false,
                        activeQuranSectionId = null,
                        activeAyahNumber = null,
                        errorMessage = "تعذّر تحميل التلاوة؛ تحقّق من اتصال الإنترنت أو استخدم «نطق بدون نت»."
                    )
                }
            }
        }
    }

    private fun prefetchNextAyahIfContinuous(section: QuranSection, nextIndex: Int, reciter: ReciterOption) {
        if (continuousSection?.id != section.id) return
        val nextAyah = section.ayahs.getOrNull(nextIndex) ?: return
        val nextFile = ayahCacheFile(reciter, section.surahNumber, nextAyah.numberInSurah)
        if (nextFile.exists() && nextFile.length() > 1024L) return
        scope.launch {
            if (downloadUrlToFile(reciter.ayahAudioUrl(section.surahNumber, nextAyah.numberInSurah), nextFile)) {
                refreshCacheSize()
            }
        }
    }

    fun speakQuranAyahOfflineTts(section: QuranSection, ayahNumber: Int, text: String, ttsSpeed: Float) {
        stopAll()
        speakWithTts(
            text = text,
            utteranceId = "ayah_${section.id}_$ayahNumber",
            ttsSpeed = ttsSpeed,
            activeQuranSectionId = section.id,
            activeAyahNumber = ayahNumber,
            offlineFallbackNote = false
        )
    }

    private fun playLocalFileWithMedia3(
        file: File,
        activeDhikrId: String? = null,
        activeQuranSectionId: String? = null,
        activeAyahNumber: Int? = null,
        label: String
    ) {
        runOnMain {
            val player = ensurePlayer()
            player.setMediaItem(MediaItem.fromUri(Uri.fromFile(file)))
            player.prepare()
            player.play()
            _state.update {
                it.copy(
                    isPlaying = true,
                    isBuffering = false,
                    activeDhikrId = activeDhikrId,
                    activeQuranSectionId = activeQuranSectionId,
                    activeAyahNumber = activeAyahNumber,
                    modeLabel = label,
                    errorMessage = null
                )
            }
        }
    }

    private fun speakWithTts(
        text: String,
        utteranceId: String,
        ttsSpeed: Float,
        activeDhikrId: String? = null,
        activeQuranSectionId: String? = null,
        activeAyahNumber: Int? = null,
        offlineFallbackNote: Boolean
    ) {
        _state.update {
            it.copy(
                activeDhikrId = activeDhikrId,
                activeQuranSectionId = activeQuranSectionId,
                activeAyahNumber = activeAyahNumber,
                isBuffering = true,
                modeLabel = "نطق صوتي بدون إنترنت",
                errorMessage = null
            )
        }
        ensureTts { ready ->
            val engine = tts
            if (!ready || engine == null) {
                _state.update {
                    it.copy(
                        isPlaying = false,
                        isBuffering = false,
                        activeDhikrId = null,
                        activeQuranSectionId = null,
                        activeAyahNumber = null,
                        errorMessage = if (offlineFallbackNote) {
                            "لا يوجد اتصال بالإنترنت لتحميل صوت القارئ، ومحرّك النطق العربي غير مثبّت في الهاتف."
                        } else {
                            "محرّك النطق الصوتي بالنظام غير متوفر؛ ثبّت Google Speech Services أو استخدم صوت القارئ."
                        }
                    )
                }
                return@ensureTts
            }
            engine.setSpeechRate(ttsSpeed.coerceIn(0.65f, 1.30f))
            val result = engine.speak(cleanForTts(text), TextToSpeech.QUEUE_FLUSH, null, utteranceId)
            if (result != TextToSpeech.SUCCESS) {
                _state.update {
                    it.copy(
                        isPlaying = false,
                        isBuffering = false,
                        activeDhikrId = null,
                        errorMessage = "تعذّر بدء النطق الصوتي عبر النظام."
                    )
                }
            }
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
                    val ok = if (target.exists() && target.length() > 1024L) {
                        true
                    } else {
                        downloadUrlToFile(reciter.ayahAudioUrl(section.surahNumber, ayah.numberInSurah), target)
                    }
                    if (ok) successCount++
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

    suspend fun downloadCategoryAdhkarForOffline(categoryId: String, items: List<DhikrItem>): Boolean =
        withContext(Dispatchers.IO) {
            val urls = items.mapNotNull { it.audioUrl.takeIf(String::isNotBlank) }.distinct()
            if (urls.isEmpty()) return@withContext false
            _state.update {
                it.copy(
                    downloadingSectionId = "cat_$categoryId",
                    downloadProgress = 0f,
                    errorMessage = null
                )
            }
            var okCount = 0
            try {
                urls.forEachIndexed { idx, url ->
                    val target = dhikrCacheFile(url)
                    val ok = if (target.exists() && target.length() > 1024L) true else downloadUrlToFile(url, target)
                    if (ok) okCount++
                    _state.update {
                        it.copy(
                            downloadProgress = (idx + 1).toFloat() / urls.size.toFloat(),
                            cachedBytes = calculateCacheBytes()
                        )
                    }
                }
                val allOk = okCount == urls.size
                _state.update {
                    it.copy(
                        downloadingSectionId = null,
                        downloadProgress = 0f,
                        cachedBytes = calculateCacheBytes(),
                        errorMessage = if (allOk) null else "تم حفظ $okCount من ${urls.size} ملفات صوتية."
                    )
                }
                allOk
            } catch (_: Throwable) {
                _state.update {
                    it.copy(
                        downloadingSectionId = null,
                        downloadProgress = 0f,
                        cachedBytes = calculateCacheBytes(),
                        errorMessage = "تعذّر تحميل صوتيات القسم؛ تحقّق من الاتصال بالإنترنت."
                    )
                }
                false
            }
        }

    private fun downloadUrlToFile(rawUrl: String, target: File): Boolean {
        val tmp = File(target.parentFile, "${target.name}.tmp")
        var currentUrl = rawUrl
        var redirects = 0
        try {
            while (redirects < 5) {
                val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 15_000
                    readTimeout = 25_000
                    instanceFollowRedirects = false
                    setRequestProperty("User-Agent", "WirdAndroid/1.0")
                }
                try {
                    val code = conn.responseCode
                    if (code in 300..399) {
                        val next = conn.getHeaderField("Location") ?: return false
                        currentUrl = URL(URL(currentUrl), next).toString()
                        redirects++
                        continue
                    }
                    if (code != 200) return false
                    conn.inputStream.use { input ->
                        tmp.outputStream().use { output -> input.copyTo(output) }
                    }
                    if (tmp.length() > 1024L) {
                        if (target.exists()) target.delete()
                        return tmp.renameTo(target)
                    } else {
                        tmp.delete()
                        return false
                    }
                } finally {
                    conn.disconnect()
                }
            }
            return false
        } catch (_: Throwable) {
            tmp.delete()
            return false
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
        activePrepareJob?.cancel()
        activePrepareJob = null
        continuousSection = null
        continuousIndex = -1
        runOnMain {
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
        runOnMain {
            exoPlayer?.release()
            exoPlayer = null
            tts?.shutdown()
            tts = null
            ttsReady = false
        }
    }

    private fun sha1Short(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-1").digest(input.toByteArray(Charsets.UTF_8))
        return bytes.take(10).joinToString("") { "%02x".format(it) }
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
