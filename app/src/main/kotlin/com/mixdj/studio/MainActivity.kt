package com.mixdj.studio

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import com.mixdj.studio.audio.AudioDecoder
import com.mixdj.studio.audio.AudioExporter
import com.mixdj.studio.audio.DualDeckPlayer
import com.mixdj.studio.audio.PcmPlayer
import com.mixdj.studio.core.AppAccent
import com.mixdj.studio.core.AppLanguage
import com.mixdj.studio.core.AudioTrackItem
import com.mixdj.studio.core.DeckState
import com.mixdj.studio.core.ExportFormat
import com.mixdj.studio.core.LibrarySort
import com.mixdj.studio.core.NativeDsp
import com.mixdj.studio.core.Presets
import com.mixdj.studio.core.ProFxParams
import com.mixdj.studio.core.RecentProject
import com.mixdj.studio.core.StudioPreset
import com.mixdj.studio.core.StudioSubTab
import com.mixdj.studio.core.StudioTab
import com.mixdj.studio.core.TrackAnalysis
import com.mixdj.studio.core.fromNative
import com.mixdj.studio.core.renderWithProFx
import com.mixdj.studio.core.t
import com.mixdj.studio.data.MediaLibraryScanner
import com.mixdj.studio.data.PermissionsHelper
import com.mixdj.studio.data.StudioPrefs
import com.mixdj.studio.ui.screens.HomeScreen
import com.mixdj.studio.ui.screens.LibraryScreen
import com.mixdj.studio.ui.screens.MixerScreen
import com.mixdj.studio.ui.screens.SettingsScreen
import com.mixdj.studio.ui.screens.StudioScreen
import com.mixdj.studio.ui.theme.LocalStudioAccent
import com.mixdj.studio.ui.theme.MixDjStudioTheme
import com.mixdj.studio.ui.theme.StudioColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {

    private lateinit var prefs: StudioPrefs
    private val studioPlayer = PcmPlayer()
    private val dualDeck = DualDeckPlayer()

    // Decoded PCM buffers held off Compose snapshot state for zero-overhead performance
    @Volatile private var origPcm: ShortArray? = null
    @Volatile private var procPcm: ShortArray? = null
    @Volatile private var sampleRate: Int = 44100
    @Volatile private var currentTrackUri: String = ""

    // Observable UI state
    private var activeTab by mutableStateOf(StudioTab.HOME)
    private var studioSubTab by mutableStateOf(StudioSubTab.PRESETS)
    private var lang by mutableStateOf(AppLanguage.AR)
    private var accentTheme by mutableStateOf(AppAccent.CYBER_CRIMSON)
    private var hasAudioPerm by mutableStateOf(false)

    // Library state
    private var libraryTracks by mutableStateOf<List<AudioTrackItem>>(emptyList())
    private var libraryQuery by mutableStateOf("")
    private var librarySort by mutableStateOf(LibrarySort.RECENT)
    private var scanningLibrary by mutableStateOf(false)
    private var recents by mutableStateOf<List<RecentProject>>(emptyList())
    private var customPresets by mutableStateOf<List<StudioPreset>>(emptyList())

    // Studio state
    private var trackLoaded by mutableStateOf(false)
    private var trackTitle by mutableStateOf("")
    private var analysis by mutableStateOf<TrackAnalysis?>(null)
    private var recommendedPreset by mutableStateOf<StudioPreset?>(null)
    private var origPeaks by mutableStateOf(FloatArray(0))
    private var procPeaks by mutableStateOf(FloatArray(0))
    private var selectedPreset by mutableStateOf(Presets.BUILT_IN.first())
    private var intensity by mutableFloatStateOf(0.85f)
    private var fxParams by mutableStateOf(Presets.blendWithOriginal(Presets.BUILT_IN.first().params, 0.85f))
    private var showAfter by mutableStateOf(false)
    private var hasProcessed by mutableStateOf(false)
    private var busy by mutableStateOf(false)
    private var busyText by mutableStateOf("")
    private var progress by mutableFloatStateOf(0f)

    // Loop & playback state
    private var loopEnabled by mutableStateOf(false)
    private var loopStart by mutableFloatStateOf(0f)
    private var loopEnd by mutableFloatStateOf(1f)
    private var studioPlaying by mutableStateOf(false)
    private var studioPosFrac by mutableFloatStateOf(0f)
    private var studioCurMs by mutableLongStateOf(0L)
    private var studioTotMs by mutableLongStateOf(0L)
    private var studioPeakL by mutableFloatStateOf(0f)
    private var studioPeakR by mutableFloatStateOf(0f)
    private var spectrumBands by mutableStateOf(FloatArray(32))

    // Export state
    private var exportFormat by mutableStateOf(ExportFormat.WAV)
    private var exportFileName by mutableStateOf("MIX_DJ_EXPORT")
    private var exportStatus by mutableStateOf("")
    private var maxDecodeSec by mutableIntStateOf(480)
    private var autoAnalyze by mutableStateOf(true)

    // Mixer state
    private var deckA by mutableStateOf(DeckState(label = "A"))
    private var deckB by mutableStateOf(DeckState(label = "B"))
    private var rotA by mutableFloatStateOf(0f)
    private var rotB by mutableFloatStateOf(0f)
    private var crossfader by mutableFloatStateOf(0.5f)
    private var masterPeakL by mutableFloatStateOf(0f)
    private var masterPeakR by mutableFloatStateOf(0f)
    private var mixExportStatus by mutableStateOf("")
    private var autoFadeJob: Job? = null

    private val snackbarHostState = SnackbarHostState()

    // Pending SAF picker target
    private enum class PickTarget { STUDIO, DECK_A, DECK_B }
    private var pendingPickTarget = PickTarget.STUDIO

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasAudioPerm = granted
        if (granted) {
            showMessage(t(lang, "تم منح إذن الوصول للصوتيات بنجاح!", "Audio permission granted!"))
            refreshLibrary()
        } else {
            showMessage(t(lang, "تم رفض الإذن. يمكنك تفعيله من الإعدادات أو استخدام زر تصفح الملفات.", "Permission denied. Enable it in Settings or use File Browser."))
        }
    }

    private val openDocLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val title = queryDisplayName(uri)
            when (pendingPickTarget) {
                PickTarget.STUDIO -> loadTrackToStudio(uri, title)
                PickTarget.DECK_A -> loadTrackToDeck(isDeckA = true, uri = uri, title = title)
                PickTarget.DECK_B -> loadTrackToDeck(isDeckA = false, uri = uri, title = title)
            }
        }
    }

    private val createDocLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("*/*")
    ) { uri ->
        if (uri != null) exportStudioToUri(uri)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = StudioPrefs(this)
        lang = prefs.language
        accentTheme = prefs.accent
        exportFormat = prefs.exportFormat
        maxDecodeSec = prefs.maxDecodeSeconds
        autoAnalyze = prefs.autoAnalyze
        recents = prefs.loadRecentProjects()
        customPresets = prefs.loadCustomPresets()
        hasAudioPerm = PermissionsHelper.hasAudioPermission(this)
        if (hasAudioPerm) refreshLibrary()

        // Handle external audio file opened via "Open With MIX DJ STUDIO"
        handleIncomingIntent(intent)

        setContent {
            MixDjStudioTheme(accent = accentTheme) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    val accent = LocalStudioAccent.current
                    val scope = rememberCoroutineScope()

                    // Live audio telemetry & spectrum polling loop (~30 fps)
                    LaunchedEffect(Unit) {
                        var specTick = 0
                        while (true) {
                            studioPlaying = studioPlayer.isPlaying
                            studioPosFrac = studioPlayer.positionFraction
                            studioCurMs = studioPlayer.currentMs
                            studioTotMs = studioPlayer.totalMs
                            studioPeakL = studioPlayer.currentPeakL
                            studioPeakR = studioPlayer.currentPeakR

                            if (studioPlaying && ++specTick % 2 == 0) {
                                val win = studioPlayer.readWindowStereo(1024)
                                if (win.size >= 128) {
                                    spectrumBands = runCatching {
                                        NativeDsp.computeSpectrum(win, studioPlayer.currentSampleRate, 32)
                                    }.getOrElse { FloatArray(32) }
                                }
                            } else if (!studioPlaying) {
                                // Smooth decay to resting floor
                                val prev = spectrumBands
                                var anyNonZero = false
                                val decayed = FloatArray(prev.size) { i ->
                                    val nv = prev[i] * 0.84f
                                    if (nv > 0.01f) anyNonZero = true
                                    if (nv < 0.01f) 0f else nv
                                }
                                if (anyNonZero) spectrumBands = decayed
                            }

                            // Sync Dual-Deck DJ UI telemetry
                            val da = dualDeck.deckA
                            val db = dualDeck.deckB
                            if (deckA.loaded || da.playing) {
                                deckA = deckA.copy(
                                    playing = da.playing,
                                    positionFraction = da.fraction,
                                    currentMs = da.currentMs,
                                    totalMs = da.totalMs,
                                    peakLevel = da.peak,
                                )
                                if (da.playing) rotA = (rotA + 2.6f * da.pitchRate) % 360f
                            }
                            if (deckB.loaded || db.playing) {
                                deckB = deckB.copy(
                                    playing = db.playing,
                                    positionFraction = db.fraction,
                                    currentMs = db.currentMs,
                                    totalMs = db.totalMs,
                                    peakLevel = db.peak,
                                )
                                if (db.playing) rotB = (rotB + 2.6f * db.pitchRate) % 360f
                            }
                            masterPeakL = dualDeck.masterPeakL
                            masterPeakR = dualDeck.masterPeakR

                            delay(33L)
                        }
                    }

                    Scaffold(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(StudioColors.Void)
                            .statusBarsPadding()
                            .navigationBarsPadding(),
                        containerColor = StudioColors.Void,
                        snackbarHost = {
                            SnackbarHost(hostState = snackbarHostState) { data ->
                                Snackbar(
                                    snackbarData = data,
                                    containerColor = StudioColors.CardElevated,
                                    contentColor = StudioColors.TextPrimary,
                                    shape = RoundedCornerShape(12.dp),
                                )
                            }
                        },
                        topBar = {
                            StudioTopBar(
                                hasPermission = hasAudioPerm,
                                playing = studioPlaying || deckA.playing || deckB.playing,
                                accentColor = accent.secondary,
                                onPickFile = {
                                    pendingPickTarget = PickTarget.STUDIO
                                    openDocLauncher.launch(arrayOf("audio/*"))
                                },
                            )
                        },
                        bottomBar = {
                            StudioBottomNav(
                                activeTab = activeTab,
                                lang = lang,
                                onSelect = { activeTab = it },
                            )
                        },
                    ) { innerPadding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding),
                        ) {
                            when (activeTab) {
                                StudioTab.HOME -> HomeScreen(
                                    lang = lang,
                                    hasAudioPermission = hasAudioPerm,
                                    permissionName = PermissionsHelper.audioPermissionLabel,
                                    trackLoaded = trackLoaded,
                                    trackTitle = trackTitle,
                                    recents = recents,
                                    onRequestPermission = { permissionLauncher.launch(PermissionsHelper.audioPermission) },
                                    onOpenSettings = { PermissionsHelper.openAppSettings(this@MainActivity) },
                                    onPickFile = {
                                        pendingPickTarget = PickTarget.STUDIO
                                        openDocLauncher.launch(arrayOf("audio/*"))
                                    },
                                    onOpenLibrary = {
                                        activeTab = StudioTab.LIBRARY
                                        if (hasAudioPerm && libraryTracks.isEmpty()) refreshLibrary()
                                    },
                                    onOpenStudio = { activeTab = StudioTab.STUDIO },
                                    onOpenMixer = { activeTab = StudioTab.MIXER },
                                    onLaunchPreset = { p ->
                                        selectedPreset = p
                                        fxParams = Presets.blendWithOriginal(p.params, intensity)
                                        if (trackLoaded) {
                                            activeTab = StudioTab.STUDIO
                                            studioSubTab = StudioSubTab.PRESETS
                                            renderStudioFx()
                                        } else {
                                            pendingPickTarget = PickTarget.STUDIO
                                            openDocLauncher.launch(arrayOf("audio/*"))
                                        }
                                    },
                                    onOpenRecent = { r ->
                                        loadTrackToStudio(Uri.parse(r.uri), r.title)
                                    },
                                )

                                StudioTab.LIBRARY -> LibraryScreen(
                                    lang = lang,
                                    hasPermission = hasAudioPerm,
                                    permissionName = PermissionsHelper.audioPermissionLabel,
                                    tracks = libraryTracks,
                                    query = libraryQuery,
                                    sort = librarySort,
                                    scanning = scanningLibrary,
                                    onQueryChange = {
                                        libraryQuery = it
                                        refreshLibrary()
                                    },
                                    onSortChange = {
                                        librarySort = it
                                        refreshLibrary()
                                    },
                                    onRefresh = { refreshLibrary() },
                                    onRequestPermission = { permissionLauncher.launch(PermissionsHelper.audioPermission) },
                                    onOpenSettings = { PermissionsHelper.openAppSettings(this@MainActivity) },
                                    onBrowseSystemFile = {
                                        pendingPickTarget = PickTarget.STUDIO
                                        openDocLauncher.launch(arrayOf("audio/*"))
                                    },
                                    onLoadToStudio = { tr ->
                                        loadTrackToStudio(Uri.parse(tr.uri), tr.title)
                                    },
                                    onLoadToDeckA = { tr ->
                                        loadTrackToDeck(true, Uri.parse(tr.uri), tr.title)
                                        activeTab = StudioTab.MIXER
                                    },
                                    onLoadToDeckB = { tr ->
                                        loadTrackToDeck(false, Uri.parse(tr.uri), tr.title)
                                        activeTab = StudioTab.MIXER
                                    },
                                )

                                StudioTab.STUDIO -> StudioScreen(
                                    lang = lang,
                                    trackLoaded = trackLoaded,
                                    trackTitle = trackTitle,
                                    analysis = analysis,
                                    recommendedPreset = recommendedPreset,
                                    peaks = if (showAfter && procPeaks.isNotEmpty()) procPeaks else origPeaks,
                                    spectrumBands = spectrumBands,
                                    peakL = studioPeakL,
                                    peakR = studioPeakR,
                                    isPlaying = studioPlaying,
                                    playPosFrac = studioPosFrac,
                                    currentMs = studioCurMs,
                                    totalMs = studioTotMs,
                                    loopEnabled = loopEnabled,
                                    loopStart = loopStart,
                                    loopEnd = loopEnd,
                                    showAfter = showAfter,
                                    hasProcessed = hasProcessed,
                                    busy = busy,
                                    busyText = busyText,
                                    progress = progress,
                                    selectedPreset = selectedPreset,
                                    customPresets = customPresets,
                                    intensity = intensity,
                                    params = fxParams,
                                    subTab = studioSubTab,
                                    exportFormat = exportFormat,
                                    exportFileName = exportFileName,
                                    exportStatus = exportStatus,
                                    onPickFile = {
                                        pendingPickTarget = PickTarget.STUDIO
                                        openDocLauncher.launch(arrayOf("audio/*"))
                                    },
                                    onOpenLibrary = { activeTab = StudioTab.LIBRARY },
                                    onSubTabChange = { studioSubTab = it },
                                    onTogglePlay = {
                                        if (studioPlayer.isPlaying) {
                                            studioPlayer.pause()
                                        } else {
                                            dualDeck.deckA.playing = false
                                            dualDeck.deckB.playing = false
                                            studioPlayer.play()
                                        }
                                    },
                                    onSeekFrac = { studioPlayer.seekFraction(it) },
                                    onSeekDeltaMs = { studioPlayer.seekDeltaMs(it) },
                                    onSetLoopIn = {
                                        loopStart = studioPlayer.positionFraction
                                        if (loopEnd <= loopStart + 0.02f) loopEnd = (loopStart + 0.15f).coerceAtMost(1f)
                                        loopEnabled = true
                                        studioPlayer.setLoop(true, loopStart, loopEnd)
                                    },
                                    onSetLoopOut = {
                                        loopEnd = studioPlayer.positionFraction.coerceAtLeast(loopStart + 0.03f)
                                        loopEnabled = true
                                        studioPlayer.setLoop(true, loopStart, loopEnd)
                                    },
                                    onToggleLoop = {
                                        loopEnabled = !loopEnabled
                                        studioPlayer.setLoop(loopEnabled, loopStart, loopEnd)
                                    },
                                    onToggleAfter = { after ->
                                        val target = if (after) procPcm else origPcm
                                        if (target != null) {
                                            val frac = studioPlayer.positionFraction
                                            showAfter = after
                                            studioPlayer.load(target, sampleRate, keepFraction = frac)
                                        }
                                    },
                                    onSelectPreset = { p ->
                                        selectedPreset = p
                                        fxParams = Presets.blendWithOriginal(p.params, intensity)
                                        exportFileName = "${trackTitle.substringBeforeLast(".")}_${p.id}".take(48)
                                    },
                                    onIntensityChange = { k ->
                                        intensity = k
                                        fxParams = Presets.blendWithOriginal(selectedPreset.params, k)
                                    },
                                    onParamsChange = { fxParams = it },
                                    onApplyRender = { renderStudioFx() },
                                    onResetFx = {
                                        fxParams = ProFxParams(rate = 1.0, wet = 0f, bassDb = 0.0, trebleDb = 0.0, compAmount = 0f)
                                        showAfter = false
                                        origPcm?.let { studioPlayer.load(it, sampleRate, keepFraction = studioPlayer.positionFraction) }
                                    },
                                    onSaveCustomPreset = { name ->
                                        val cp = StudioPreset(
                                            id = "custom_${System.currentTimeMillis()}",
                                            nameEn = name,
                                            nameAr = name,
                                            tag = "CUSTOM",
                                            descriptionEn = "Saved studio preset",
                                            descriptionAr = "بريست محفوظ",
                                            params = fxParams,
                                            isCustom = true,
                                        )
                                        val updated = listOf(cp) + customPresets
                                        customPresets = updated
                                        prefs.saveCustomPresets(updated)
                                        showMessage(t(lang, "تم حفظ البريست \"$name\"", "Saved preset \"$name\""))
                                    },
                                    onDeleteCustomPreset = { id ->
                                        val updated = customPresets.filterNot { it.id == id }
                                        customPresets = updated
                                        prefs.saveCustomPresets(updated)
                                    },
                                    onExportFormatChange = {
                                        exportFormat = it
                                        prefs.exportFormat = it
                                    },
                                    onExportFileNameChange = { exportFileName = it },
                                    onExportToMusic = { exportStudioToMusic() },
                                    onExportToFolder = {
                                        val ext = exportFormat.ext
                                        createDocLauncher.launch("${exportFileName.ifBlank { "MIX_DJ_EXPORT" }}.$ext")
                                    },
                                    onShareExport = { shareStudioExport() },
                                )

                                StudioTab.MIXER -> MixerScreen(
                                    lang = lang,
                                    deckA = deckA,
                                    deckB = deckB,
                                    rotA = rotA,
                                    rotB = rotB,
                                    crossfader = crossfader,
                                    masterPeakL = masterPeakL,
                                    masterPeakR = masterPeakR,
                                    busy = busy,
                                    mixExportStatus = mixExportStatus,
                                    onLoadDeckA = {
                                        pendingPickTarget = PickTarget.DECK_A
                                        openDocLauncher.launch(arrayOf("audio/*"))
                                    },
                                    onLoadDeckB = {
                                        pendingPickTarget = PickTarget.DECK_B
                                        openDocLauncher.launch(arrayOf("audio/*"))
                                    },
                                    onTogglePlayA = {
                                        dualDeck.ensureEngineStarted()
                                        if (!dualDeck.deckA.playing) studioPlayer.pause()
                                        dualDeck.deckA.playing = !dualDeck.deckA.playing
                                    },
                                    onTogglePlayB = {
                                        dualDeck.ensureEngineStarted()
                                        if (!dualDeck.deckB.playing) studioPlayer.pause()
                                        dualDeck.deckB.playing = !dualDeck.deckB.playing
                                    },
                                    onSeekA = { dualDeck.deckA.seekFraction(it) },
                                    onSeekB = { dualDeck.deckB.seekFraction(it) },
                                    onCueA = { dualDeck.deckA.jumpToCue() },
                                    onCueB = { dualDeck.deckB.jumpToCue() },
                                    onSyncA = {
                                        if (deckA.detectedBpm > 0 && deckB.effectiveBpm > 0) {
                                            val target = (deckB.effectiveBpm / deckA.detectedBpm).toFloat().coerceIn(0.75f, 1.25f)
                                            dualDeck.deckA.pitchRate = target
                                            deckA = deckA.copy(pitchRate = target)
                                        }
                                    },
                                    onSyncB = {
                                        if (deckB.detectedBpm > 0 && deckA.effectiveBpm > 0) {
                                            val target = (deckA.effectiveBpm / deckB.detectedBpm).toFloat().coerceIn(0.75f, 1.25f)
                                            dualDeck.deckB.pitchRate = target
                                            deckB = deckB.copy(pitchRate = target)
                                        }
                                    },
                                    onDeckAChange = { pitch, vol, lo, mid, hi, loK, midK, hiK ->
                                        val d = dualDeck.deckA
                                        var s = deckA
                                        pitch?.let { d.pitchRate = it; s = s.copy(pitchRate = it) }
                                        vol?.let { d.volume = it; s = s.copy(volume = it) }
                                        lo?.let { d.lowDb = it; s = s.copy(eqLowDb = it) }
                                        mid?.let { d.midDb = it; s = s.copy(eqMidDb = it) }
                                        hi?.let { d.highDb = it; s = s.copy(eqHighDb = it) }
                                        loK?.let { d.lowKill = it; s = s.copy(lowKill = it) }
                                        midK?.let { d.midKill = it; s = s.copy(midKill = it) }
                                        hiK?.let { d.highKill = it; s = s.copy(highKill = it) }
                                        deckA = s
                                    },
                                    onDeckBChange = { pitch, vol, lo, mid, hi, loK, midK, hiK ->
                                        val d = dualDeck.deckB
                                        var s = deckB
                                        pitch?.let { d.pitchRate = it; s = s.copy(pitchRate = it) }
                                        vol?.let { d.volume = it; s = s.copy(volume = it) }
                                        lo?.let { d.lowDb = it; s = s.copy(eqLowDb = it) }
                                        mid?.let { d.midDb = it; s = s.copy(eqMidDb = it) }
                                        hi?.let { d.highDb = it; s = s.copy(eqHighDb = it) }
                                        loK?.let { d.lowKill = it; s = s.copy(lowKill = it) }
                                        midK?.let { d.midKill = it; s = s.copy(midKill = it) }
                                        hiK?.let { d.highKill = it; s = s.copy(highKill = it) }
                                        deckB = s
                                    },
                                    onCrossfaderChange = { v ->
                                        autoFadeJob?.cancel()
                                        crossfader = v
                                        dualDeck.crossfader = v
                                    },
                                    onAutoFadeToA = {
                                        autoFadeJob?.cancel()
                                        autoFadeJob = scope.launch {
                                            val start = crossfader
                                            val steps = 40
                                            for (i in 1..steps) {
                                                val nv = start + (0f - start) * (i / steps.toFloat())
                                                crossfader = nv; dualDeck.crossfader = nv
                                                delay(100L)
                                            }
                                        }
                                    },
                                    onAutoFadeToB = {
                                        autoFadeJob?.cancel()
                                        autoFadeJob = scope.launch {
                                            val start = crossfader
                                            val steps = 40
                                            for (i in 1..steps) {
                                                val nv = start + (1f - start) * (i / steps.toFloat())
                                                crossfader = nv; dualDeck.crossfader = nv
                                                delay(100L)
                                            }
                                        }
                                    },
                                    onExportCrossfadeMix = { exportCrossfadeMix() },
                                )

                                StudioTab.SETTINGS -> SettingsScreen(
                                    lang = lang,
                                    accentTheme = accentTheme,
                                    hasAudioPermission = hasAudioPerm,
                                    permissionName = PermissionsHelper.audioPermissionLabel,
                                    defaultExportFormat = exportFormat,
                                    maxDecodeSec = maxDecodeSec,
                                    autoAnalyze = autoAnalyze,
                                    customPresets = customPresets,
                                    onLanguageChange = {
                                        lang = it
                                        prefs.language = it
                                    },
                                    onAccentChange = {
                                        accentTheme = it
                                        prefs.accent = it
                                    },
                                    onRequestPermission = { permissionLauncher.launch(PermissionsHelper.audioPermission) },
                                    onOpenAppSettings = { PermissionsHelper.openAppSettings(this@MainActivity) },
                                    onExportFormatChange = {
                                        exportFormat = it
                                        prefs.exportFormat = it
                                    },
                                    onMaxDecodeChange = {
                                        maxDecodeSec = it
                                        prefs.maxDecodeSeconds = it
                                    },
                                    onAutoAnalyzeChange = {
                                        autoAnalyze = it
                                        prefs.autoAnalyze = it
                                    },
                                    onDeleteCustomPreset = { id ->
                                        val updated = customPresets.filterNot { it.id == id }
                                        customPresets = updated
                                        prefs.saveCustomPresets(updated)
                                    },
                                    onClearRecents = {
                                        prefs.clearRecents()
                                        recents = emptyList()
                                        showMessage(t(lang, "تم مسح السجل", "History cleared"))
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        val nowGranted = PermissionsHelper.hasAudioPermission(this)
        if (nowGranted != hasAudioPerm) {
            hasAudioPerm = nowGranted
            if (nowGranted) refreshLibrary()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_VIEW) {
            val uri = intent.data ?: return
            loadTrackToStudio(uri, queryDisplayName(uri))
        }
    }

    private fun refreshLibrary() {
        if (!PermissionsHelper.hasAudioPermission(this)) return
        scanningLibrary = true
        val q = libraryQuery
        val s = librarySort
        lifecycleScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching { MediaLibraryScanner.scan(this@MainActivity, q, s) }.getOrDefault(emptyList())
            }
            libraryTracks = result
            scanningLibrary = false
        }
    }

    private fun loadTrackToStudio(uri: Uri, title: String) {
        studioPlayer.stop()
        busy = true
        busyText = t(lang, "جاري فك تشفير الملف الصوتي...", "Decoding audio file...")
        progress = 0f
        exportStatus = ""
        activeTab = StudioTab.STUDIO

        lifecycleScope.launch {
            try {
                val decoded = withContext(Dispatchers.IO) {
                    AudioDecoder.decode(this@MainActivity, uri, title, maxSeconds = maxDecodeSec) { p ->
                        progress = p * 0.7f
                    }
                }
                origPcm = decoded.pcm
                procPcm = null
                sampleRate = decoded.sampleRate
                currentTrackUri = uri.toString()
                trackTitle = decoded.title
                exportFileName = "${decoded.title.substringBeforeLast(".")}_MIX_DJ".take(48)
                hasProcessed = false
                showAfter = false
                trackLoaded = true
                origPeaks = withContext(Dispatchers.Default) { AudioDecoder.buildPeaks(decoded.pcm, 200) }
                procPeaks = FloatArray(0)
                studioPlayer.load(decoded.pcm, decoded.sampleRate, keepFraction = 0f)

                var detected: TrackAnalysis? = null
                if (autoAnalyze) {
                    busyText = t(lang, "جاري تحليل BPM والمقام والطاقة...", "Analyzing BPM, Key & Energy...")
                    progress = 0.85f
                    detected = withContext(Dispatchers.Default) {
                        TrackAnalysis.fromNative(NativeDsp.analyze(decoded.pcm, decoded.sampleRate))
                    }
                    analysis = detected
                    val rec = Presets.recommendFor(detected)
                    recommendedPreset = rec
                    selectedPreset = rec
                    fxParams = Presets.blendWithOriginal(rec.params, intensity)
                }

                prefs.pushRecentProject(
                    RecentProject(
                        uri = uri.toString(),
                        title = decoded.title,
                        presetName = selectedPreset.nameEn,
                        bpm = detected?.bpm ?: 0.0,
                        keyName = detected?.camelotCode ?: "—",
                        durationSec = decoded.pcm.size / 2.0 / decoded.sampleRate,
                        timestampMs = System.currentTimeMillis(),
                    )
                )
                recents = prefs.loadRecentProjects()
                progress = 1f
                showMessage(t(lang, "تم فتح \"${decoded.title}\" بنجاح", "Loaded \"${decoded.title}\""))
            } catch (t: Throwable) {
                showMessage("Error: ${t.message ?: "Unable to decode audio"}")
            } finally {
                busy = false
            }
        }
    }

    private fun loadTrackToDeck(isDeckA: Boolean, uri: Uri, title: String) {
        dualDeck.ensureEngineStarted()
        busy = true
        busyText = t(lang, "جاري تحميل التراك إلى Deck ${if (isDeckA) "A" else "B"}...", "Loading Deck ${if (isDeckA) "A" else "B"}...")
        lifecycleScope.launch {
            try {
                val decoded = withContext(Dispatchers.IO) {
                    AudioDecoder.decode(this@MainActivity, uri, title, maxSeconds = maxDecodeSec)
                }
                val bpm = withContext(Dispatchers.Default) {
                    runCatching { TrackAnalysis.fromNative(NativeDsp.analyze(decoded.pcm, decoded.sampleRate)).bpm }.getOrDefault(0.0)
                }
                if (isDeckA) {
                    dualDeck.deckA.load(decoded.pcm, decoded.sampleRate)
                    deckA = DeckState(label = "A", trackTitle = title, uri = uri.toString(), loaded = true, detectedBpm = bpm, totalMs = dualDeck.deckA.totalMs)
                } else {
                    dualDeck.deckB.load(decoded.pcm, decoded.sampleRate)
                    deckB = DeckState(label = "B", trackTitle = title, uri = uri.toString(), loaded = true, detectedBpm = bpm, totalMs = dualDeck.deckB.totalMs)
                }
                showMessage(t(lang, "تم التحميل على Deck ${if (isDeckA) "A" else "B"}", "Loaded Deck ${if (isDeckA) "A" else "B"}"))
            } catch (e: Throwable) {
                showMessage("Deck error: ${e.message}")
            } finally {
                busy = false
            }
        }
    }

    private fun renderStudioFx() {
        val raw = origPcm ?: return
        val sr = sampleRate
        val p = fxParams
        val frac = studioPlayer.positionFraction
        busy = true
        busyText = t(lang, "جاري المعالجة عبر محرك C++17 DSP...", "Rendering C++17 DSP FX chain...")
        progress = 0f
        exportStatus = ""
        lifecycleScope.launch {
            try {
                val rendered = withContext(Dispatchers.Default) {
                    renderWithProFx(raw, sr, p)
                }
                val peaks = withContext(Dispatchers.Default) {
                    AudioDecoder.buildPeaks(rendered, 200)
                }
                procPcm = rendered
                procPeaks = peaks
                hasProcessed = true
                showAfter = true
                studioPlayer.load(rendered, sr, keepFraction = frac)
                showMessage(t(lang, "تم تطبيق المؤثرات بنجاح!", "FX chain rendered!"))
            } catch (e: Throwable) {
                showMessage("Render error: ${e.message}")
            } finally {
                busy = false
            }
        }
    }

    private fun activeExportPcm(): ShortArray? = procPcm ?: origPcm

    private fun exportStudioToMusic() {
        val data = activeExportPcm() ?: return
        val sr = sampleRate
        val name = exportFileName.ifBlank { "MIX_DJ_EXPORT" }
        val fmt = exportFormat
        busy = true
        busyText = t(lang, "جاري حفظ الملف (${fmt.ext.uppercase()}) في Music...", "Saving ${fmt.ext.uppercase()} to Music library...")
        progress = 0f
        lifecycleScope.launch {
            try {
                val (_, savedName) = withContext(Dispatchers.IO) {
                    AudioExporter.saveToMusicLibrary(this@MainActivity, data, sr, name, fmt) { p -> progress = p }
                }
                exportStatus = t(lang, "تم الحفظ: Music/MIX DJ STUDIO/$savedName", "Saved: Music/MIX DJ STUDIO/$savedName")
                showMessage(exportStatus)
                if (hasAudioPerm) refreshLibrary()
            } catch (e: Throwable) {
                showMessage("Export failed: ${e.message}")
            } finally {
                busy = false
            }
        }
    }

    private fun exportStudioToUri(destUri: Uri) {
        val data = activeExportPcm() ?: return
        val sr = sampleRate
        val fmt = exportFormat
        busy = true
        busyText = t(lang, "جاري التصدير إلى المجلد المختار...", "Exporting to selected folder...")
        progress = 0f
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    AudioExporter.exportToUri(this@MainActivity, destUri, data, sr, fmt) { p -> progress = p }
                }
                exportStatus = t(lang, "تم التصدير بنجاح!", "Export completed!")
                showMessage(exportStatus)
            } catch (e: Throwable) {
                showMessage("Export failed: ${e.message}")
            } finally {
                busy = false
            }
        }
    }

    private fun shareStudioExport() {
        val data = activeExportPcm() ?: return
        val sr = sampleRate
        val name = exportFileName.ifBlank { "MIX_DJ_EXPORT" }
        val fmt = exportFormat
        busy = true
        busyText = t(lang, "جاري تجهيز الملف للمشاركة...", "Preparing file to share...")
        lifecycleScope.launch {
            try {
                val shareUri = withContext(Dispatchers.IO) {
                    AudioExporter.createShareUri(this@MainActivity, data, sr, name, fmt)
                }
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = fmt.mime
                    putExtra(Intent.EXTRA_STREAM, shareUri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                startActivity(Intent.createChooser(shareIntent, "Share Audio"))
            } catch (e: Throwable) {
                showMessage("Share error: ${e.message}")
            } finally {
                busy = false
            }
        }
    }

    private fun exportCrossfadeMix() {
        val a = dualDeck.deckA.pcm
        val b = dualDeck.deckB.pcm
        if (a.isEmpty() || b.isEmpty()) return
        busy = true
        busyText = t(lang, "جاري دمج Deck A مع Deck B عبر C++...", "Blending Deck A & B in C++...")
        mixExportStatus = ""
        lifecycleScope.launch {
            try {
                val mixed = withContext(Dispatchers.Default) {
                    NativeDsp.renderCrossfadeMix(a, b, dualDeck.deckA.srcSr, 8.0)
                }
                val name = "MIX_${deckA.trackTitle.take(12)}_X_${deckB.trackTitle.take(12)}"
                val (_, savedName) = withContext(Dispatchers.IO) {
                    AudioExporter.saveToMusicLibrary(this@MainActivity, mixed, dualDeck.deckA.srcSr, name, exportFormat)
                }
                mixExportStatus = t(lang, "تم حفظ الميكس: Music/MIX DJ STUDIO/$savedName", "Saved mix: Music/MIX DJ STUDIO/$savedName")
                showMessage(mixExportStatus)
            } catch (e: Throwable) {
                showMessage("Mix export error: ${e.message}")
            } finally {
                busy = false
            }
        }
    }

    private fun queryDisplayName(uri: Uri): String {
        return runCatching {
            contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull() ?: uri.lastPathSegment?.substringAfterLast('/') ?: "Audio Track"
    }

    private fun showMessage(msg: String) {
        lifecycleScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
        }
    }

    override fun onDestroy() {
        autoFadeJob?.cancel()
        studioPlayer.release()
        dualDeck.release()
        super.onDestroy()
    }
}

