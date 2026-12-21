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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import com.mixdj.studio.core.AudioTrackItem
import com.mixdj.studio.core.LibrarySort
import com.mixdj.studio.core.t
import com.mixdj.studio.ui.components.GlassCard
import com.mixdj.studio.ui.components.PermissionRequestBanner
import com.mixdj.studio.ui.theme.LocalStudioAccent
import com.mixdj.studio.ui.theme.StudioColors

@Composable
fun LibraryScreen(
    lang: AppLanguage,
    hasPermission: Boolean,
    permissionName: String,
    tracks: List<AudioTrackItem>,
    query: String,
    sort: LibrarySort,
    scanning: Boolean,
    onQueryChange: (String) -> Unit,
    onSortChange: (LibrarySort) -> Unit,
    onRefresh: () -> Unit,
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit,
    onBrowseSystemFile: () -> Unit,
    onLoadToStudio: (AudioTrackItem) -> Unit,
    onLoadToDeckA: (AudioTrackItem) -> Unit,
    onLoadToDeckB: (AudioTrackItem) -> Unit,
) {
    val accent = LocalStudioAccent.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioColors.Void)
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        // Header row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text(
                    t(lang, "مكتبة الصوت والملفات", "Audio Library & Files"),
                    color = StudioColors.TextPrimary,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Black,
                )
                Text(
                    if (hasPermission) t(lang, "${tracks.size} ملف صوتي على هاتفك", "${tracks.size} tracks indexed")
                    else t(lang, "بانتظار إذن الوصول للصوتيات", "Waiting for audio permission"),
                    color = StudioColors.TextMuted,
                    fontSize = 11.5.sp,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onRefresh) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh", tint = accent.secondary)
                }
                Button(
                    onClick = onBrowseSystemFile,
                    colors = ButtonDefaults.buttonColors(containerColor = accent.primary),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(t(lang, "تصفح", "Files"), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        if (!hasPermission) {
            PermissionRequestBanner(
                lang = lang,
                permissionName = permissionName,
                onRequest = onRequestPermission,
                onOpenSettings = onOpenSettings,
            )
            Spacer(Modifier.height(14.dp))
            GlassCard(onClick = onBrowseSystemFile) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = accent.secondary, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            t(lang, "أو افتح ملفاً مباشرة من مدير الملفات", "Or open any file via System Picker"),
                            color = StudioColors.TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            t(lang, "يدعم MP3, WAV, FLAC, M4A, AAC, OGG من Downloads و WhatsApp و Telegram.", "Supports MP3, WAV, FLAC, M4A, AAC, OGG from any folder without library permission."),
                            color = StudioColors.TextMuted,
                            fontSize = 11.5.sp,
                        )
                    }
                }
            }
            return
        }

        // Search box
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            placeholder = { Text(t(lang, "ابحث باسم الأغنية أو الفنان...", "Search title, artist or album..."), color = StudioColors.TextMuted, fontSize = 13.sp) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = StudioColors.TextMuted) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Clear", tint = StudioColors.TextSecondary)
                    }
                }
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = StudioColors.Card,
                unfocusedContainerColor = StudioColors.Card,
                focusedBorderColor = accent.secondary,
                unfocusedBorderColor = StudioColors.Border,
                focusedTextColor = StudioColors.TextPrimary,
                unfocusedTextColor = StudioColors.TextPrimary,
            ),
        )

        Spacer(Modifier.height(8.dp))

        // Sort Chips
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val sorts = listOf(
                LibrarySort.RECENT to t(lang, "الأحدث", "Recent"),
                LibrarySort.NAME to t(lang, "الاسم", "Name"),
                LibrarySort.DURATION to t(lang, "المدة", "Duration"),
                LibrarySort.ARTIST to t(lang, "الفنان", "Artist"),
            )
            items(sorts) { (s, lbl) ->
                FilterChip(
                    selected = sort == s,
                    onClick = { onSortChange(s) },
                    label = { Text(lbl, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = accent.secondarySoft,
                        selectedLabelColor = accent.secondary,
                        containerColor = StudioColors.Card,
                        labelColor = StudioColors.TextSecondary,
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = sort == s,
                        borderColor = StudioColors.Border,
                        selectedBorderColor = accent.secondary,
                    ),
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        if (scanning) {
            Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(t(lang, "جاري فحص ملفات الصوت...", "Scanning device audio..."), color = accent.secondary, fontSize = 13.sp)
            }
        } else if (tracks.isEmpty()) {
            GlassCard(backgroundColor = StudioColors.Surface) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp)) {
                    Icon(Icons.Rounded.LibraryMusic, contentDescription = null, tint = StudioColors.TextMuted, modifier = Modifier.size(40.dp))
                    Spacer(Modifier.height(8.dp))
                    Text(
                        t(lang, "لا توجد ملفات مطابقة. جرّب زر \"تصفح\" لاختيار ملف من أي مجلد.", "No matching tracks. Tap \"Files\" to pick audio from any folder."),
                        color = StudioColors.TextSecondary,
                        fontSize = 12.5.sp,
                    )
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 18.dp),
            ) {
                items(tracks, key = { it.id }) { track ->
                    GlassCard(
                        padding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        onClick = { onLoadToStudio(track) },
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(accent.primarySoft),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.AudioFile, contentDescription = null, tint = accent.primary, modifier = Modifier.size(20.dp))
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(track.title, color = StudioColors.TextPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${track.artist} • ${track.durationLabel} • ${track.sizeMb}",
                                    color = StudioColors.TextMuted,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(Modifier.width(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                MiniDeckChip("A", accent.secondary) { onLoadToDeckA(track) }
                                MiniDeckChip("B", accent.primary) { onLoadToDeckB(track) }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = StudioColors.CardElevated,
                                    border = BorderStroke(1.dp, StudioColors.Border),
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onLoadToStudio(track) },
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.GraphicEq, contentDescription = "Studio", tint = Color.White, modifier = Modifier.size(15.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniDeckChip(label: String, color: Color, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f)),
        modifier = Modifier
            .size(30.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable { onClick() },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(label, color = color, fontSize = 11.sp, fontWeight = FontWeight.Black, fontFamily = FontFamily.Monospace)
        }
    }
}
