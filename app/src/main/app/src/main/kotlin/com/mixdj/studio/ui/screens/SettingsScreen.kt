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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mixdj.studio.core.AppAccent
import com.mixdj.studio.core.AppLanguage
import com.mixdj.studio.core.ExportFormat
import com.mixdj.studio.core.StudioPreset
import com.mixdj.studio.core.t
import com.mixdj.studio.ui.components.GlassCard
import com.mixdj.studio.ui.components.ProSliderRow
import com.mixdj.studio.ui.components.StudioSwitchRow
import com.mixdj.studio.ui.components.TagBadge
import com.mixdj.studio.ui.theme.LocalStudioAccent
import com.mixdj.studio.ui.theme.StudioColors

@Composable
fun SettingsScreen(
    lang: AppLanguage,
    accentTheme: AppAccent,
    hasAudioPermission: Boolean,
    permissionName: String,
    defaultExportFormat: ExportFormat,
    maxDecodeSec: Int,
    autoAnalyze: Boolean,
    customPresets: List<StudioPreset>,
    onLanguageChange: (AppLanguage) -> Unit,
    onAccentChange: (AppAccent) -> Unit,
    onRequestPermission: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onExportFormatChange: (ExportFormat) -> Unit,
    onMaxDecodeChange: (Int) -> Unit,
    onAutoAnalyzeChange: (Boolean) -> Unit,
    onDeleteCustomPreset: (String) -> Unit,
    onClearRecents: () -> Unit,
) {
    val accent = LocalStudioAccent.current
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioColors.Void),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(
                t(lang, "الإعدادات والأذونات", "Settings & Permissions"),
                color = StudioColors.TextPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.Black,
            )
            Text(
                t(lang, "تحكم كامل في المظهر، الأذونات، محرك الصوت، والملفات.", "Configure permissions, theme, language, and audio DSP defaults."),
                color = StudioColors.TextMuted,
                fontSize = 11.5.sp,
            )
        }

        // Permissions Dashboard
        item {
            GlassCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = accent.secondary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(t(lang, "حالة الأذونات", "App Permissions"), color = StudioColors.TextPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(t(lang, "قراءة ملفات الصوت", "Audio Library Access"), color = StudioColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Text(permissionName, color = StudioColors.TextMuted, fontSize = 10.5.sp, fontFamily = FontFamily.Monospace)
                    }
                    if (hasAudioPermission) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = StudioColors.Success, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(t(lang, "مفعّل", "Granted"), color = StudioColors.Success, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Warning, contentDescription = null, tint = StudioColors.Warning, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(t(lang, "غير مفعّل", "Denied"), color = StudioColors.Warning, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    if (!hasAudioPermission) {
                        Button(
                            onClick = onRequestPermission,
                            colors = ButtonDefaults.buttonColors(containerColor = accent.primary),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Text(t(lang, "طلب الإذن الآن", "Request Permission"), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    OutlinedButton(
                        onClick = onOpenAppSettings,
                        border = BorderStroke(1.dp, StudioColors.Border),
                        modifier = if (hasAudioPermission) Modifier.fillMaxWidth() else Modifier,
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(16.dp), tint = StudioColors.TextPrimary)
                        Spacer(Modifier.width(6.dp))
                        Text(t(lang, "إعدادات التطبيق في أندرويد", "Open Android App Settings"), color = StudioColors.TextPrimary, fontSize = 12.sp)
                    }
                }
            }
        }

        // Language & Accent Theme
        item {
            GlassCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Language, contentDescription = null, tint = accent.secondary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(t(lang, "اللغة والمظهر", "Language & Theme"), color = StudioColors.TextPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf(AppLanguage.AR to "العربية", AppLanguage.EN to "English").forEach { (l, label) ->
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onLanguageChange(l) },
                            color = if (lang == l) accent.secondarySoft else StudioColors.Void,
                            border = BorderStroke(1.dp, if (lang == l) accent.secondary else StudioColors.Border),
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Box(modifier = Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                                Text(label, color = if (lang == l) accent.secondary else StudioColors.TextSecondary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Palette, contentDescription = null, tint = accent.primary, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(t(lang, "لون الأستوديو", "Studio Accent"), color = StudioColors.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    AppAccent.entries.forEach { a ->
                        val selected = a == accentTheme
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onAccentChange(a) },
                            color = if (selected) Color(a.primaryHex).copy(alpha = 0.16f) else StudioColors.Void,
                            border = BorderStroke(1.dp, if (selected) Color(a.primaryHex) else StudioColors.Border),
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Box(Modifier.size(12.dp).clip(CircleShape).background(Color(a.primaryHex)))
                                    Box(Modifier.size(12.dp).clip(CircleShape).background(Color(a.secondaryHex)))
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    if (lang == AppLanguage.AR) a.labelAr else a.label,
                                    color = StudioColors.TextPrimary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Audio Engine Defaults
        item {
            GlassCard {
                Text(t(lang, "إعدادات التصدير ومحرك الصوت", "Engine & Export Defaults"), color = StudioColors.TextPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    ExportFormat.entries.forEach { fmt ->
                        val sel = fmt == defaultExportFormat
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onExportFormatChange(fmt) },
                            color = if (sel) accent.primarySoft else StudioColors.Void,
                            border = BorderStroke(1.dp, if (sel) accent.primary else StudioColors.Border),
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Box(Modifier.padding(vertical = 10.dp, horizontal = 6.dp), contentAlignment = Alignment.Center) {
                                Text(fmt.ext.uppercase(), color = if (sel) accent.primary else StudioColors.TextSecondary, fontWeight = FontWeight.Black, fontSize = 13.sp, fontFamily = FontFamily.Monospace)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                ProSliderRow(
                    label = t(lang, "أقصى مدة لتحليل التراك", "Max Track Length"),
                    valueText = "${maxDecodeSec / 60} min",
                    value = (maxDecodeSec / 60).toFloat(),
                    range = 2f..15f,
                    onValueChange = { onMaxDecodeChange(it.toInt() * 60) },
                )
                HorizontalDivider(color = StudioColors.BorderSoft, modifier = Modifier.padding(vertical = 6.dp))
                StudioSwitchRow(
                    title = t(lang, "تحليل تلقائي (BPM / Key)", "Auto-Analyze BPM & Key"),
                    subtitle = t(lang, "يعمل تلقائياً عند فتح أي أغنية لاقتراح أفضل بريست", "Automatically detect tempo, Camelot key and recommended preset"),
                    checked = autoAnalyze,
                    onCheckedChange = onAutoAnalyzeChange,
                )
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onClearRecents,
                    border = BorderStroke(1.dp, StudioColors.Border),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Text(t(lang, "مسح سجل المشاريع الأخيرة", "Clear Recent Sessions"), color = StudioColors.TextSecondary, fontSize = 12.sp)
                }
            }
        }

        // Custom Presets Manager
        if (customPresets.isNotEmpty()) {
            item {
                Text(t(lang, "البريستات المخصصة المحفوظة", "Saved Custom Presets"), color = StudioColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
            items(customPresets, key = { it.id }) { p ->
                GlassCard(padding = PaddingValues(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(p.nameEn, color = StudioColors.TextPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                                TagBadge("CUSTOM", accent.secondary)
                            }
                            Text("${p.params.speedPercent}% • Rev ${(p.params.wet * 100).toInt()}% • 8D ${(p.params.spatial8dAmount * 100).toInt()}%", color = StudioColors.TextMuted, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                        }
                        IconButton(onClick = { onDeleteCustomPreset(p.id) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = StudioColors.Danger)
                        }
                    }
                }
            }
        }

        // About card
        item {
            GlassCard(backgroundColor = StudioColors.Surface) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Info, contentDescription = null, tint = accent.secondary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("MIX DJ STUDIO PRO • v2.0.0", color = StudioColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    t(
                        lang,
                        "محرك معالجة صوتي C++17 أصلي (Freeverb + Ping-Pong Delay + 8D Spatial Orbit + 10-Band EQ + Tape Saturation + DJ Filter + Bus Compressor + Radix-2 FFT).\nتم التطوير بواسطة MIX • Mohamed Hasan",
                        "Native C++17 DSP engine (Freeverb + Ping-Pong Delay + 8D Spatial Orbit + 10-Band Graphic EQ + Tape Saturation + DJ Filter + Bus Compressor + Radix-2 FFT).\nThink Beyond. Build Different. — MIX • Mohamed Hasan",
                    ),
                    color = StudioColors.TextMuted,
                    fontSize = 11.5.sp,
                    lineHeight = 17.sp,
                )
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}
