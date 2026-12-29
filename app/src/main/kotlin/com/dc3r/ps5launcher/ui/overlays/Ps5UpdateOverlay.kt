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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.SystemUpdateAlt
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dc3r.ps5launcher.model.UpdateStatus
import com.dc3r.ps5launcher.model.UpdateUiState
import com.dc3r.ps5launcher.ui.components.PsButtonPrompt
import com.dc3r.ps5launcher.ui.components.PsFaceButton
import com.dc3r.ps5launcher.ui.theme.Ps5ElectricBlue
import com.dc3r.ps5launcher.ui.theme.Ps5FocusWhite
import com.dc3r.ps5launcher.ui.theme.Ps5GlassStroke
import com.dc3r.ps5launcher.ui.theme.Ps5GlowCyan
import com.dc3r.ps5launcher.ui.theme.Ps5TextMuted
import com.dc3r.ps5launcher.ui.theme.Ps5TextPrimary
import com.dc3r.ps5launcher.ui.theme.Ps5TextSecondary
import com.dc3r.ps5launcher.ui.theme.Ps5VoidBlack
import com.dc3r.ps5launcher.ui.theme.PsCircleRed
import java.util.Locale

/**
 * Floating PlayStation 5 "System Software Update Available" toast/banner shown on the launcher Home screen
 * whenever a newer GitHub release is detected.
 */
