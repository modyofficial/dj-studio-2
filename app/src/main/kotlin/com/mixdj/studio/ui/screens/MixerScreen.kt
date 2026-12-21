package com.mixdj.studio.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mixdj.studio.core.AppLanguage
import com.mixdj.studio.core.DeckState
import com.mixdj.studio.core.formatTimeMs
import com.mixdj.studio.core.t
import com.mixdj.studio.ui.components.GlassCard
import com.mixdj.studio.ui.components.ProSliderRow
import com.mixdj.studio.ui.components.StereoVuMeter
import com.mixdj.studio.ui.components.TagBadge
import com.mixdj.studio.ui.components.TurntablePlatter
import com.mixdj.studio.ui.theme.LocalStudioAccent
import com.mixdj.studio.ui.theme.StudioColors

@Composable
fun MixerScreen(
    lang: AppLanguage,
    deckA: DeckState,
    deckB: DeckState,
    rotA: Float,
    rotB: Float,
    crossfader: Float,
    masterPeakL: Float,
    masterPeakR: Float,
    busy: Boolean,
    mixExportStatus: String,
    onLoadDeckA: () -> Unit,
    onLoadDeckB: () -> Unit,
    onTogglePlayA: () -> Unit,
    onTogglePlayB: () -> Unit,
    onSeekA: (Float) -> Unit,
    onSeekB: (Float) -> Unit,
    onCueA: () -> Unit,
    onCueB: () -> Unit,
    onSyncA: () -> Unit,
    onSyncB: () -> Unit,
    onDeckAChange: (pitch: Float?, vol: Float?, lo: Float?, mid: Float?, hi: Float?, loK: Boolean?, midK: Boolean?, hiK: Boolean?) -> Unit,
    onDeckBChange: (pitch: Float?, vol: Float?, lo: Float?, mid: Float?, hi: Float?, loK: Boolean?, midK: Boolean?, hiK: Boolean?) -> Unit,
    onCrossfaderChange: (Float) -> Unit,
    onAutoFadeToA: () -> Unit,
    onAutoFadeToB: () -> Unit,
    onExportCrossfadeMix: () -> Unit,
) {
    val accent = LocalStudioAccent.current
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioColors.Void),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(t(lang, "خلاط DJ ثنائي (Dual Decks)", "Dual DJ Decks Mixer"), color = StudioColors.TextPrimary, fontSize = 19.sp, fontWeight = FontWeight.Black)
                    Text(t(lang, "تشغيل متزامن • Equal-Power Crossfader • عزل EQ ثلاثي", "Live 2-track mixing • Sync BPM • 3-band EQ kills"), color = StudioColors.TextMuted, fontSize = 11.sp)
                }
                TagBadge("LIVE MIXER", StudioColors.Success)
            }
        }

        // Twin Spinning Turntable Decks side by side!
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                DeckVisualCard(
                    state = deckA,
                    rotationDeg = rotA,
                    ringColor = accent.secondary,
                    onLoad = onLoadDeckA,
                    onTogglePlay = onTogglePlayA,
                    onCue = onCueA,
                    onSync = onSyncA,
                    onSeek = onSeekA,
                    modifier = Modifier.weight(1f),
                )
                DeckVisualCard(
                    state = deckB,
                    rotationDeg = rotB,
                    ringColor = accent.primary,
                    onLoad = onLoadDeckB,
                    onTogglePlay = onTogglePlayB,
                    onCue = onCueB,
                    onSync = onSyncB,
                    onSeek = onSeekB,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Center Master Crossfader Console
        item {
            GlassCard(borderColor = accent.secondary.copy(alpha = 0.35f), padding = PaddingValues(12.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("DECK A", color = accent.secondary, fontSize = 11.sp, fontWeight = FontWeight.Black, fontFamily = FontFamily.Monospace)
                    Text("CROSSFADER  ${((1f - crossfader) * 100).toInt()} / ${(crossfader * 100).toInt()}", color = StudioColors.TextSecondary, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                    Text("DECK B", color = accent.primary, fontSize = 11.sp, fontWeight = FontWeight.Black, fontFamily = FontFamily.Monospace)
                }
                Slider(
                    value = crossfader,
                    onValueChange = onCrossfaderChange,
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = accent.primary,
                        inactiveTrackColor = accent.secondary,
                    ),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = onAutoFadeToA,
                        border = BorderStroke(1.dp, accent.secondary.copy(alpha = 0.6f)),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(vertical = 6.dp),
                    ) {
                        Text(t(lang, "◀ تحويل ناعم لـ A", "◀ Fade to A"), color = accent.secondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onAutoFadeToB,
                        border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.6f)),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(vertical = 6.dp),
                    ) {
                        Text(t(lang, "تحويل ناعم لـ B ▶", "Fade to B ▶"), color = accent.primary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text("MASTER VU BUS", color = StudioColors.TextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                Spacer(Modifier.height(4.dp))
                StereoVuMeter(peakL = masterPeakL, peakR = masterPeakR)
            }
        }

        // Channel Strips (Deck A & Deck B Volume + Pitch + 3-Band EQ + Kills)
        item {
            MixerChannelStrip(
                title = "CHANNEL A — ${if (deckA.loaded) deckA.trackTitle else t(lang, "غير محمّل", "Empty")}",
                accent = accent.secondary,
                state = deckA,
                onChange = onDeckAChange,
            )
        }
        item {
            MixerChannelStrip(
                title = "CHANNEL B — ${if (deckB.loaded) deckB.trackTitle else t(lang, "غير محمّل", "Empty")}",
                accent = accent.primary,
                state = deckB,
                onChange = onDeckBChange,
            )
        }

        // Export Seamless Crossfade Blend (C++ native renderCrossfadeMix)
        item {
            GlassCard(padding = PaddingValues(12.dp)) {
                Text(t(lang, "دمج وتصدير (A ⇄ B Crossfade)", "Export Seamless A ⇄ B Mix"), color = StudioColors.TextPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                Text(
                    t(lang, "ينتج ملفاً واحداً يدمج التراك A مع B بانتقال صوتي متدرج (8 ثوانٍ) باستخدام محرك C++.", "Renders a single WAV/M4A blending Deck A into Deck B with an 8-second equal-power crossfade."),
                    color = StudioColors.TextMuted,
                    fontSize = 11.sp,
                )
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = onExportCrossfadeMix,
                    enabled = deckA.loaded && deckB.loaded && !busy,
                    colors = ButtonDefaults.buttonColors(containerColor = accent.primary),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(t(lang, "تصدير الدمج إلى Music", "Export Mixed Track to Music"), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
                if (mixExportStatus.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Text(mixExportStatus, color = StudioColors.Success, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun DeckVisualCard(
    state: DeckState,
    rotationDeg: Float,
    ringColor: Color,
    onLoad: () -> Unit,
    onTogglePlay: () -> Unit,
    onCue: () -> Unit,
    onSync: () -> Unit,
    onSeek: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    GlassCard(modifier = modifier, borderColor = ringColor.copy(alpha = 0.4f), padding = PaddingValues(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            TagBadge("DECK ${state.label}", ringColor)
            Text(
                if (state.effectiveBpm > 0) "%.1f".format(state.effectiveBpm) else "— BPM",
                color = ringColor,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
            )
        }
        Spacer(Modifier.height(8.dp))
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            TurntablePlatter(rotationDeg = rotationDeg, playing = state.playing, ringColor = ringColor, size = 104.dp)
        }
        Spacer(Modifier.height(6.dp))
        Text(
            if (state.loaded) state.trackTitle else "Tap Open",
            color = StudioColors.TextPrimary,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            "${formatTimeMs(state.currentMs)} / ${formatTimeMs(state.totalMs)}",
            color = StudioColors.TextMuted,
            fontSize = 9.5.sp,
            fontFamily = FontFamily.Monospace,
        )
        Slider(
            value = state.positionFraction,
            onValueChange = onSeek,
            colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = ringColor, inactiveTrackColor = StudioColors.Border),
            modifier = Modifier.height(24.dp),
        )
        Spacer(Modifier.height(4.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Surface(
                shape = CircleShape,
                color = ringColor,
                modifier = Modifier.size(34.dp).clip(CircleShape).clickable(enabled = state.loaded) { onTogglePlay() },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(if (state.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = null, tint = if (ringColor == Color(0xFF00D4FF)) Color(0xFF050507) else Color.White, modifier = Modifier.size(20.dp))
                }
            }
            SmallDeckButton("CUE", false, ringColor, onCue)
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = StudioColors.Void,
                border = BorderStroke(1.dp, StudioColors.Border),
                modifier = Modifier.size(32.dp).clip(RoundedCornerShape(8.dp)).clickable { onSync() },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Sync, contentDescription = "Sync", tint = ringColor, modifier = Modifier.size(16.dp))
                }
            }
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = StudioColors.Void,
                border = BorderStroke(1.dp, StudioColors.Border),
                modifier = Modifier.size(32.dp).clip(RoundedCornerShape(8.dp)).clickable { onLoad() },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = "Load", tint = StudioColors.TextPrimary, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
private fun MixerChannelStrip(
    title: String,
    accent: Color,
    state: DeckState,
    onChange: (pitch: Float?, vol: Float?, lo: Float?, mid: Float?, hi: Float?, loK: Boolean?, midK: Boolean?, hiK: Boolean?) -> Unit,
) {
    GlassCard(borderColor = accent.copy(alpha = 0.25f), padding = PaddingValues(12.dp)) {
        Text(title, color = accent, fontSize = 12.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            ProSliderRow("PITCH", "${((state.pitchRate - 1f) * 100f).toInt().let { if (it >= 0) "+$it%" else "$it%" }}", state.pitchRate, 0.75f..1.25f, { onChange(it, null, null, null, null, null, null, null) }, accent, Modifier.weight(1f))
            ProSliderRow("VOL", "${(state.volume * 100).toInt()}%", state.volume, 0f..1.2f, { onChange(null, it, null, null, null, null, null, null) }, accent, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.weight(1f)) {
                ProSliderRow("LOW", "%+.0f".format(state.eqLowDb), state.eqLowDb, -18f..9f, { onChange(null, null, it, null, null, null, null, null) }, accent)
                KillToggle("KILL LO", state.lowKill) { onChange(null, null, null, null, null, !state.lowKill, null, null) }
            }
            Column(Modifier.weight(1f)) {
                ProSliderRow("MID", "%+.0f".format(state.eqMidDb), state.eqMidDb, -18f..9f, { onChange(null, null, null, it, null, null, null, null) }, accent)
                KillToggle("KILL MD", state.midKill) { onChange(null, null, null, null, null, null, !state.midKill, null) }
            }
            Column(Modifier.weight(1f)) {
                ProSliderRow("HI", "%+.0f".format(state.eqHighDb), state.eqHighDb, -18f..9f, { onChange(null, null, null, null, it, null, null, null) }, accent)
                KillToggle("KILL HI", state.highKill) { onChange(null, null, null, null, null, null, null, !state.highKill) }
            }
        }
    }
}

@Composable
private fun SmallDeckButton(label: String, active: Boolean, color: Color, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (active) color.copy(alpha = 0.25f) else StudioColors.Void,
        border = BorderStroke(1.dp, if (active) color else StudioColors.Border),
        modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { onClick() },
    ) {
        Text(label, color = if (active) color else StudioColors.TextPrimary, fontSize = 9.5.sp, fontWeight = FontWeight.Black, modifier = Modifier.padding(horizontal = 7.dp, vertical = 7.dp))
    }
}

@Composable
private fun KillToggle(label: String, killed: Boolean, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = if (killed) StudioColors.Danger.copy(alpha = 0.24f) else StudioColors.Void,
        border = BorderStroke(1.dp, if (killed) StudioColors.Danger else StudioColors.Border),
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).clickable { onClick() },
    ) {
        Box(modifier = Modifier.padding(vertical = 4.dp), contentAlignment = Alignment.Center) {
            Text(label, color = if (killed) StudioColors.Danger else StudioColors.TextMuted, fontSize = 9.sp, fontWeight = FontWeight.Black)
        }
    }
}
