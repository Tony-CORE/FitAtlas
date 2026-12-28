package com.fitatlas.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.fitatlas.app.data.BodyPart
import com.fitatlas.app.ui.theme.EyebrowStyle
import com.fitatlas.app.ui.theme.FitTheme

/** Top header used on every inner screen. */
@Composable
fun ScreenHeader(
    title: String,
    modifier: Modifier = Modifier,
    eyebrow: String? = null,
    subtitle: String? = null,
    accent: Color = MaterialTheme.colorScheme.primary,
    onBack: (() -> Unit)? = null,
    horizontalPadding: Dp = 20.dp,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Column(modifier.fillMaxWidth().padding(horizontal = horizontalPadding).padding(top = 8.dp, bottom = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().height(48.dp)) {
            if (onBack != null) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.size(40.dp).clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
            }
            Spacer(Modifier.weight(1f))
            actions()
        }
        Spacer(Modifier.height(8.dp))
        if (eyebrow != null) {
            Text(eyebrow.uppercase(), style = EyebrowStyle, color = accent)
            Spacer(Modifier.height(6.dp))
        }
        Text(title, style = MaterialTheme.typography.headlineMedium)
        if (subtitle != null) {
            Spacer(Modifier.height(6.dp))
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = FitTheme.extra.muted)
        }
    }
}

@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    containerColor: Color = FitTheme.extra.card,
    content: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(20.dp)
    Surface(
        modifier = modifier
            .clip(shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = shape,
        color = containerColor,
        border = BorderStroke(1.dp, FitTheme.extra.cardBorder),
    ) { content() }
}

@Composable
fun IconBadge(icon: ImageVector, accent: Color, size: Int = 44) {
    Box(
        modifier = Modifier.size(size.dp).clip(RoundedCornerShape((size / 3).dp))
            .background(accent.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size((size * 0.55f).dp))
    }
}

@Composable
fun Pill(text: String, color: Color = FitTheme.extra.muted, filled: Boolean = false) {
    val bg = if (filled) color.copy(alpha = 0.16f) else Color.Transparent
    Box(
        modifier = Modifier.clip(RoundedCornerShape(50))
            .background(bg)
            .then(if (filled) Modifier else Modifier.border(1.dp, FitTheme.extra.cardBorder, RoundedCornerShape(50)))
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Text(text, style = MaterialTheme.typography.labelMedium, color = color, maxLines = 1)
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, action: (@Composable () -> Unit)? = null) {
    Row(
        modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(top = 20.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        action?.invoke()
    }
}

/** Standard list row card: accent stripe, title, subtitle, pills, chevron. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ListRowCard(
    title: String,
    accent: Color,
    modifier: Modifier = Modifier,
    leading: String? = null,
    subtitle: String? = null,
    pills: List<String> = emptyList(),
    favorite: Boolean = false,
    has3d: Boolean = false,
    onClick: () -> Unit,
) {
    AppCard(modifier = modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 5.dp), onClick = onClick) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            if (leading != null) {
                Box(
                    Modifier.size(36.dp).clip(CircleShape).background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(leading, color = accent, style = MaterialTheme.typography.labelLarge)
                }
                Spacer(Modifier.width(14.dp))
            } else {
                Box(Modifier.width(4.dp).height(40.dp).clip(RoundedCornerShape(2.dp)).background(accent))
                Spacer(Modifier.width(14.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (subtitle != null) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        subtitle, style = MaterialTheme.typography.bodySmall, color = FitTheme.extra.muted,
                        maxLines = 2, overflow = TextOverflow.Ellipsis,
                    )
                }
                if (pills.isNotEmpty() || has3d) {
                    Spacer(Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (has3d) com.fitatlas.app.ui.three.ThreeDBadge(accent)
                        pills.forEach { Pill(it) }
                    }
                }
            }
            Spacer(Modifier.width(8.dp))
            if (favorite) Icon(Icons.Rounded.Favorite, contentDescription = "Saved", tint = accent, modifier = Modifier.size(20.dp))
            else Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = FitTheme.extra.muted)
        }
    }
}

/** Chips showing which muscles/joints an exercise targets. Tap one to see everything that trains it. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BodyPartChips(parts: List<BodyPart>, accent: Color, primary: Boolean, onClick: (BodyPart) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        parts.forEach { part ->
            val shape = RoundedCornerShape(50)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clip(shape)
                    .background(if (primary) accent.copy(alpha = 0.18f) else Color.Transparent)
                    .border(1.dp, if (primary) accent.copy(alpha = 0.5f) else FitTheme.extra.cardBorder, shape)
                    .clickable { onClick(part) }
                    .padding(horizontal = 12.dp, vertical = 7.dp),
            ) {
                Text(
                    part.name,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = if (primary) FontWeight.SemiBold else FontWeight.Medium),
                    color = if (primary) accent else MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

@Composable
fun StatTile(value: String, label: String, accent: Color, modifier: Modifier = Modifier) {
    AppCard(modifier) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Text(value, style = MaterialTheme.typography.headlineSmall, color = accent)
            Text(label, style = MaterialTheme.typography.labelMedium, color = FitTheme.extra.muted)
        }
    }
}

@Composable
fun EmptyState(icon: ImageVector, title: String, message: String) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 40.dp, vertical = 60.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        IconBadge(icon, MaterialTheme.colorScheme.primary, size = 64)
        Spacer(Modifier.height(16.dp))
        Text(title, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(6.dp))
        Text(message, style = MaterialTheme.typography.bodyMedium, color = FitTheme.extra.muted,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center)
    }
}
