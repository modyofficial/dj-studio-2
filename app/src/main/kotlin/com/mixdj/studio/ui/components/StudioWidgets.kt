package com.mixdj.studio.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mixdj.studio.R
import com.mixdj.studio.core.AppLanguage
import com.mixdj.studio.core.t
import com.mixdj.studio.ui.theme.LocalStudioAccent
import com.mixdj.studio.ui.theme.StudioColors
import kotlin.math.max
import kotlin.math.min

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    borderColor: Color = StudioColors.Border,
    backgroundColor: Color = StudioColors.Card,
    cornerRadius: Dp = 18.dp,
    padding: PaddingValues = PaddingValues(14.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(cornerRadius)
    Surface(
        modifier = modifier
            .clip(shape)
            .let { if (onClick != null) it.clickable { onClick() } else it },
        shape = shape,
        color = backgroundColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Column(modifier = Modifier.padding(padding), content = content)
    }
}

@Composable
fun MetricPill(
    label: String,
    value: String,
    accent: Color = LocalStudioAccent.current.secondary,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = accent.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = label,
                color = StudioColors.TextMuted,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
                maxLines = 1,
            )
            Text(
                text = value,
                color = StudioColors.TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun TagBadge(text: String, color: Color = LocalStudioAccent.current.secondary) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.14f))
            .border(1.dp, color.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
            .padding(horizontal = 7.dp, vertical = 2.dp),
    ) {
        Text(
            text = text,
            color = color,
            fontSize = 9.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.8.sp,
            maxLines = 1,
        )
    }
}

@Composable
fun InteractiveWaveform(
    peaks: FloatArray,
    progress: Float,
    loopEnabled: Boolean = false,
    loopStart: Float = 0f,
    loopEnd: Float = 1f,
    onSeek: (Float) -> Unit,
    modifier: Modifier = Modifier
        .fillMaxWidth()
        .height(92.dp),
) {
    val accent = LocalStudioAccent.current
    val safeProgress = progress.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(StudioColors.Void)
            .border(1.dp, StudioColors.BorderSoft, RoundedCornerShape(14.dp))
            .pointerInput(peaks) {
                detectTapGestures { offset ->
                    if (size.width > 0) onSeek((offset.x / size.width).coerceIn(0f, 1f))
                }
            }
            .pointerInput(peaks) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    if (size.width > 0) onSeek((change.position.x / size.width).coerceIn(0f, 1f))
                }
            }
            .padding(horizontal = 8.dp, vertical = 10.dp),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val mid = h / 2f

            // Loop region shading
            if (loopEnabled && loopEnd > loopStart) {
                val lx = loopStart.coerceIn(0f, 1f) * w
                val rx = loopEnd.coerceIn(0f, 1f) * w
                drawRect(
                    color = accent.secondary.copy(alpha = 0.14f),
                    topLeft = Offset(lx, 0f),
                    size = Size(rx - lx, h),
                )
                drawLine(accent.secondary, Offset(lx, 0f), Offset(lx, h), strokeWidth = 2f)
                drawLine(accent.secondary, Offset(rx, 0f), Offset(rx, h), strokeWidth = 2f)
            }

            // Center line
            drawLine(
                color = StudioColors.Border.copy(alpha = 0.6f),
                start = Offset(0f, mid),
                end = Offset(w, mid),
                strokeWidth = 1f,
            )

            val n = max(1, peaks.size)
            val gap = w / n
            val barW = max(1.8f, gap * 0.62f)
            val gradPlayed = Brush.verticalGradient(listOf(accent.primary, accent.secondary))
            for (i in peaks.indices) {
                val amp = peaks[i].coerceIn(0.05f, 1f) * (h * 0.45f)
                val x = i * gap + (gap - barW) / 2f
                val frac = i.toFloat() / n.toFloat()
                if (frac <= safeProgress) {
                    drawRoundRect(
                        brush = gradPlayed,
                        topLeft = Offset(x, mid - amp),
                        size = Size(barW, amp * 2f),
                        cornerRadius = CornerRadius(barW / 2f, barW / 2f),
                    )
                } else {
                    drawRoundRect(
                        color = StudioColors.TextMuted.copy(alpha = 0.42f),
                        topLeft = Offset(x, mid - amp),
                        size = Size(barW, amp * 2f),
                        cornerRadius = CornerRadius(barW / 2f, barW / 2f),
                    )
                }
            }

            // Playhead needle with glow
            val px = safeProgress * w
            drawLine(accent.secondary.copy(alpha = 0.35f), Offset(px, 0f), Offset(px, h), strokeWidth = 7f)
            drawLine(Color.White, Offset(px, 0f), Offset(px, h), strokeWidth = 2.4f, cap = StrokeCap.Round)
            drawCircle(accent.secondary, radius = 5.5f, center = Offset(px, 4f))
        }
    }
}

