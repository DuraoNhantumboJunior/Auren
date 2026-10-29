package com.duraojnr.auren.ui.designsystem

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.duraojnr.auren.ui.theme.AppColors

/**
 * iOS "inset grouped" list section: optional header, rows on one rounded
 * card with separators aligned to the text, optional footer.
 */
@Composable
fun InsetGroupedSection(
    modifier: Modifier = Modifier,
    header: String? = null,
    footer: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier) {
        if (header != null) {
            Text(
                header,
                style = MaterialTheme.typography.titleSmall,
                color = AppColors.TextPrimary,
                modifier = Modifier.padding(start = 4.dp, bottom = 8.dp).semantics { heading() },
            )
        }
        ContentCard(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large) {
            Column(content = content)
        }
        if (footer != null) {
            Text(
                footer,
                style = MaterialTheme.typography.bodySmall,
                color = AppColors.Muted,
                modifier = Modifier.padding(start = 4.dp, top = 6.dp),
            )
        }
    }
}

/** What sits at the trailing edge of a [GroupedRow]. */
sealed interface RowAccessory {
    /** Drill-down to another screen. */
    data object Chevron : RowAccessory
    /** The selected option in a single-choice list. */
    data object Checkmark : RowAccessory
    data object None : RowAccessory
}

private val GroupedLeadingSize = 28.dp

/**
 * A row inside an [InsetGroupedSection]. [showDivider] draws the separator
 * under it, starting where the text starts (not under the icon).
 */
@Composable
fun GroupedRow(
    title: String,
    /** null = informational row (no tap target). */
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    iconTint: androidx.compose.ui.graphics.Color = AppColors.Signal,
    value: String? = null,
    accessory: RowAccessory = RowAccessory.Chevron,
    role: Role = Role.Button,
    showDivider: Boolean = false,
) {
    Column(modifier) {
        Row(
            Modifier
                .fillMaxWidth()
                .then(if (onClick != null) Modifier.clickable(role = role, onClick = onClick) else Modifier)
                .heightIn(min = 52.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(GroupedLeadingSize))
                Spacer(Modifier.width(14.dp))
            }
            Text(
                title,
                style = MaterialTheme.typography.bodyLarge,
                color = AppColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(vertical = 12.dp),
            )
            if (value != null) {
                Text(value, style = MaterialTheme.typography.bodyMedium, color = AppColors.Muted, maxLines = 1)
                Spacer(Modifier.width(4.dp))
            }
            when (accessory) {
                RowAccessory.Chevron -> Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = AppColors.Muted)
                RowAccessory.Checkmark -> Icon(Icons.Rounded.Check, contentDescription = null, tint = AppColors.TextPrimary)
                RowAccessory.None -> Box(Modifier.size(24.dp))
            }
        }
        if (showDivider) {
            val textStart = if (icon != null) 16.dp + GroupedLeadingSize + 14.dp else 16.dp
            HorizontalDivider(Modifier.padding(start = textStart), thickness = 0.5.dp, color = AppColors.Line)
        }
    }
}
