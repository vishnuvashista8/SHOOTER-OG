package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.theme.BlueTeamSurface
import com.example.ui.theme.CrimsonOrange
import com.example.ui.theme.CyberPurple
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.PanelDark
import com.example.ui.theme.PlasmaGreen
import com.example.ui.theme.RedTeamSurface
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun SciFiBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(ElectricBlue.copy(alpha = 0.14f), Color.Transparent),
                    center = Offset(w * 0.15f, h * 0.12f),
                    radius = w * 0.72f
                ),
                center = Offset(w * 0.15f, h * 0.12f),
                radius = w * 0.72f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(CrimsonOrange.copy(alpha = 0.11f), Color.Transparent),
                    center = Offset(w * 0.88f, h * 0.85f),
                    radius = w * 0.75f
                ),
                center = Offset(w * 0.88f, h * 0.85f),
                radius = w * 0.75f
            )
            val step = 64f
            var y = 0f
            while (y < h) {
                drawLine(
                    color = ElectricBlue.copy(alpha = 0.045f),
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 1f
                )
                y += step
            }
            var x = 0f
            while (x < w) {
                drawLine(
                    color = ElectricBlue.copy(alpha = 0.04f),
                    start = Offset(x, 0f),
                    end = Offset(x, h),
                    strokeWidth = 1f
                )
                x += step
            }
        }
        content()
    }
}

@Composable
fun GlassPanel(
    modifier: Modifier = Modifier,
    accentColor: Color = ElectricBlue,
    backgroundColor: Color = GlassSurface,
    borderAlpha: Float = 0.38f,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = CutCornerShape(topStart = 14.dp, bottomEnd = 14.dp, topEnd = 4.dp, bottomStart = 4.dp)
    Surface(
        modifier = modifier,
        shape = shape,
        color = backgroundColor,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                listOf(accentColor.copy(alpha = borderAlpha), accentColor.copy(alpha = 0.12f))
            )
        ),
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            content = content
        )
    }
}

@Composable
fun NeonButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    accentColor: Color = ElectricBlue,
    filled: Boolean = true,
    enabled: Boolean = true,
    testTag: String? = null
) {
    val shape = CutCornerShape(topStart = 12.dp, bottomEnd = 12.dp, topEnd = 3.dp, bottomStart = 3.dp)
    val bgBrush = when {
        !enabled -> Brush.horizontalGradient(listOf(PanelDark, PanelDark))
        filled -> Brush.horizontalGradient(listOf(accentColor, accentColor.copy(alpha = 0.78f)))
        else -> Brush.horizontalGradient(listOf(accentColor.copy(alpha = 0.14f), accentColor.copy(alpha = 0.06f)))
    }
    val fgColor = when {
        !enabled -> TextSecondary.copy(alpha = 0.5f)
        filled -> if (accentColor == ElectricBlue || accentColor == PlasmaGreen) ObsidianBlack else TextPrimary
        else -> accentColor
    }
    Box(
        modifier = modifier
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .heightIn(min = 50.dp)
            .clip(shape)
            .background(bgBrush)
            .border(
                width = if (filled) 0.dp else 1.2.dp,
                color = if (enabled) accentColor.copy(alpha = 0.75f) else TextSecondary.copy(alpha = 0.25f),
                shape = shape
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = fgColor,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = fgColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun ScreenTopBar(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = ElectricBlue,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("top_bar_back_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.cd_back),
                tint = accentColor,
                modifier = Modifier.size(24.dp)
            )
        }
        Column(modifier = Modifier.weight(1f).padding(horizontal = 4.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Box(
                modifier = Modifier
                    .padding(top = 4.dp)
                    .width(56.dp)
                    .height(2.dp)
                    .background(Brush.horizontalGradient(listOf(accentColor, Color.Transparent)))
            )
        }
        if (trailing != null) {
            trailing()
        }
    }
}

@Composable
fun CameraShooterLogo(
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.app_logo_custom)
    } else null
    val logoShape = RoundedCornerShape(percent = 18)

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AsyncImage(
            model = R.drawable.app_logo_custom,
            contentDescription = stringResource(R.string.cd_app_logo),
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(if (compact) 56.dp else 92.dp)
                .clip(logoShape)
                .border(
                    width = 2.dp,
                    brush = Brush.sweepGradient(listOf(ElectricBlue, CrimsonOrange, ElectricBlue)),
                    shape = logoShape
                )
        )
        Spacer(Modifier.height(if (compact) 6.dp else 12.dp))
        Text(
            text = "CAMERA",
            fontFamily = OrbitronFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = if (compact) 20.sp else 32.sp,
            letterSpacing = 5.sp,
            color = ElectricBlue
        )
        Text(
            text = "SHOOTER",
            fontFamily = OrbitronFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = if (compact) 16.sp else 26.sp,
            letterSpacing = 8.sp,
            color = CrimsonOrange
        )
    }
}

@Composable
fun PlayerAvatar(
    avatarKey: String,
    size: Dp = 48.dp,
    borderColor: Color = ElectricBlue,
    modifier: Modifier = Modifier
) {
    val previewBlue = if (LocalInspectionMode.current) painterResource(R.drawable.img_avatar_blue_1798378224251) else null
    val previewRed = if (LocalInspectionMode.current) painterResource(R.drawable.img_avatar_red_1798378222104) else null

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .border(2.dp, borderColor, CircleShape)
            .background(
                when (avatarKey) {
                    "red_striker" -> RedTeamSurface
                    "cyber_ghost" -> CyberPurple.copy(alpha = 0.25f)
                    "plasma_guard" -> PlasmaGreen.copy(alpha = 0.2f)
                    else -> BlueTeamSurface
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        when (avatarKey) {
            "blue_pilot" -> AsyncImage(
                model = R.drawable.img_avatar_blue_1798378224251,
                contentDescription = stringResource(R.string.cd_player_avatar),
                placeholder = previewBlue,
                error = previewBlue,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            "red_striker" -> AsyncImage(
                model = R.drawable.img_avatar_red_1798378222104,
                contentDescription = stringResource(R.string.cd_player_avatar),
                placeholder = previewRed,
                error = previewRed,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            "cyber_ghost" -> Icon(
                imageVector = Icons.Default.Visibility,
                contentDescription = stringResource(R.string.cd_player_avatar),
                tint = CyberPurple,
                modifier = Modifier.size(size * 0.55f)
            )
            else -> Icon(
                imageVector = Icons.Default.Shield,
                contentDescription = stringResource(R.string.cd_player_avatar),
                tint = PlasmaGreen,
                modifier = Modifier.size(size * 0.55f)
            )
        }
    }
}

@Composable
fun NeonProgressBar(
    progress: Float,
    color: Color = ElectricBlue,
    height: Dp = 8.dp,
    modifier: Modifier = Modifier
) {
    val clamped = progress.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0xFF132038))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(clamped)
                .height(height)
                .clip(RoundedCornerShape(4.dp))
                .background(
                    Brush.horizontalGradient(listOf(color.copy(alpha = 0.7f), color))
                )
        )
    }
}

@Composable
fun StatusPill(
    text: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(CutCornerShape(6.dp))
            .background(color.copy(alpha = 0.16f))
            .border(1.dp, color.copy(alpha = 0.65f), CutCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            maxLines = 1
        )
    }
}