@Composable
fun Ps5UpdateBanner(
    updateState: UpdateUiState,
    onOpenUpdate: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val update = updateState.availableUpdate ?: return
    val statusLine = when (updateState.status) {
        UpdateStatus.DOWNLOADING -> {
            val pct = (updateState.downloadProgress * 100).toInt()
            "Downloading update… $pct%"
        }
        UpdateStatus.READY_TO_INSTALL -> "Ready to install • Tap to finish"
        else -> "Version ${update.versionName} available • Tap to update"
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 16.dp,
                shape = RoundedCornerShape(20.dp),
                ambientColor = Ps5GlowCyan,
                spotColor = Ps5ElectricBlue
            )
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        Color(0xF212264D),
                        Color(0xEC0D1831)
                    )
                )
            )
            .border(1.2.dp, Ps5GlowCyan.copy(alpha = 0.72f), RoundedCornerShape(20.dp))
            .clickable(onClick = onOpenUpdate)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(Ps5ElectricBlue.copy(alpha = 0.48f))
                .border(1.dp, Ps5GlowCyan, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.SystemUpdateAlt,
                contentDescription = "Update available",
                tint = Ps5FocusWhite,
                modifier = Modifier.size(19.dp)
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "UPDATE AVAILABLE",
                style = MaterialTheme.typography.labelSmall,
                color = Ps5GlowCyan
            )
            Text(
                text = statusLine,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = Ps5FocusWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(Color(0x33FFFFFF))
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = "Dismiss update banner",
                tint = Ps5FocusWhite,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

/**
 * Full PS5-styled "Launcher Software Update" modal showing version diff, GitHub release notes,
 * live download progress, and 1-tap Install button.
 */
@Composable
fun Ps5UpdateOverlay(
    updateState: UpdateUiState,
    coloredPrompts: Boolean,
    onCheckAgain: () -> Unit,
    onDownload: () -> Unit,
    onInstall: () -> Unit,
    onOpenInBrowser: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    val backdropInteraction = remember { MutableInteractionSource() }
    val cardInteraction = remember { MutableInteractionSource() }
    val update = updateState.availableUpdate

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xCC040814))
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
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(Color(0xF5101A30))
                .border(1.dp, Ps5GlassStroke, RoundedCornerShape(26.dp))
                .clickable(
                    interactionSource = cardInteraction,
                    indication = null,
                    onClick = {}
                )
                .padding(22.dp)
        ) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(listOf(Ps5ElectricBlue, Ps5GlowCyan))
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.SystemUpdateAlt,
                        contentDescription = null,
                        tint = Ps5FocusWhite,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "GITHUB UPDATE",
                        style = MaterialTheme.typography.labelSmall,
                        color = Ps5GlowCyan
                    )
                    Text(
                        text = update?.title ?: "PS5 Launcher Update",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Ps5TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (update != null) {
                            "Installed v${updateState.currentVersionName}  →  New v${update.versionName}"
                        } else {
                            "Installed v${updateState.currentVersionName}"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = Ps5TextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = Color(0x26FFFFFF))
            Spacer(modifier = Modifier.height(12.dp))

            // Release notes or status body
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (update != null && update.releaseNotes.isNotBlank()) {
                    Text(
                        text = "WHAT'S NEW",
                        style = MaterialTheme.typography.labelSmall,
                        color = Ps5TextMuted
                    )
                    Text(
                        text = update.releaseNotes,
                        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                        color = Ps5TextPrimary
                    )
                }

                if (updateState.status == UpdateStatus.DOWNLOADING) {
                    Spacer(modifier = Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { updateState.downloadProgress },
                        color = Ps5GlowCyan,
                        trackColor = Color(0x33FFFFFF),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(50))
                    )
                    val mbDown = updateState.downloadedBytes / (1024f * 1024f)
                    val progressText = if (updateState.totalBytes > 0L) {
                        val mbTotal = updateState.totalBytes / (1024f * 1024f)
                        String.format(
                            Locale.US,
                            "Downloading %.2f / %.2f MB (%d%%)",
                            mbDown,
                            mbTotal,
                            (updateState.downloadProgress * 100).toInt()
                        )
                    } else {
                        String.format(Locale.US, "Downloading %.2f MB…", mbDown)
                    }
                    Text(
                        text = progressText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Ps5GlowCyan
                    )
                }

                if (updateState.status == UpdateStatus.READY_TO_INSTALL) {
                    Text(
                        text = "Download complete! Tap Install Update below to launch the Android installer.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Ps5GlowCyan
                    )
                }

                if (!updateState.errorMessage.isNullOrBlank()) {
                    Text(
                        text = updateState.errorMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = PsCircleRed
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Primary Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                when {
                    updateState.status == UpdateStatus.READY_TO_INSTALL -> {
                        UpdatePrimaryPillButton(
                            label = "Install Update",
                            onClick = onInstall,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    updateState.status == UpdateStatus.DOWNLOADING -> {
                        UpdateSecondaryPillButton(
                            label = "Downloading…",
                            onClick = {},
                            modifier = Modifier.weight(1f)
                        )
                    }
                    update != null -> {
                        UpdatePrimaryPillButton(
                            label = "Download & Install",
                            onClick = onDownload,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    updateState.requiresAuthToken -> {
                        UpdatePrimaryPillButton(
                            label = "Open Token Settings",
                            onClick = onOpenSettings,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    else -> {
                        UpdatePrimaryPillButton(
                            label = "Check Again",
                            onClick = onCheckAgain,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                if (update != null) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Color(0x33FFFFFF))
                            .border(1.dp, Ps5GlassStroke, CircleShape)
                            .clickable(onClick = onOpenInBrowser),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                            contentDescription = "Open release on GitHub",
                            tint = Ps5FocusWhite,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                PsButtonPrompt(
                    button = PsFaceButton.CIRCLE,
                    label = "Later",
                    colored = coloredPrompts,
                    onClick = onDismiss
                )
            }
        }
    }
}

@Composable
private fun UpdatePrimaryPillButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(50))
            .background(Ps5FocusWhite)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Outlined.Download,
            contentDescription = null,
            tint = Ps5VoidBlack,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = Ps5VoidBlack
        )
    }
}

@Composable
private fun UpdateSecondaryPillButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(50))
            .background(Color(0x33FFFFFF))
            .border(1.dp, Ps5GlassStroke, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = Ps5TextSecondary
        )
    }
}
