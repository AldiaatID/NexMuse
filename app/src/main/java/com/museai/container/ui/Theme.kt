package com.museai.container.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File

@Immutable
internal class MusePalette(
    val CanvasBg: Color = Color(0xFFF4F6FA),
    val SurfaceWhite: Color = Color.White,
    val SurfaceSoft: Color = Color(0xFFEEF1F7),
    val SurfaceMuted: Color = Color(0xFFE1E6F0),
    val BorderSubtle: Color = Color(0xFFE7EBF3),
    val BorderStrong: Color = Color(0xFFD2D8E4),
    val TextPrimary: Color = Color(0xFF141519),
    val TextSecondary: Color = Color(0xFF565C6B),
    val TextMuted: Color = Color(0xFF6B7282),
    val NeutralAction: Color = Color(0xFF141519),
    val Accent: Color = Color(0xFF2D7FF9),
    val AccentSoft: Color = Color(0xFFEAF2FF),
    val AccentBorder: Color = Color(0xFFC2DAFE),
    val AccentText: Color = Color(0xFF1657B8),
    val NavBarBg: Color = SurfaceWhite,
    val NavIconInactive: Color = Color(0xFF8C93A4),
    val StatusLive: Color = Color(0xFF189E68),
    val StatusLiveBg: Color = Color(0xFFE6F7F0),
    val StatusLiveText: Color = Color(0xFF0E6E47),
    val StatusDanger: Color = Color(0xFFE03E59),
    val StatusDangerBg: Color = Color(0xFFFDECEF),
    val StatusDangerText: Color = Color(0xFFA31B33)
) {
    val NavIconActive: Color = TextPrimary
    val StatusInfo: Color = Accent
    val StatusInfoBg: Color = AccentSoft
    val StatusInfoText: Color = AccentText
    val BarViolet = Color(0xFF8B6CF6)
    val BarBlue = Accent
    val BarOlive = Color(0xFF22B07D)
    val BarOchre = Color(0xFFF2994A)
    val BarOrange = Accent

    // The account workspace already uses dark native controls in both themes.
    val ObsidianBg = Color(0xFF0B0D0F)
    val SurfaceGlass = Color(0xF0141619)
    val SurfaceElevated = Color(0xFF1C1F24)
    val SurfaceHigh = Color(0xFF242830)
    val WorkspaceBorder = Color(0xFF313742)
    val WorkspaceTextPrimary = Color(0xFFF5F6F8)
    val WorkspaceTextSecondary = Color(0xFFA8B0BC)
    val WorkspaceTextMuted = Color(0xFF7D8592)
}

private val LightMusePalette = MusePalette()
private val DarkMusePalette = MusePalette(
    CanvasBg = Color(0xFF10141D),
    SurfaceWhite = Color(0xFF1A202C),
    SurfaceSoft = Color(0xFF242D3D),
    SurfaceMuted = Color(0xFF364158),
    BorderSubtle = Color(0xFF30394B),
    BorderStrong = Color(0xFF516078),
    TextPrimary = Color(0xFFF2F5FB),
    TextSecondary = Color(0xFFBBC7DA),
    TextMuted = Color(0xFFA3AFC3),
    NeutralAction = Color(0xFF35435D),
    Accent = Color(0xFF386FD0),
    AccentSoft = Color(0xFF203357),
    AccentBorder = Color(0xFF41639B),
    AccentText = Color(0xFFB0CEFF),
    NavBarBg = Color(0xFF181F2B),
    NavIconInactive = Color(0xFFA2B0C7),
    StatusLive = Color(0xFF2FAB7B),
    StatusLiveBg = Color(0xFF16382F),
    StatusLiveText = Color(0xFF83E1B8),
    StatusDanger = Color(0xFFC94766),
    StatusDangerBg = Color(0xFF492735),
    StatusDangerText = Color(0xFFFFA9B9)
)

internal fun musePalette(darkMode: Boolean): MusePalette = if (darkMode) DarkMusePalette else LightMusePalette

private val LocalMusePalette = staticCompositionLocalOf { LightMusePalette }

internal val MuseColors: MusePalette
    @Composable @ReadOnlyComposable get() = LocalMusePalette.current

