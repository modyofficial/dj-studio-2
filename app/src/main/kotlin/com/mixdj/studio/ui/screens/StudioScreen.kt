package com.mixdj.studio.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Forward5
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Loop
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay5
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mixdj.studio.R
import com.mixdj.studio.core.AppLanguage
import com.mixdj.studio.core.ExportFormat
import com.mixdj.studio.core.Presets
import com.mixdj.studio.core.ProFxParams
import com.mixdj.studio.core.StudioPreset
import com.mixdj.studio.core.StudioSubTab
import com.mixdj.studio.core.TrackAnalysis
import com.mixdj.studio.core.formatTimeMs
import com.mixdj.studio.core.t
import com.mixdj.studio.ui.components.EqResponseCurveCanvas
import com.mixdj.studio.ui.components.GlassCard
import com.mixdj.studio.ui.components.InteractiveWaveform
import com.mixdj.studio.ui.components.MetricPill
import com.mixdj.studio.ui.components.ProSliderRow
import com.mixdj.studio.ui.components.SpectrumAnalyzerBar
import com.mixdj.studio.ui.components.StereoVuMeter
import com.mixdj.studio.ui.components.StudioSwitchRow
import com.mixdj.studio.ui.components.TagBadge
import com.mixdj.studio.ui.theme.LocalStudioAccent
import com.mixdj.studio.ui.theme.StudioColors

