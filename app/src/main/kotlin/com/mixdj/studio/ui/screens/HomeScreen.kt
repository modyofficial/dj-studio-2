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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mixdj.studio.R
import com.mixdj.studio.core.AppLanguage
import com.mixdj.studio.core.Presets
import com.mixdj.studio.core.RecentProject
import com.mixdj.studio.core.StudioPreset
import com.mixdj.studio.core.formatSec
import com.mixdj.studio.core.t
import com.mixdj.studio.ui.components.GlassCard
import com.mixdj.studio.ui.components.PermissionRequestBanner
import com.mixdj.studio.ui.components.TagBadge
import com.mixdj.studio.ui.theme.LocalStudioAccent
import com.mixdj.studio.ui.theme.StudioColors

@Composable
fun HomeScreen(
    lang: AppLanguage,
    hasAudioPermission: Boolean,
    permissionName: String,
    trackLoaded: Boolean,
    trackTitle: String,
    recents: List<RecentProject>,
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit,
    onPickFile: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenStudio: () -> Unit,
    onOpenMixer: () -> Unit,
    onLaunchPreset: (StudioPreset) -> Unit,
    onOpenRecent: (RecentProject) -> Unit,
) {
    val accent = LocalStudioAccent.current
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioColors.Void),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Hero Banner featuring user's MIX DJ artwork
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .border(1.dp, accent.secondary.copy(alpha = 0.35f), RoundedCornerShape(22.dp)),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.mix_dj_art),
                    contentDescription = "MIX DJ STUDIO",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color(0x33050507),
                                    Color(0x88050507),
                                    Color(0xF0050507),
                                )
                            )
                        ),
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TagBadge("C++17 DSP • PRO v2.0", accent.secondary)
                        TagBadge(
                            if (trackLoaded) t(lang, "تراك جاهز", "TRACK LOADED")
                            else t(lang, "أستوديو احترافي", "STUDIO READY"),
                            if (trackLoaded) StudioColors.Success else accent.primary,
                        )
                    }
                    Column {
                        Text(
                            text = "MIX DJ STUDIO",
                            color = Color.White,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.5.sp,
                        )
                        Text(
                            text = if (trackLoaded) trackTitle
                            else t(lang, "سلو + ريفيرب • 8D محيطي • 10-Band EQ • خلاط DJ ثنائي", "Slowed+Reverb • 8D Spatial • 10-Band EQ • Dual DJ Decks"),
                            color = StudioColors.TextSecondary,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onPickFile,
                                colors = ButtonDefaults.buttonColors(containerColor = accent.primary),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            ) {
                                Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(t(lang, "فتح ملف صوتي", "Open Audio"), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                            if (trackLoaded) {
                                Button(
                                    onClick = onOpenStudio,
                                    colors = ButtonDefaults.buttonColors(containerColor = accent.secondary, contentColor = Color(0xFF050507)),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                ) {
                                    Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(t(lang, "متابعة التعديل", "Open Studio"), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Permission banner if missing
        if (!hasAudioPermission) {
            item {
                PermissionRequestBanner(
                    lang = lang,
                    permissionName = permissionName,
                    onRequest = onRequestPermission,
                    onOpenSettings = onOpenSettings,
                )
            }
        }

        // 2x2 Quick Action Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    QuickActionTile(
                        title = t(lang, "مكتبة الهاتف", "Music Library"),
                        subtitle = t(lang, "كل أغاني جهازك", "Browse device audio"),
                        icon = Icons.Rounded.LibraryMusic,
                        color = accent.secondary,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenLibrary,
                    )
                    QuickActionTile(
                        title = t(lang, "فتح من مدير الملفات", "File Browser"),
                        subtitle = "MP3 / WAV / FLAC / M4A",
                        icon = Icons.Rounded.FolderOpen,
                        color = accent.primary,
                        modifier = Modifier.weight(1f),
                        onClick = onPickFile,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    QuickActionTile(
                        title = t(lang, "الأستوديو الاحترافي", "FX Studio"),
                        subtitle = t(lang, "8D • EQ • ديلاي • ريفيرب", "8D • EQ • Delay • Reverb"),
                        icon = Icons.Rounded.GraphicEq,
                        color = Color(0xFF8B5CF6),
                        modifier = Modifier.weight(1f),
                        onClick = onOpenStudio,
                    )
                    QuickActionTile(
                        title = t(lang, "خلاط DJ ثنائي", "Dual DJ Decks"),
                        subtitle = t(lang, "أسطوانتين + Crossfader", "2 Turntables + Sync"),
                        icon = Icons.Rounded.Album,
                        color = StudioColors.Success,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenMixer,
                    )
                }
            }
        }

        // Signature Quick Presets Carousel
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = accent.secondary, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        t(lang, "تأثيرات سريعة مميزة", "Signature Presets"),
                        color = StudioColors.TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Text(
                    "${Presets.BUILT_IN.size} presets",
                    color = StudioColors.TextMuted,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                )
            }
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(Presets.BUILT_IN.take(8)) { p ->
                    Surface(
                        modifier = Modifier
                            .width(156.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onLaunchPreset(p) },
                        shape = RoundedCornerShape(16.dp),
                        color = StudioColors.Card,
                        border = BorderStroke(1.dp, StudioColors.Border),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                TagBadge(p.tag, if (p.params.spatial8dAmount > 0.2f) accent.secondary else accent.primary)
                                Text(
                                    "${p.params.speedPercent}%",
                                    color = StudioColors.TextMuted,
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace,
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = if (lang == AppLanguage.AR) p.nameAr else p.nameEn,
                                color = StudioColors.TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = if (lang == AppLanguage.AR) p.descriptionAr else p.descriptionEn,
                                color = StudioColors.TextMuted,
                                fontSize = 10.5.sp,
                                maxLines = 2,
                                lineHeight = 14.sp,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        // Recent Projects
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.History, contentDescription = null, tint = StudioColors.TextSecondary, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    t(lang, "المشاريع الأخيرة", "Recent Sessions"),
                    color = StudioColors.TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        if (recents.isEmpty()) {
            item {
                GlassCard(backgroundColor = StudioColors.Surface) {
                    Text(
                        t(
                            lang,
                            "لم يتم فتح أي ملف بعد. اضغط \"فتح ملف صوتي\" أو انتقل إلى تبويب \"المكتبة\" لاستعراض أغاني جهازك.",
                            "No recent tracks yet. Tap \"Open Audio\" or open the Library tab to browse your phone's music.",
                        ),
                        color = StudioColors.TextMuted,
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                    )
                }
            }
        } else {
            items(recents) { item ->
                GlassCard(
                    onClick = { onOpenRecent(item) },
                    padding = PaddingValues(12.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(accent.secondarySoft),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = accent.secondary, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.title, color = StudioColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${item.presetName} • ${if (item.bpm > 0) "%.0f BPM".format(item.bpm) else "—"} • ${item.keyName} • ${formatSec(item.durationSec)}",
                                color = StudioColors.TextMuted,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(14.dp)) }
    }
}

@Composable
private fun QuickActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    GlassCard(
        modifier = modifier,
        borderColor = color.copy(alpha = 0.25f),
        padding = PaddingValues(12.dp),
        onClick = onClick,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(color.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.height(10.dp))
        Text(title, color = StudioColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(subtitle, color = StudioColors.TextMuted, fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