private fun MusePalette.colorScheme(base: ColorScheme): ColorScheme = base.copy(
    primary = Accent,
    onPrimary = Color.White,
    primaryContainer = AccentSoft,
    onPrimaryContainer = AccentText,
    secondary = StatusLive,
    onSecondary = Color.White,
    secondaryContainer = StatusLiveBg,
    onSecondaryContainer = StatusLiveText,
    background = CanvasBg,
    onBackground = TextPrimary,
    surface = SurfaceWhite,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceSoft,
    onSurfaceVariant = TextSecondary,
    surfaceTint = Accent,
    surfaceContainer = SurfaceSoft,
    outline = BorderSubtle,
    outlineVariant = BorderSubtle,
    error = StatusDanger,
    onError = Color.White,
    errorContainer = StatusDangerBg,
    onErrorContainer = StatusDangerText
)

private val LightMuseColorScheme = LightMusePalette.colorScheme(lightColorScheme())
private val DarkMuseColorScheme = DarkMusePalette.colorScheme(darkColorScheme()).copy(
    onSecondary = DarkMusePalette.ObsidianBg,
    outline = DarkMusePalette.BorderStrong
)

val MuseTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        lineHeight = 38.sp,
        letterSpacing = (-1.0).sp,
        fontFeatureSettings = "tnum"
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 27.sp,
        letterSpacing = (-0.5).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontFeatureSettings = "tnum"
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontFeatureSettings = "tnum"
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp,
        fontFeatureSettings = "tnum"
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontFeatureSettings = "tnum"
    )
)

@Composable
fun MuseVaultTheme(
    darkMode: Boolean,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalMusePalette provides musePalette(darkMode)) {
        MaterialTheme(
            colorScheme = if (darkMode) DarkMuseColorScheme else LightMuseColorScheme,
            typography = MuseTypography,
            content = content
        )
    }
}

@Composable
fun MonitorCanvasBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MuseColors.CanvasBg),
        content = content
    )
}

@Composable
fun EditorialCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    containerColor: Color = MuseColors.SurfaceWhite,
    borderColor: Color = MuseColors.BorderSubtle,
    borderWidth: Dp = 1.dp,
    shadowElevation: Dp = 0.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier,
            shape = shape,
            color = containerColor,
            border = BorderStroke(borderWidth, borderColor),
            shadowElevation = shadowElevation,
            content = content
        )
    } else {
        Surface(
            modifier = modifier,
            shape = shape,
            color = containerColor,
            border = BorderStroke(borderWidth, borderColor),
            shadowElevation = shadowElevation,
            content = content
        )
    }
}

fun avatarPresetVector(preset: AvatarIconPreset): ImageVector? = when (preset) {
    AvatarIconPreset.INITIALS -> null
    AvatarIconPreset.PERSON -> Icons.Rounded.Person
    AvatarIconPreset.HEADPHONES -> Icons.Rounded.Headphones
    AvatarIconPreset.WORK -> Icons.Rounded.WorkOutline
    AvatarIconPreset.CODE -> Icons.Rounded.Code
    AvatarIconPreset.FACE -> Icons.Rounded.Face
    AvatarIconPreset.BOLT -> Icons.Rounded.Bolt
}

@Composable
fun AccountAvatar(
    account: MuseAccount,
    size: Dp = 46.dp,
    showLiveDot: Boolean = false,
    modifier: Modifier = Modifier
) {
    val bitmap = remember(account.avatarPath) {
        account.avatarPath?.takeIf { File(it).exists() }?.let { path ->
            runCatching { BitmapFactory.decodeFile(path)?.asImageBitmap() }.getOrNull()
        }
    }
    val iconVector = avatarPresetVector(AvatarIconPreset.fromId(account.avatarIconId))

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = "Avatar ${account.label}",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .border(1.5.dp, account.accentColor.copy(alpha = 0.45f), CircleShape)
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(account.accentColor.copy(alpha = 0.14f))
                    .border(1.dp, account.accentColor.copy(alpha = 0.30f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (iconVector != null) {
                    Icon(
                        imageVector = iconVector,
                        contentDescription = "Avatar ${account.label}",
                        tint = account.accentColor,
                        modifier = Modifier.size(size * 0.48f)
                    )
                } else {
                    Text(
                        text = account.initials,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = (size.value * 0.33f).sp
                        ),
                        color = account.accentColor
                    )
                }
            }
        }

        if (showLiveDot) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(13.dp)
                    .clip(CircleShape)
                    .background(MuseColors.SurfaceWhite)
                    .padding(2.dp)
                    .clip(CircleShape)
                    .background(MuseColors.StatusLive)
            )
        }
    }
}
