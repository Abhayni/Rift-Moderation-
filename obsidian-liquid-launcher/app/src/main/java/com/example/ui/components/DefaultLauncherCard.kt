package com.example.ui.components

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.SystemTelemetrySnapshot
import com.example.ui.theme.LocalObsidianAppearance
import com.example.ui.theme.OriginalObsidianTokens
import com.example.ui.theme.toComposeColor

/**
 * Builds an ActivityResultLauncher that opens Android's ROLE_HOME prompt (Android 10+)
 * or falls back cleanly to system Home App settings on older or customized OEMs.
 */
@Composable
fun rememberSetDefaultLauncherRequester(
    onRefreshTelemetry: () -> Unit,
    onOpenHomeSettingsFallback: () -> Unit,
    onEmitMessage: (String) -> Unit
): (forceSettingsPicker: Boolean) -> Unit {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        onRefreshTelemetry()
        if (isAppDefaultHome(context)) {
            onEmitMessage("Obsidian Liquid is now your Default Home UI")
        } else {
            onEmitMessage("Select Obsidian Liquid in Android Home app settings")
        }
    }

    return { forceSettingsPicker ->
        if (!forceSettingsPicker && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val rm = context.getSystemService(RoleManager::class.java)
            if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_HOME) && !rm.isRoleHeld(RoleManager.ROLE_HOME)) {
                runCatching {
                    launcher.launch(rm.createRequestRoleIntent(RoleManager.ROLE_HOME))
                }.onFailure {
                    openHomeSettingsDirect(context, launcher::launch, onOpenHomeSettingsFallback)
                }
            } else {
                openHomeSettingsDirect(context, launcher::launch, onOpenHomeSettingsFallback)
            }
        } else {
            openHomeSettingsDirect(context, launcher::launch, onOpenHomeSettingsFallback)
        }
    }
}

private fun openHomeSettingsDirect(
    context: Context,
    launchForResult: (Intent) -> Unit,
    fallback: () -> Unit
) {
    runCatching {
        launchForResult(Intent(Settings.ACTION_HOME_SETTINGS))
    }.onFailure {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }.onFailure { fallback() }
    }
}

private fun isAppDefaultHome(context: Context): Boolean {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val rm = context.getSystemService(RoleManager::class.java)
        if (rm?.isRoleHeld(RoleManager.ROLE_HOME) == true) return true
    }
    return runCatching {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val resolved = context.packageManager.resolveActivity(intent, 0)
        resolved?.activityInfo?.packageName == context.packageName
    }.getOrDefault(false)
}

/**
 * Sleek monochrome Liquid Glass Home Screen prompt shown while Obsidian Liquid is not yet the Default Home UI.
 */
@Composable
fun DefaultLauncherCompactBanner(
    telemetry: SystemTelemetrySnapshot,
    onRefreshTelemetry: () -> Unit,
    onOpenHomeSettingsFallback: () -> Unit,
    onEmitMessage: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val appearance = LocalObsidianAppearance.current
    val primaryText = appearance.primaryTextColorHex.toComposeColor()
    val secondaryText = appearance.secondaryTextColorHex.toComposeColor()
    val requestDefaultLauncher = rememberSetDefaultLauncherRequester(
        onRefreshTelemetry = onRefreshTelemetry,
        onOpenHomeSettingsFallback = onOpenHomeSettingsFallback,
        onEmitMessage = onEmitMessage
    )

    ObsidianGlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_default_launcher_banner"),
        appearance = appearance,
        cornerRadiusOverride = 22f,
        transparencyOverride = 0.72f,
        contentPadding = 10.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(OriginalObsidianTokens.StrongGlass)
                    .border(0.8.dp, OriginalObsidianTokens.GlassBorder, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Home,
                    contentDescription = "Default Home UI",
                    tint = primaryText,
                    modifier = Modifier.size(18.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Set as Default UI Launcher",
                    style = MaterialTheme.typography.labelLarge,
                    color = primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Current: ${telemetry.currentDefaultLauncherName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Box(
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(RoundedCornerShape(50))
                    .background(OriginalObsidianTokens.PrimaryText)
                    .clickable { requestDefaultLauncher(false) }
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .testTag("home_set_default_launcher_btn"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Set Default",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = OriginalObsidianTokens.PureBlack
                )
            }

            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("home_dismiss_default_banner_btn")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Dismiss default launcher prompt",
                    tint = secondaryText,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

/**
 * Full monochrome Liquid Glass status card used in Customization Center and Home Screen Studio.
 */
@Composable
fun DefaultLauncherStatusCard(
    telemetry: SystemTelemetrySnapshot,
    onRefreshTelemetry: () -> Unit,
    onOpenHomeSettingsFallback: () -> Unit,
    onEmitMessage: (String) -> Unit,
    buttonTestTag: String = "set_default_launcher_btn",
    modifier: Modifier = Modifier
) {
    val appearance = LocalObsidianAppearance.current
    val primaryText = appearance.primaryTextColorHex.toComposeColor()
    val secondaryText = appearance.secondaryTextColorHex.toComposeColor()
    val accent = appearance.accentColorHex.toComposeColor()
    val isDefault = telemetry.isDefaultLauncher

    val requestDefaultLauncher = rememberSetDefaultLauncherRequester(
        onRefreshTelemetry = onRefreshTelemetry,
        onOpenHomeSettingsFallback = onOpenHomeSettingsFallback,
        onEmitMessage = onEmitMessage
    )

    ObsidianGlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("default_launcher_status_card"),
        appearance = appearance
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(OriginalObsidianTokens.StrongGlass)
                            .border(0.8.dp, OriginalObsidianTokens.GlassBorder, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isDefault) Icons.Rounded.CheckCircle else Icons.Rounded.Home,
                            contentDescription = "Default Launcher Role",
                            tint = if (isDefault) accent else primaryText,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Default UI Launcher",
                            style = MaterialTheme.typography.titleMedium,
                            color = primaryText
                        )
                        Text(
                            text = if (isDefault) "Active · Obsidian Liquid handles Home"
                            else "Current: ${telemetry.currentDefaultLauncherName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = secondaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(Modifier.width(8.dp))

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (isDefault) OriginalObsidianTokens.PrimaryText.copy(alpha = 0.14f)
                            else OriginalObsidianTokens.SecondaryGlass
                        )
                        .border(0.8.dp, OriginalObsidianTokens.GlassBorder, RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (isDefault) "Active" else "Not Set",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isDefault) primaryText else secondaryText
                    )
                }
            }

            Text(
                text = if (isDefault) {
                    "Pressing Home always returns to Obsidian Liquid. You can switch your default Home app anytime in Android settings."
                } else {
                    "Set Obsidian Liquid as your system Home app so pressing Home launches directly into your Liquid Glass workspace."
                },
                style = MaterialTheme.typography.bodySmall,
                color = secondaryText
            )

            ObsidianActionPill(
                label = if (isDefault) "Switch Default Launcher in Settings" else "Set as Default UI Launcher",
                icon = if (isDefault) Icons.Rounded.CheckCircle else Icons.Rounded.Home,
                filledAccent = !isDefault,
                onClick = { requestDefaultLauncher(isDefault) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(buttonTestTag)
            )
        }
    }
}