@Composable
fun SpectrumAnalyzerBar(
    bands: FloatArray,
    modifier: Modifier = Modifier
        .fillMaxWidth()
        .height(54.dp),
) {
    val accent = LocalStudioAccent.current
    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(StudioColors.Void)
            .border(1.dp, StudioColors.BorderSoft, RoundedCornerShape(12.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp),
    ) {
        val n = max(1, bands.size)
        val slot = size.width / n
        val barW = max(2f, slot * 0.66f)
        val grad = Brush.verticalGradient(listOf(accent.primary, accent.secondary))
        for (i in 0 until n) {
            val v = bands.getOrElse(i) { 0f }.coerceIn(0.03f, 1f)
            val bh = v * size.height
            val x = i * slot + (slot - barW) / 2f
            drawRoundRect(
                brush = grad,
                topLeft = Offset(x, size.height - bh),
                size = Size(barW, bh),
                cornerRadius = CornerRadius(barW / 2f, barW / 2f),
            )
            // Bright peak cap
            drawRect(
                color = Color.White.copy(alpha = 0.8f),
                topLeft = Offset(x, (size.height - bh - 2f).coerceAtLeast(0f)),
                size = Size(barW, 2f),
            )
        }
    }
}

@Composable
fun StereoVuMeter(
    peakL: Float,
    peakR: Float,
    modifier: Modifier = Modifier
        .fillMaxWidth()
        .height(22.dp),
) {
    val segments = 24
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        VuRow("L", peakL.coerceIn(0f, 1f), segments)
        VuRow("R", peakR.coerceIn(0f, 1f), segments)
    }
}

@Composable
private fun VuRow(label: String, level: Float, segments: Int) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(label, color = StudioColors.TextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(12.dp))
        Canvas(modifier = Modifier.weight(1f).height(7.dp)) {
            val slot = size.width / segments
            val segW = max(2f, slot - 2.5f)
            val lit = (level * segments).toInt()
            for (i in 0 until segments) {
                val frac = i.toFloat() / segments
                val col = when {
                    i >= lit -> StudioColors.BorderSoft
                    frac > 0.82f -> StudioColors.Danger
                    frac > 0.62f -> StudioColors.Warning
                    else -> StudioColors.Success
                }
                drawRoundRect(
                    color = col,
                    topLeft = Offset(i * slot, 0f),
                    size = Size(segW, size.height),
                    cornerRadius = CornerRadius(2f, 2f),
                )
            }
        }
    }
}

@Composable
fun EqResponseCurveCanvas(
    bands: List<Float>,
    modifier: Modifier = Modifier
        .fillMaxWidth()
        .height(78.dp),
) {
    val accent = LocalStudioAccent.current
    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(StudioColors.Void)
            .border(1.dp, StudioColors.BorderSoft, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        val w = size.width
        val h = size.height
        val mid = h / 2f

        // 0 dB dashed line
        drawLine(
            color = StudioColors.Border,
            start = Offset(0f, mid),
            end = Offset(w, mid),
            strokeWidth = 1.2f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f)),
        )
        drawLine(StudioColors.BorderSoft, Offset(0f, h * 0.2f), Offset(w, h * 0.2f), strokeWidth = 0.8f)
        drawLine(StudioColors.BorderSoft, Offset(0f, h * 0.8f), Offset(w, h * 0.8f), strokeWidth = 0.8f)

        val n = max(2, bands.size)
        val pts = (0 until n).map { i ->
            val x = (i.toFloat() / (n - 1)) * w
            val db = bands[i].coerceIn(-15f, 15f)
            val y = mid - (db / 15f) * (h * 0.44f)
            Offset(x, y)
        }

        val linePath = Path().apply {
            moveTo(pts.first().x, pts.first().y)
            for (i in 0 until pts.size - 1) {
                val p0 = pts[i]; val p1 = pts[i + 1]
                val cx = (p0.x + p1.x) / 2f
                cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
            }
        }
        val fillPath = Path().apply {
            addPath(linePath)
            lineTo(pts.last().x, mid)
            lineTo(pts.first().x, mid)
            close()
        }
        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(listOf(accent.secondary.copy(alpha = 0.30f), accent.primary.copy(alpha = 0.05f))),
        )
        drawPath(
            path = linePath,
            brush = Brush.horizontalGradient(listOf(accent.primary, accent.secondary)),
            style = Stroke(width = 3.2f, cap = StrokeCap.Round),
        )
        pts.forEach { p ->
            drawCircle(Color.White, radius = 4f, center = p)
            drawCircle(accent.secondary, radius = 2.4f, center = p)
        }
    }
}