@Composable
private fun StudioTopBar(
    hasPermission: Boolean,
    playing: Boolean,
    accentColor: Color,
    onPickFile: () -> Unit,
) {
    val accent = LocalStudioAccent.current
    Surface(
        color = StudioColors.Surface,
        border = BorderStroke(0.dp, Color.Transparent),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = R.drawable.mix_dj_art),
                    contentDescription = "MIX DJ",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .border(1.5.dp, if (playing) accentColor else accent.primary, CircleShape),
                )
                Spacer(Modifier.width(10.dp))
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("MIX DJ", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                        Spacer(Modifier.width(5.dp))
                        Text("PRO", color = accentColor, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, fontFamily = FontFamily.Monospace)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Box(
                            Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(if (hasPermission) StudioColors.Success else StudioColors.Warning),
                        )
                        Text(
                            if (hasPermission) "DSP READY • STORAGE OK" else "DSP READY • GRANT STORAGE",
                            color = StudioColors.TextMuted,
                            fontSize = 8.5.sp,
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 0.6.sp,
                        )
                    }
                }
            }
            IconButton(
                onClick = onPickFile,
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(StudioColors.Card)
                    .border(1.dp, StudioColors.Border, RoundedCornerShape(10.dp)),
            ) {
                Icon(Icons.Rounded.FolderOpen, contentDescription = "Open File", tint = accentColor, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun StudioBottomNav(
    activeTab: StudioTab,
    lang: AppLanguage,
    onSelect: (StudioTab) -> Unit,
) {
    val accent = LocalStudioAccent.current
    val items: List<Triple<StudioTab, String, ImageVector>> = listOf(
        Triple(StudioTab.HOME, t(lang, "الرئيسية", "Home"), Icons.Rounded.Home),
        Triple(StudioTab.LIBRARY, t(lang, "المكتبة", "Library"), Icons.Rounded.LibraryMusic),
        Triple(StudioTab.STUDIO, t(lang, "الأستوديو", "Studio"), Icons.Rounded.GraphicEq),
        Triple(StudioTab.MIXER, t(lang, "الخلاط", "DJ Mixer"), Icons.Rounded.Album),
        Triple(StudioTab.SETTINGS, t(lang, "الإعدادات", "Settings"), Icons.Rounded.Settings),
    )
    Surface(
        color = StudioColors.Surface,
        border = BorderStroke(1.dp, StudioColors.BorderSoft),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(62.dp)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceAround,
        ) {
            items.forEach { (tab, label, icon) ->
                val sel = activeTab == tab
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelect(tab) }
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        icon,
                        contentDescription = label,
                        tint = if (sel) accent.secondary else StudioColors.TextMuted,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        label,
                        color = if (sel) accent.secondary else StudioColors.TextMuted,
                        fontSize = 10.sp,
                        fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