@Composable
fun StudioScreen(
    lang: AppLanguage,
    trackLoaded: Boolean,
    trackTitle: String,
    analysis: TrackAnalysis?,
    recommendedPreset: StudioPreset?,
    peaks: FloatArray,
    spectrumBands: FloatArray,
    peakL: Float,
    peakR: Float,
    isPlaying: Boolean,
    playPosFrac: Float,
    currentMs: Long,
    totalMs: Long,
    loopEnabled: Boolean,
    loopStart: Float,
    loopEnd: Float,
    showAfter: Boolean,
    hasProcessed: Boolean,
    busy: Boolean,
    busyText: String,
    progress: Float,
    selectedPreset: StudioPreset,
    customPresets: List<StudioPreset>,
    intensity: Float,
    params: ProFxParams,
    subTab: StudioSubTab,
    exportFormat: ExportFormat,
    exportFileName: String,
    exportStatus: String,
    onPickFile: () -> Unit,
    onOpenLibrary: () -> Unit,
    onSubTabChange: (StudioSubTab) -> Unit,
    onTogglePlay: () -> Unit,
    onSeekFrac: (Float) -> Unit,
    onSeekDeltaMs: (Long) -> Unit,
    onSetLoopIn: () -> Unit,
    onSetLoopOut: () -> Unit,
    onToggleLoop: () -> Unit,
    onToggleAfter: (Boolean) -> Unit,
    onSelectPreset: (StudioPreset) -> Unit,
    onIntensityChange: (Float) -> Unit,
    onParamsChange: (ProFxParams) -> Unit,
    onApplyRender: () -> Unit,
    onResetFx: () -> Unit,
    onSaveCustomPreset: (String) -> Unit,
    onDeleteCustomPreset: (String) -> Unit,
    onExportFormatChange: (ExportFormat) -> Unit,
    onExportFileNameChange: (String) -> Unit,
    onExportToMusic: () -> Unit,
    onExportToFolder: () -> Unit,
    onShareExport: () -> Unit,
) {
    val accent = LocalStudioAccent.current
    var showSaveDialog by remember { mutableStateOf(false) }
    var newPresetName by remember { mutableStateOf("") }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            containerColor = StudioColors.CardElevated,
            title = { Text(t(lang, "حفظ كبريست مخصص", "Save Custom Preset"), color = StudioColors.TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = newPresetName,
                    onValueChange = { newPresetName = it },
                    singleLine = true,
                    placeholder = { Text(t(lang, "مثال: ميكس إسكندرية الليلي", "e.g. Night Echo Mix"), color = StudioColors.TextMuted) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accent.secondary,
                        unfocusedBorderColor = StudioColors.Border,
                        focusedTextColor = StudioColors.TextPrimary,
                        unfocusedTextColor = StudioColors.TextPrimary,
                    ),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val clean = newPresetName.trim()
                    if (clean.isNotEmpty()) {
                        onSaveCustomPreset(clean)
                        newPresetName = ""
                        showSaveDialog = false
                    }
                }) { Text(t(lang, "حفظ", "Save"), color = accent.secondary, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) { Text(t(lang, "إلغاء", "Cancel"), color = StudioColors.TextSecondary) }
            },
        )
    }

    if (!trackLoaded) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(StudioColors.Void)
                .padding(20.dp),
            contentAlignment = Alignment.Center,
        ) {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = accent.secondary.copy(alpha = 0.35f),
                padding = PaddingValues(24.dp),
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(id = R.drawable.mix_dj_art),
                        contentDescription = "MIX DJ",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(92.dp)
                            .clip(CircleShape)
                            .border(2.dp, accent.secondary, CircleShape),
                    )
                    Spacer(Modifier.height(14.dp))
                    Text(
                        t(lang, "الأستوديو جاهز — اختر أغنية للبدء", "Studio Ready — Load a Track"),
                        color = StudioColors.TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        t(
                            lang,
                            "افتح أي ملف MP3 / WAV / FLAC / M4A لتفعيل التحليل التلقائي (BPM / Key)، مؤثرات 8D والريفيرب والديلاي والـ 10-Band EQ.",
                            "Open any MP3, WAV, FLAC, or M4A to unlock BPM/Key analysis, 8D spatial audio, reverb, ping-pong delay, and 10-band EQ.",
                        ),
                        color = StudioColors.TextMuted,
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                    )
                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = onPickFile,
                            colors = ButtonDefaults.buttonColors(containerColor = accent.primary),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(t(lang, "فتح ملف", "Open File"), fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                        }
                        OutlinedButton(
                            onClick = onOpenLibrary,
                            border = BorderStroke(1.dp, accent.secondary.copy(alpha = 0.6f)),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Icon(Icons.Rounded.LibraryMusic, contentDescription = null, tint = accent.secondary, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(t(lang, "المكتبة", "Library"), color = accent.secondary, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                        }
                    }
                }
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioColors.Void),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Track Header + Metrics
        item {
            GlassCard(padding = PaddingValues(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(id = R.drawable.mix_dj_art),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .border(1.dp, accent.secondary.copy(alpha = 0.6f), RoundedCornerShape(10.dp)),
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(trackTitle, color = StudioColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            TagBadge(if (showAfter && hasProcessed) "AFTER FX" else "ORIGINAL", if (showAfter && hasProcessed) accent.secondary else StudioColors.TextSecondary)
                            Text("${params.speedPercent}% (${"%+.1f".format(params.semitonesShift)} st)", color = StudioColors.TextMuted, fontSize = 10.5.sp, fontFamily = FontFamily.Monospace)
                        }
                    }
                    IconButton(onClick = onPickFile) {
                        Icon(Icons.Rounded.SwapHoriz, contentDescription = "Swap", tint = accent.secondary)
                    }
                }
                if (analysis != null) {
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        MetricPill("BPM", if (analysis.bpm > 0) "%.1f".format(analysis.bpm * params.rate) else "—", accent.primary, Modifier.weight(1f))
                        MetricPill("KEY", analysis.camelotCode, accent.secondary, Modifier.weight(0.9f))
                        MetricPill("BASS", "${(analysis.bassRatio * 100).toInt()}%", Color(0xFFA855F7), Modifier.weight(0.9f))
                        MetricPill("CREST", "${"%.1f".format(analysis.crestDb)}dB", StudioColors.Success, Modifier.weight(1f))
                    }
                }
            }
        }

        // Busy / Processing Banner
        if (busy) {
            item {
                GlassCard(borderColor = accent.secondary.copy(alpha = 0.5f), backgroundColor = accent.secondarySoft, padding = PaddingValues(12.dp)) {
                    Text(busyText, color = accent.secondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    if (progress > 0f && progress < 1f) {
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                            color = accent.secondary,
                            trackColor = StudioColors.Border,
                        )
                    } else {
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                            color = accent.secondary,
                            trackColor = StudioColors.Border,
                        )
                    }
                }
            }
        }

        // Live Spectrum + VU + Interactive Waveform + Transport
        item {
            GlassCard(padding = PaddingValues(12.dp)) {
                SpectrumAnalyzerBar(bands = spectrumBands)
                Spacer(Modifier.height(6.dp))
                StereoVuMeter(peakL = peakL, peakR = peakR)
                Spacer(Modifier.height(8.dp))
                InteractiveWaveform(
                    peaks = peaks,
                    progress = playPosFrac,
                    loopEnabled = loopEnabled,
                    loopStart = loopStart,
                    loopEnd = loopEnd,
                    onSeek = onSeekFrac,
                )
                Spacer(Modifier.height(4.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(formatTimeMs(currentMs), color = StudioColors.TextSecondary, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                    Text(
                        if (loopEnabled) "LOOP ${(loopStart * 100).toInt()}%–${(loopEnd * 100).toInt()}%" else "${formatTimeMs(totalMs)}",
                        color = if (loopEnabled) accent.secondary else StudioColors.TextMuted,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                    )
                }
                Spacer(Modifier.height(8.dp))
                // Transport Controls Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    // Loop Controls
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        SmallTransportChip("IN", loopEnabled) { onSetLoopIn() }
                        SmallTransportChip("OUT", loopEnabled) { onSetLoopOut() }
                        Surface(
                            shape = CircleShape,
                            color = if (loopEnabled) accent.secondarySoft else StudioColors.Void,
                            border = BorderStroke(1.dp, if (loopEnabled) accent.secondary else StudioColors.Border),
                            modifier = Modifier.size(34.dp).clip(CircleShape).clickable { onToggleLoop() },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Loop, contentDescription = "Loop", tint = if (loopEnabled) accent.secondary else StudioColors.TextMuted, modifier = Modifier.size(17.dp))
                            }
                        }
                    }

                    // Core Play Controls
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        IconButton(onClick = { onSeekDeltaMs(-5000L) }, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Rounded.Replay5, contentDescription = "-5s", tint = StudioColors.TextPrimary)
                        }
                        Surface(
                            shape = CircleShape,
                            color = accent.primary,
                            modifier = Modifier.size(50.dp).clip(CircleShape).clickable { onTogglePlay() },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = "Play/Pause",
                                    tint = Color.White,
                                    modifier = Modifier.size(28.dp),
                                )
                            }
                        }
                        IconButton(onClick = { onSeekDeltaMs(5000L) }, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Rounded.Forward5, contentDescription = "+5s", tint = StudioColors.TextPrimary)
                        }
                    }

                    // Instant A/B Compare Switch
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (showAfter && hasProcessed) accent.secondarySoft else StudioColors.Void,
                        border = BorderStroke(1.dp, if (showAfter && hasProcessed) accent.secondary else StudioColors.Border),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(enabled = hasProcessed) { onToggleAfter(!showAfter) },
                    ) {
                        Text(
                            text = if (showAfter && hasProcessed) "FX ON" else "RAW",
                            color = if (showAfter && hasProcessed) accent.secondary else StudioColors.TextMuted,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                        )
                    }
                }
            }
        }

        // Studio Sub-Tabs
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(StudioColors.Card)
                    .border(1.dp, StudioColors.Border, RoundedCornerShape(14.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                val tabs = listOf(
                    Triple(StudioSubTab.PRESETS, t(lang, "بريست", "Presets"), Icons.Rounded.AutoAwesome),
                    Triple(StudioSubTab.FX_RACK, t(lang, "المؤثرات", "FX Rack"), Icons.Rounded.Tune),
                    Triple(StudioSubTab.EQ, "10-EQ", Icons.Rounded.Equalizer),
                    Triple(StudioSubTab.EXPORT, t(lang, "تصدير", "Export"), Icons.Rounded.Download),
                )
                tabs.forEach { (tab, label, icon) ->
                    val sel = subTab == tab
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSubTabChange(tab) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (sel) accent.primary else Color.Transparent,
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(icon, contentDescription = null, tint = if (sel) Color.White else StudioColors.TextMuted, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(label, color = if (sel) Color.White else StudioColors.TextMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }
        }

        // ---------------- Sub-Tab Body ----------------
        when (subTab) {
            StudioSubTab.PRESETS -> {
                if (recommendedPreset != null) {
                    item {
                        GlassCard(
                            borderColor = accent.secondary.copy(alpha = 0.55f),
                            backgroundColor = accent.secondarySoft,
                            padding = PaddingValues(12.dp),
                            onClick = { onSelectPreset(recommendedPreset) },
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.weight(1f)) {
                                    TagBadge(t(lang, "مقترح Auto DJ", "AUTO DJ MATCH"), accent.secondary)
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        if (lang == AppLanguage.AR) recommendedPreset.nameAr else recommendedPreset.nameEn,
                                        color = Color.White,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                Button(
                                    onClick = { onSelectPreset(recommendedPreset) },
                                    colors = ButtonDefaults.buttonColors(containerColor = accent.secondary, contentColor = Color(0xFF050507)),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                ) {
                                    Text(t(lang, "تطبيق", "Apply"), fontWeight = FontWeight.Black, fontSize = 11.5.sp)
                                }
                            }
                        }
                    }
                }

                item {
                    GlassCard(padding = PaddingValues(12.dp)) {
                        ProSliderRow(
                            label = t(lang, "شدة التأثير (Intensity)", "Preset Intensity"),
                            valueText = "${(intensity * 100).toInt()}%",
                            value = intensity,
                            range = 0f..1f,
                            onValueChange = onIntensityChange,
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onApplyRender,
                                enabled = !busy,
                                colors = ButtonDefaults.buttonColors(containerColor = accent.primary),
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(t(lang, "تطبيق ومعالجة (Render)", "Apply & Render FX"), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = { showSaveDialog = true },
                                border = BorderStroke(1.dp, accent.secondary.copy(alpha = 0.6f)),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, tint = accent.secondary, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(t(lang, "حفظ", "Save"), color = accent.secondary, fontSize = 12.sp)
                            }
                        }
                    }
                }

                if (customPresets.isNotEmpty()) {
                    item {
                        Text(t(lang, "بريستاتي المحفوظة", "My Custom Presets"), color = StudioColors.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(customPresets, key = { it.id }) { cp ->
                                val sel = selectedPreset.id == cp.id
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (sel) accent.secondarySoft else StudioColors.Card,
                                    border = BorderStroke(1.dp, if (sel) accent.secondary else StudioColors.Border),
                                    modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { onSelectPreset(cp) },
                                ) {
                                    Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text(cp.nameEn, color = StudioColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        Spacer(Modifier.width(6.dp))
                                        Icon(
                                            Icons.Rounded.Delete,
                                            contentDescription = "Delete",
                                            tint = StudioColors.Danger,
                                            modifier = Modifier.size(15.dp).clickable { onDeleteCustomPreset(cp.id) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                items(Presets.BUILT_IN.chunked(2)) { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        pair.forEach { preset ->
                            val sel = selectedPreset.id == preset.id
                            GlassCard(
                                modifier = Modifier.weight(1f),
                                borderColor = if (sel) accent.primary else StudioColors.Border,
                                backgroundColor = if (sel) accent.primarySoft else StudioColors.Card,
                                padding = PaddingValues(11.dp),
                                onClick = { onSelectPreset(preset) },
                            ) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    TagBadge(preset.tag, if (preset.params.spatial8dAmount > 0.2f) accent.secondary else accent.primary)
                                    Text("${preset.params.speedPercent}%", color = StudioColors.TextMuted, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(if (lang == AppLanguage.AR) preset.nameAr else preset.nameEn, color = StudioColors.TextPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(if (lang == AppLanguage.AR) preset.descriptionAr else preset.descriptionEn, color = StudioColors.TextMuted, fontSize = 10.sp, maxLines = 2, lineHeight = 13.sp, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }

            StudioSubTab.FX_RACK -> {
                item {
                    FxRackCard(t(lang, "1. السرعة والطبقة (Varispeed)", "1. Varispeed & Tape Pitch"), accent.primary) {
                        ProSliderRow(
                            label = t(lang, "معدل السرعة (Speed)", "Playback Rate"),
                            valueText = "%.2f× (%+.1f st)".format(params.rate, params.semitonesShift),
                            value = params.rate.toFloat(),
                            range = 0.55f..1.50f,
                            accentColor = accent.primary,
                            onValueChange = { onParamsChange(params.copy(rate = it.toDouble())) },
                        )
                    }
                }
                item {
                    FxRackCard(t(lang, "2. صوت 8D محيطي & ستيريو (Spatial)", "2. 8D Spatial Orbit & Stereo"), accent.secondary) {
                        ProSliderRow(
                            label = t(lang, "قوة الدوران 8D", "8D Orbit Mix"),
                            valueText = "${(params.spatial8dAmount * 100).toInt()}%",
                            value = params.spatial8dAmount,
                            range = 0f..1f,
                            accentColor = accent.secondary,
                            onValueChange = { onParamsChange(params.copy(spatial8dAmount = it)) },
                        )
                        ProSliderRow(
                            label = t(lang, "سرعة الدوران حول الرأس", "Orbit Speed"),
                            valueText = "%.2f Hz".format(params.spatial8dSpeedHz),
                            value = params.spatial8dSpeedHz,
                            range = 0.05f..0.45f,
                            accentColor = accent.secondary,
                            onValueChange = { onParamsChange(params.copy(spatial8dSpeedHz = it)) },
                        )
                        ProSliderRow(
                            label = t(lang, "اتساع الستيريو (M/S Width)", "Stereo Width"),
                            valueText = "${(params.stereoWidth * 100).toInt()}%",
                            value = params.stereoWidth,
                            range = 0f..2f,
                            accentColor = accent.secondary,
                            onValueChange = { onParamsChange(params.copy(stereoWidth = it)) },
                        )
                    }
                }
                item {
                    FxRackCard(t(lang, "3. ريفيرب القاعة (Freeverb)", "3. Freeverb Stereo Space"), Color(0xFF8B5CF6)) {
                        ProSliderRow(t(lang, "نسبة الريفيرب (Wet)", "Reverb Mix"), "${(params.wet * 100).toInt()}%", params.wet, 0f..0.85f, { onParamsChange(params.copy(wet = it)) }, Color(0xFF8B5CF6))
                        ProSliderRow(t(lang, "حجم القاعة (Room)", "Room Size"), "${(params.room * 100).toInt()}%", params.room, 0.1f..0.99f, { onParamsChange(params.copy(room = it)) }, Color(0xFF8B5CF6))
                        ProSliderRow(t(lang, "نعومة الصدى (Damping)", "Damping"), "${(params.damping * 100).toInt()}%", params.damping, 0f..1f, { onParamsChange(params.copy(damping = it)) }, Color(0xFF8B5CF6))
                        ProSliderRow(t(lang, "تأخير البداية (Pre-Delay)", "Pre-Delay"), "${params.preDelayMs.toInt()} ms", params.preDelayMs, 0f..120f, { onParamsChange(params.copy(preDelayMs = it)) }, Color(0xFF8B5CF6))
                    }
                }
                item {
                    FxRackCard(t(lang, "4. ديلاي بينج بونج (Stereo Delay)", "4. Ping-Pong Echo Delay"), StudioColors.Warning) {
                        ProSliderRow(t(lang, "نسبة الصدى (Delay Wet)", "Delay Mix"), "${(params.delayWet * 100).toInt()}%", params.delayWet, 0f..0.75f, { onParamsChange(params.copy(delayWet = it)) }, StudioColors.Warning)
                        ProSliderRow(t(lang, "الزمن (Delay Time)", "Time"), "${params.delayMs.toInt()} ms", params.delayMs, 80f..900f, { onParamsChange(params.copy(delayMs = it)) }, StudioColors.Warning)
                        ProSliderRow(t(lang, "التكرار (Feedback)", "Feedback"), "${(params.delayFeedback * 100).toInt()}%", params.delayFeedback, 0.05f..0.80f, { onParamsChange(params.copy(delayFeedback = it)) }, StudioColors.Warning)
                    }
                }
                item {
                    FxRackCard(t(lang, "5. فلتر DJ & النغمة", "5. DJ Filter & Tone Shelves"), accent.primary) {
                        val fTxt = when {
                            params.filterKnob < -0.02f -> "LPF ${(-params.filterKnob * 100).toInt()}%"
                            params.filterKnob > 0.02f -> "HPF ${(params.filterKnob * 100).toInt()}%"
                            else -> "OFF"
                        }
                        ProSliderRow(t(lang, "فلتر العزل (LPF ◀ 0 ▶ HPF)", "DJ Filter Sweep"), fTxt, params.filterKnob, -1f..1f, { onParamsChange(params.copy(filterKnob = it)) }, accent.primary)
                        ProSliderRow(t(lang, "بيز (Low Shelf 120Hz)", "Bass Shelf"), "%+.1f dB".format(params.bassDb), params.bassDb.toFloat(), -12f..12f, { onParamsChange(params.copy(bassDb = it.toDouble())) }, accent.primary)
                        ProSliderRow(t(lang, "حدّة (High Shelf 8kHz)", "Treble Shelf"), "%+.1f dB".format(params.trebleDb), params.trebleDb.toFloat(), -12f..12f, { onParamsChange(params.copy(trebleDb = it.toDouble())) }, accent.primary)
                    }
                }
                item {
                    FxRackCard(t(lang, "6. التشبع التناظري والضغط (Mastering)", "6. Tape Saturation & Bus Comp"), StudioColors.Success) {
                        ProSliderRow(t(lang, "دفء الشريط (Tape Drive)", "Tape Drive"), "${(params.drive * 100).toInt()}%", params.drive, 0f..1f, { onParamsChange(params.copy(drive = it)) }, StudioColors.Success)
                        ProSliderRow(t(lang, "ضغط التوازن (Compressor)", "Glue Comp"), "${(params.compAmount * 100).toInt()}%", params.compAmount, 0f..1f, { onParamsChange(params.copy(compAmount = it)) }, StudioColors.Success)
                        HorizontalDivider(color = StudioColors.BorderSoft, modifier = Modifier.padding(vertical = 4.dp))
                        StudioSwitchRow(
                            title = t(lang, "توازن مستوى الصوت (Loudness Match)", "Auto Loudness Match"),
                            checked = params.loudnessMatch,
                            onCheckedChange = { onParamsChange(params.copy(loudnessMatch = it)) },
                        )
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = onApplyRender,
                            enabled = !busy,
                            colors = ButtonDefaults.buttonColors(containerColor = accent.primary),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(t(lang, "معالجة الصوت الآن", "Apply & Render All FX"), fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                        }
                        OutlinedButton(
                            onClick = onResetFx,
                            border = BorderStroke(1.dp, StudioColors.Border),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Icon(Icons.Rounded.RestartAlt, contentDescription = null, tint = StudioColors.TextSecondary, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(t(lang, "تصفير", "Reset"), color = StudioColors.TextSecondary, fontSize = 12.sp)
                        }
                    }
                }
            }

            StudioSubTab.EQ -> {
                item {
                    GlassCard(padding = PaddingValues(12.dp)) {
                        Text(t(lang, "منحنى الاستجابة الترددية (10-Band EQ)", "10-Band Frequency Response"), color = StudioColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        EqResponseCurveCanvas(bands = params.eqBands)
                        Spacer(Modifier.height(10.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(Presets.EQ_PROFILES.keys.toList()) { name ->
                                FilterChip(
                                    selected = false,
                                    onClick = { onParamsChange(params.copy(eqBands = Presets.EQ_PROFILES[name]!!)) },
                                    label = { Text(name, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                                    colors = FilterChipDefaults.filterChipColors(containerColor = StudioColors.Void, labelColor = StudioColors.TextPrimary),
                                    border = FilterChipDefaults.filterChipBorder(enabled = true, selected = false, borderColor = StudioColors.Border),
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        params.eqBands.forEachIndexed { idx, value ->
                            ProSliderRow(
                                label = "${Presets.EQ_LABELS[idx]} Hz",
                                valueText = "%+.1f dB".format(value),
                                value = value,
                                range = -15f..15f,
                                accentColor = if (idx < 3) accent.primary else if (idx < 7) accent.secondary else Color(0xFFA855F7),
                                onValueChange = { nv ->
                                    val copy = params.eqBands.toMutableList()
                                    copy[idx] = nv
                                    onParamsChange(params.copy(eqBands = copy))
                                },
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = onApplyRender,
                            enabled = !busy,
                            colors = ButtonDefaults.buttonColors(containerColor = accent.primary),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Icon(Icons.Rounded.Equalizer, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(t(lang, "تطبيق الإيكولايزر ومعالجة الملف", "Apply 10-Band EQ & Render"), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            StudioSubTab.EXPORT -> {
                item {
                    GlassCard(padding = PaddingValues(14.dp)) {
                        Text(t(lang, "تصدير وحفظ الماستر النهائي", "Export Mastered Audio"), color = StudioColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = exportFileName,
                            onValueChange = onExportFileNameChange,
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            label = { Text(t(lang, "اسم الملف النهائي", "Output File Name")) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = accent.secondary,
                                unfocusedBorderColor = StudioColors.Border,
                                focusedTextColor = StudioColors.TextPrimary,
                                unfocusedTextColor = StudioColors.TextPrimary,
                            ),
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(t(lang, "صيغة الصوت", "Audio Format"), color = StudioColors.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            ExportFormat.entries.forEach { fmt ->
                                val sel = exportFormat == fmt
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onExportFormatChange(fmt) },
                                    color = if (sel) accent.secondarySoft else StudioColors.Void,
                                    border = BorderStroke(1.dp, if (sel) accent.secondary else StudioColors.Border),
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(fmt.ext.uppercase(), color = if (sel) accent.secondary else StudioColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Black, fontFamily = FontFamily.Monospace)
                                        Text(if (fmt == ExportFormat.WAV) "Lossless PCM" else "AAC 256 kbps", color = StudioColors.TextMuted, fontSize = 10.sp)
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        Button(
                            onClick = onExportToMusic,
                            enabled = !busy,
                            colors = ButtonDefaults.buttonColors(containerColor = accent.primary),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(t(lang, "حفظ مباشر في Music/MIX DJ STUDIO", "Save to Music Library"), fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = onExportToFolder,
                                enabled = !busy,
                                border = BorderStroke(1.dp, StudioColors.Border),
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = StudioColors.TextPrimary, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(t(lang, "اختيار مجلد", "Choose Folder"), color = StudioColors.TextPrimary, fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = onShareExport,
                                enabled = !busy,
                                border = BorderStroke(1.dp, accent.secondary.copy(alpha = 0.6f)),
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, tint = accent.secondary, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(t(lang, "مشاركة", "Share"), color = accent.secondary, fontSize = 12.sp)
                            }
                        }
                        if (exportStatus.isNotEmpty()) {
                            Spacer(Modifier.height(10.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = StudioColors.Success, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(exportStatus, color = StudioColors.Success, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(18.dp)) }
    }
}

@Composable
private fun FxRackCard(title: String, accent: Color, content: @Composable () -> Unit) {
    GlassCard(borderColor = accent.copy(alpha = 0.25f), padding = PaddingValues(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 4.dp)) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(accent))
            Spacer(Modifier.width(8.dp))
            Text(title, color = StudioColors.TextPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
        }
        content()
    }
}

@Composable
private fun SmallTransportChip(label: String, active: Boolean, onClick: () -> Unit) {
    val accent = LocalStudioAccent.current
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (active) accent.secondarySoft else StudioColors.Void,
        border = BorderStroke(1.dp, if (active) accent.secondary else StudioColors.Border),
        modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { onClick() },
    ) {
        Text(label, color = if (active) accent.secondary else StudioColors.TextMuted, fontSize = 9.5.sp, fontWeight = FontWeight.Black, modifier = Modifier.padding(horizontal = 7.dp, vertical = 6.dp))
    }
}