@Composable
fun TurntablePlatter(
    rotationDeg: Float,
    playing: Boolean,
    ringColor: Color,
    size: Dp = 112.dp,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = min(this.size.width, this.size.height) / 2f
            // Outer glow ring
            drawCircle(
                color = if (playing) ringColor.copy(alpha = 0.25f) else Color.Transparent,
                radius = r,
            )
            // Platter metal base
            drawCircle(
                brush = Brush.radialGradient(listOf(Color(0xFF1D1D2A), Color(0xFF07070A))),
                radius = r * 0.94f,
            )
            // Strobe dots / grooves
            drawCircle(
                color = if (playing) ringColor else StudioColors.Border,
                radius = r * 0.90f,
                style = Stroke(width = if (playing) 3.5f else 2f),
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.06f),
                radius = r * 0.78f,
                style = Stroke(width = 1.2f),
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.05f),
                radius = r * 0.68f,
                style = Stroke(width = 1.2f),
            )
        }

        // Rotating center artwork disc (user's MIX DJ branding image!)
        Image(
            painter = painterResource(id = R.drawable.mix_dj_art),
            contentDescription = "MIX DJ Deck",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(size * 0.62f)
                .graphicsLayer { rotationZ = rotationDeg }
                .clip(CircleShape)
                .border(2.dp, if (playing) ringColor else StudioColors.Border, CircleShape),
        )
        // Center spindle dot
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(StudioColors.Void)
                .border(1.5.dp, Color.White.copy(alpha = 0.7f), CircleShape),
        )
    }
}

@Composable
fun ProSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    accentColor: Color = LocalStudioAccent.current.secondary,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, color = StudioColors.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            Text(
                valueText,
                color = accentColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = accentColor,
                inactiveTrackColor = StudioColors.Border,
            ),
            modifier = Modifier.height(30.dp),
        )
    }
}

@Composable
fun StudioSwitchRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val accent = LocalStudioAccent.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, color = StudioColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            if (subtitle != null) {
                Text(subtitle, color = StudioColors.TextMuted, fontSize = 11.sp, lineHeight = 14.sp)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = accent.primary,
                uncheckedThumbColor = StudioColors.TextMuted,
                uncheckedTrackColor = StudioColors.BorderSoft,
            ),
        )
    }
}

@Composable
fun PermissionRequestBanner(
    lang: AppLanguage,
    permissionName: String,
    onRequest: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = LocalStudioAccent.current
    GlassCard(
        modifier = modifier.fillMaxWidth(),
        borderColor = accent.primary.copy(alpha = 0.55f),
        backgroundColor = accent.primarySoft,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.primary.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Lock, contentDescription = null, tint = accent.primary, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    t(lang, "إذن الوصول لملفات الصوت مطلوب", "Audio Storage Permission Needed"),
                    color = StudioColors.TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    t(
                        lang,
                        "لفتح أغاني هاتفك مباشرة داخل الأستوديو والـ DJ Mixer، اسمح بالوصول إلى الصوتيات ($permissionName).",
                        "Grant $permissionName to browse and mix your phone's music directly inside the app.",
                    ),
                    color = StudioColors.TextSecondary,
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp,
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = onRequest,
                colors = ButtonDefaults.buttonColors(containerColor = accent.primary),
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
            ) {
                Text(t(lang, "السماح الآن", "Grant Access"), fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
            OutlinedButton(
                onClick = onOpenSettings,
                border = BorderStroke(1.dp, StudioColors.Border),
                shape = RoundedCornerShape(12.dp),
            ) {
                Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(16.dp), tint = StudioColors.TextPrimary)
                Spacer(Modifier.width(4.dp))
                Text(t(lang, "الإعدادات", "Settings"), color = StudioColors.TextPrimary, fontSize = 12.sp)
            }
        }
    }
}
