package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.model.IconShapeOption
import com.example.ui.theme.LocalObsidianAppearance
import com.example.ui.theme.OriginalObsidianTokens
import com.example.ui.theme.toComposeColor
import kotlin.math.roundToInt

fun IconShapeOption.toComposeShape(): Shape = when (this) {
    IconShapeOption.SQUIRCLE -> RoundedCornerShape(16.dp)
    IconShapeOption.CIRCLE -> CircleShape
    IconShapeOption.ROUNDED_SQUARE -> RoundedCornerShape(10.dp)
    IconShapeOption.PEBBLE -> RoundedCornerShape(topStart = 20.dp, bottomEnd = 20.dp, topEnd = 10.dp, bottomStart = 10.dp)
    IconShapeOption.SHARP -> CutCornerShape(4.dp)
}

@Composable
fun ObsidianHeaderBar(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val appearance = LocalObsidianAppearance.current
    val primaryText = appearance.primaryTextColorHex.toComposeColor()
    val secondaryText = appearance.secondaryTextColorHex.toComposeColor()

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("header_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = primaryText
                )
            }
            Spacer(Modifier.width(4.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (trailing != null) {
            trailing()
        }
    }
}

@Composable
fun ObsidianFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val appearance = LocalObsidianAppearance.current
    val accent = appearance.accentColorHex.toComposeColor()
    val bgColor = if (selected) accent else OriginalObsidianTokens.PrimaryGlass
    val contentColor = if (selected) OriginalObsidianTokens.PureBlack else appearance.primaryTextColorHex.toComposeColor()
    val border = if (selected) null else BorderStroke(
        1.dp,
        appearance.borderColorHex.toComposeColor().copy(alpha = appearance.borderAlpha)
    )

    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(50),
        color = bgColor,
        border = border
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = contentColor,
                maxLines = 1
            )
        }
    }
}

@Composable
fun ObsidianActionPill(
    label: String,
    icon: ImageVector? = null,
    filledAccent: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val appearance = LocalObsidianAppearance.current
    val accent = appearance.accentColorHex.toComposeColor()
    val bg = if (filledAccent) accent else OriginalObsidianTokens.PrimaryGlass
    val fg = if (filledAccent) OriginalObsidianTokens.PureBlack else appearance.primaryTextColorHex.toComposeColor()
    val border = if (filledAccent) null else BorderStroke(
        1.dp,
        appearance.borderColorHex.toComposeColor().copy(alpha = appearance.borderAlpha + 0.06f)
    )

    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(50),
        color = bg,
        border = border
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 13.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = fg,
                maxLines = 1
            )
        }
    }
}

@Composable
fun ObsidianSliderRow(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    valueFormatter: (Float) -> String = { "${(it * 100).roundToInt()}%" },
    modifier: Modifier = Modifier
) {
    val appearance = LocalObsidianAppearance.current
    val accent = appearance.accentColorHex.toComposeColor()
    val primaryText = appearance.primaryTextColorHex.toComposeColor()
    val secondaryText = appearance.secondaryTextColorHex.toComposeColor()

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = label, style = MaterialTheme.typography.bodyMedium, color = primaryText)
            Text(text = valueFormatter(value), style = MaterialTheme.typography.labelLarge, color = secondaryText)
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = primaryText,
                activeTrackColor = accent,
                inactiveTrackColor = Color.White.copy(alpha = 0.14f)
            )
        )
    }
}

@Composable
fun ObsidianToggleRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val appearance = LocalObsidianAppearance.current
    val accent = appearance.accentColorHex.toComposeColor()
    val primaryText = appearance.primaryTextColorHex.toComposeColor()
    val secondaryText = appearance.secondaryTextColorHex.toComposeColor()

    Row(
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge, color = primaryText)
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = secondaryText)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = OriginalObsidianTokens.PureBlack,
                checkedTrackColor = accent,
                uncheckedThumbColor = OriginalObsidianTokens.SecondaryText,
                uncheckedTrackColor = OriginalObsidianTokens.DeepSurface,
                uncheckedBorderColor = OriginalObsidianTokens.GlassBorder
            )
        )
    }
}

@Composable
fun ObsidianDemoBadge(
    text: String = "Companion Preview · Demo Mode",
    modifier: Modifier = Modifier
) {
    val appearance = LocalObsidianAppearance.current
    val accent = appearance.accentColorHex.toComposeColor()
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(accent.copy(alpha = 0.16f))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = accent
        )
    }
}
