package com.dc3r.ps5launcher.ui.overlays

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dc3r.ps5launcher.model.LauncherApp
import com.dc3r.ps5launcher.ui.AppOptionAction
import com.dc3r.ps5launcher.ui.AppOptionEntry
import com.dc3r.ps5launcher.ui.components.Ps5AppCoverVisual
import com.dc3r.ps5launcher.ui.components.PsButtonPrompt
import com.dc3r.ps5launcher.ui.components.PsFaceButton
import com.dc3r.ps5launcher.ui.theme.Ps5FocusWhite
import com.dc3r.ps5launcher.ui.theme.Ps5GlassStroke
import com.dc3r.ps5launcher.ui.theme.Ps5GlowCyan
import com.dc3r.ps5launcher.ui.theme.Ps5TextMuted
import com.dc3r.ps5launcher.ui.theme.Ps5TextPrimary
import com.dc3r.ps5launcher.ui.theme.PsCircleRed

@Composable
fun Ps5AppOptionsOverlay(
    app: LauncherApp,
    options: List<AppOptionEntry>,
    selectedIndex: Int,
    coloredPrompts: Boolean,
    onSelectOption: (AppOptionAction) -> Unit,
    onDismiss: () -> Unit
) {
    val backdropInteraction = remember { MutableInteractionSource() }
    val cardInteraction = remember { MutableInteractionSource() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xBD040814))
            .clickable(
                interactionSource = backdropInteraction,
                indication = null,
                onClick = onDismiss
            )
            .systemBarsPadding()
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(Color(0xF5111A2E))
                .border(1.dp, Ps5GlassStroke, RoundedCornerShape(24.dp))
                .clickable(
                    interactionSource = cardInteraction,
                    indication = null,
                    onClick = {}
                )
                .padding(20.dp)
        ) {
            // App Summary Header
            Row(verticalAlignment = Alignment.CenterVertically) {
                Ps5AppCoverVisual(
                    app = app,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.dp, Color(0x45FFFFFF), RoundedCornerShape(14.dp))
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = app.badgeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = Ps5GlowCyan
                    )
                    Text(
                        text = app.label,
                        style = MaterialTheme.typography.headlineSmall,
                        color = Ps5TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "v${app.versionName}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Ps5TextMuted
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = Color(0x26FFFFFF))
            Spacer(modifier = Modifier.height(10.dp))

            // Option Rows
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                options.forEachIndexed { index, entry ->
                    val isSelected = index == selectedIndex
                    val labelColor = when {
                        entry.isDestructive -> PsCircleRed
                        isSelected -> Ps5FocusWhite
                        else -> Ps5TextPrimary
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (isSelected) Color(0x442A4880) else Color.Transparent
                            )
                            .then(
                                if (isSelected) {
                                    Modifier.border(1.5.dp, Ps5FocusWhite, RoundedCornerShape(14.dp))
                                } else {
                                    Modifier
                                }
                            )
                            .clickable { onSelectOption(entry.action) }
                            .padding(horizontal = 14.dp, vertical = 11.dp)
                    ) {
                        Text(
                            text = entry.label,
                            style = MaterialTheme.typography.titleMedium,
                            color = labelColor,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        )
                        if (entry.subtitle != null) {
                            Text(
                                text = entry.subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Ps5TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                val focusedEntry = options.getOrNull(selectedIndex)
                if (focusedEntry != null) {
                    PsButtonPrompt(
                        button = PsFaceButton.CROSS,
                        label = "Select",
                        colored = coloredPrompts,
                        onClick = { onSelectOption(focusedEntry.action) }
                    )
                }
                PsButtonPrompt(
                    button = PsFaceButton.CIRCLE,
                    label = "Back",
                    colored = coloredPrompts,
                    onClick = onDismiss
                )
            }
        }
    }
}
