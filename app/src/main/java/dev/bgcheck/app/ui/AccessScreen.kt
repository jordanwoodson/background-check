package dev.bgcheck.app.ui

import android.content.Intent
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.bgcheck.app.data.AccessState
import dev.bgcheck.app.data.UiState
import dev.bgcheck.app.ui.network.*
import dev.bgcheck.network.data.common.RootStatus
import dev.bgcheck.network.data.common.ShizukuStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal fun accessStatusLabel(access: AccessState): String = when (access) {
    AccessState.READY -> "Connected"
    AccessState.CHECKING -> "Checking…"
    AccessState.CONNECTING -> "Connecting…"
    AccessState.NEEDS_PERMISSION -> "Allow access"
    AccessState.NOT_RUNNING -> "Set up access"
    AccessState.ERROR -> "Reconnect"
}

@Composable
internal fun AccessScreen(
    state: UiState,
    onConnect: () -> Unit,
    onOpenShizuku: () -> Unit,
    onOpenWirelessSettings: () -> Unit,
    onOpenFirewallSettings: () -> Unit = {},
) {
    val context = LocalContext.current
    val ready = state.access == AccessState.READY
    val connecting = state.access in setOf(AccessState.CHECKING, AccessState.CONNECTING)
    val list = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val settingsModel = networkSettingsViewModel()
    val settingsState by settingsModel.uiState.collectAsStateWithLifecycle()
    val root by settingsModel.rootStatus.collectAsStateWithLifecycle()
    val shizuku by settingsModel.shizukuStatus.collectAsStateWithLifecycle()
    val hasRoot = root == RootStatus.ROOTED_WITH_PERMISSION
    val hasShizuku = shizuku == ShizukuStatus.RUNNING_WITH_PERMISSION
    val backup = rememberNetworkSettingsBackupActions(settingsModel)
    val firewallPermissions = rememberFirewallPermissionsContent(onShowShizuku = { scope.launch { list.animateScrollToItem(1) } })
    val twoPane = LocalFoldSpec.current.twoPane
    val helpList = rememberLazyListState()

    var logs by rememberSaveable { mutableStateOf(false) }
    var confirmCriticalUninstall by rememberSaveable { mutableStateOf(false) }
    var license by rememberSaveable { mutableStateOf(false) }
    var licenseText by remember { mutableStateOf<String?>(null) }
    var infoMessage by rememberSaveable { mutableStateOf<String?>(null) }

    LifecycleResumeEffect(settingsModel) {
        settingsModel.refreshWorkProfileAvailability()
        onPauseOrDispose {}
    }
    LaunchedEffect(license) {
        if (license && licenseText == null) licenseText = withContext(Dispatchers.IO) {
            runCatching { context.assets.open("DE1984-LICENSE.txt").bufferedReader().use { it.readText() } }
                .getOrElse { "Could not read DE1984-LICENSE.txt: ${it.message}" }
        }
    }

    if (logs) {
        NetworkLogsScreen { logs = false }
        return
    }

    // The connection itself. Unfolded, it stays on the left while setup help, permissions and settings scroll on the right.
    val connection: LazyListScope.() -> Unit = {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Eyebrow("settings / access")
                Text("Settings & access", style = MaterialTheme.typography.headlineLarge, modifier = Modifier.semantics { heading() })
                Text(if (ready) "Connected on this device. Manage permissions, app preferences and backups." else "Enable process readings and app controls, or adjust app settings.", style = MaterialTheme.typography.bodyMedium, color = Muted)
            }
        }
        item {
            Card(shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = Panel), border = BorderStroke(1.dp, if (ready) Green.copy(alpha = 0.4f) else Outline)) {
                Column(Modifier.fillMaxWidth().animateContentSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(if (ready) Icons.Rounded.CheckCircle else Icons.Rounded.Key, null, tint = if (ready) Green else Purple, modifier = Modifier.size(28.dp))
                        Text(when (state.access) {
                            AccessState.READY -> "You’re connected"
                            AccessState.CHECKING -> "Checking access"
                            AccessState.CONNECTING -> "Connecting to Shizuku"
                            AccessState.NEEDS_PERMISSION -> "Allow Background Check"
                            AccessState.NOT_RUNNING -> "Start Shizuku"
                            AccessState.ERROR -> "Let’s reconnect"
                        }, style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
                    }
                    Text(when (state.access) {
                        AccessState.READY -> "Process readings, battery estimates and verified app controls are available."
                        AccessState.NEEDS_PERMISSION -> state.accessMessage ?: "Shizuku is running. Grant access, then choose Allow in the permission prompt."
                        AccessState.CHECKING, AccessState.CONNECTING -> "Waiting for Shizuku to respond…"
                        AccessState.ERROR -> state.accessMessage ?: "Check that Shizuku is running, then try again."
                        AccessState.NOT_RUNNING -> "Open Shizuku and start its service, then return here. Your connection will be checked automatically."
                    }, style = MaterialTheme.typography.bodyMedium, color = Muted)
                    if (connecting) LinearProgressIndicator(Modifier.fillMaxWidth().semantics { contentDescription = "Checking Shizuku connection" })
                    if (!ready && !connecting) {
                        Button(onClick = if (state.access == AccessState.NOT_RUNNING) onOpenShizuku else onConnect,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp), shape = RoundedCornerShape(24.dp)) {
                            Text(when (state.access) {
                                AccessState.NEEDS_PERMISSION -> "Grant access"
                                AccessState.NOT_RUNNING -> "Open Shizuku"
                                else -> "Try again"
                            }, Modifier.weight(1f))
                            Icon(Icons.Rounded.ArrowForward, null, Modifier.size(18.dp))
                        }
                        if (state.access == AccessState.NOT_RUNNING) TextButton(onClick = onConnect, modifier = Modifier.fillMaxWidth()) { Text("Check connection") }
                        else TextButton(onClick = onOpenShizuku, modifier = Modifier.fillMaxWidth()) { Text("Open Shizuku") }
                    }
                }
            }
        }
        if (ready) item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Access enabled", style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
                Capability("Processes & resources", "Inspect CPU, memory and running apps.")
                Capability("Battery estimates", "Explore Android’s battery history.")
                Capability("App controls", "Review settings, make changes and restore them.")
            }
        }
    }
    val help: LazyListScope.() -> Unit = {
        item {
            // A newly connected session always starts with onboarding tucked away.
            key(ready) {
                Disclosure("Connection help", summary = if (ready) "Restart or troubleshoot Shizuku" else "Pairing, setup and troubleshooting") {
                    Text("Shizuku uses Android’s wireless debugging to provide access with your permission. No root is needed.", style = MaterialTheme.typography.bodyMedium, color = Muted)
                    SetupStep("01", "Open Shizuku", "Install Shizuku if needed, then choose Start via wireless debugging.", "Open Shizuku", onOpenShizuku)
                    SetupStep("02", "Pair with wireless debugging", "In Developer options, enable Wireless debugging. Open Pair device with pairing code and enter the code in Shizuku’s pairing notification.", "Wireless debugging settings", onOpenWirelessSettings)
                    SetupStep("03", "Start, then allow access", "Tap Start in Shizuku. Return here and allow Background Check when prompted.", if (state.access == AccessState.NEEDS_PERMISSION) "Grant access" else "Check connection", onConnect, !connecting)
                    InfoCard("After a restart", "Start Shizuku again after restarting your phone. Your installed app list remains available without a connection.", Icons.Rounded.Refresh)
                }
            }
        }
        item { FirewallPermissionsSection(firewallPermissions) }
        item {
            NetworkSettingsCard("App settings") {
                NetworkSettingsToggle(
                    title = "Work profile support",
                    description = if (!settingsState.workProfilePresent) "No work profile detected on this device."
                    else "Show work-profile apps, profile filters and profile labels across Background Check.",
                    checked = settingsState.effectiveWorkProfileSupport,
                    tag = "app-settings-work-profiles",
                    enabled = settingsState.workProfilePresent && !settingsState.isLoading,
                    onChange = settingsModel::setWorkProfileSupport,
                )
                HorizontalDivider(color = Outline)
                NetworkSettingsToggle(
                    title = "Allow uninstalling critical packages",
                    description = "Allow removal of packages Android may need to work. Requires confirmation per app.",
                    checked = settingsState.allowCriticalPackageUninstall,
                    tag = "app-settings-critical-uninstall",
                    onChange = { if (it) confirmCriticalUninstall = true else settingsModel.setAllowCriticalPackageUninstall(false) },
                )
                HorizontalDivider(color = Outline)
                NetworkSettingsAction(
                    title = "Firewall settings",
                    description = "Default policy, backend, boot protection, behavior and captive portal.",
                    tag = "app-settings-firewall",
                    onClick = onOpenFirewallSettings,
                )
            }
        }
        item {
            NetworkSettingsCard("Backup and package lists") {
                NetworkSettingsAction("Back up firewall rules", "Save a JSON backup of your rules.", "app-settings-backup-rules", !settingsState.isLoading, backup.backup)
                NetworkSettingsAction("Restore firewall rules", "Preview a JSON backup, then merge or replace your rules.", "app-settings-restore-rules", !settingsState.isLoading, backup.restore)
                NetworkSettingsAction("Export retained-package list", if (settingsState.effectiveWorkProfileSupport) "Save removed system packages with their profile identities." else "Save removed system packages.", "app-settings-export-packages", (hasRoot || hasShizuku) && !settingsState.isLoading, backup.export)
                NetworkSettingsAction("Import retained-package list", if (settingsState.effectiveWorkProfileSupport) "Preview apps to uninstall from the profiles in a saved list." else "Preview apps to uninstall from a saved list.", "app-settings-import-packages", (hasRoot || hasShizuku) && !settingsState.isLoading, backup.import)
                if (!hasRoot && !hasShizuku) Text("Package-list export and import require root or Shizuku access.", style = MaterialTheme.typography.bodySmall, color = Orange)
            }
        }
        item {
            NetworkSettingsCard("Diagnostics and about") {
                NetworkSettingsAction("App logs", "View, clear or share firewall diagnostics.", "app-settings-logs") { logs = true }
                HorizontalDivider(color = Outline)
                ResourceValue("App version", "${settingsState.appVersion} (${settingsState.buildNumber})")
                Text("Firewall and package controls adapted from De1984 (MIT, Copyright 2025 Doru Moraru).", style = MaterialTheme.typography.bodySmall, color = Muted)
                NetworkSettingsAction("De1984 upstream", "github.com/dorumrr/de1984", "app-settings-upstream") {
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, "https://github.com/dorumrr/de1984".toUri())) }
                        .onFailure { infoMessage = "Could not open the upstream link: ${it.message}" }
                }
                NetworkSettingsAction("DE1984-LICENSE.txt", "Read the bundled MIT license and copyright notice.", "app-settings-license") { license = true }
            }
        }
    }
    val local: LazyListScope.() -> Unit = {
        item { InfoCard("Local by design", "No internet permission or analytics. Resource sampling runs while Monitor is open. Your data stays on this device.", Icons.Rounded.Shield, accent = Green) }
    }
    if (twoPane) Panes(
        primary = {
            LazyColumn(modifier = Modifier.testTag("access-list"), state = list, contentPadding = panePadding(Pane.PRIMARY), verticalArrangement = Arrangement.spacedBy(20.dp)) { connection(); local() }
        },
        secondary = {
            LazyColumn(modifier = Modifier.testTag("access-list-secondary"), state = helpList, contentPadding = panePadding(Pane.SECONDARY), verticalArrangement = Arrangement.spacedBy(20.dp)) { help() }
        },
    ) else LazyColumn(modifier = Modifier.testTag("access-list"), state = list, contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        connection(); help(); local()
    }

    if (confirmCriticalUninstall) {
        NetworkSettingsDialog(
            title = "Allow critical package removal?",
            message = "Removing system-critical packages can stop Android from working or prevent your phone from booting. Recovery may require a factory reset. Enable only if you understand these effects.",
            onDismiss = { confirmCriticalUninstall = false },
            confirm = "Continue",
            cancel = "Cancel",
            onConfirm = {
                confirmCriticalUninstall = false
                settingsModel.setAllowCriticalPackageUninstall(true)
            },
        )
    }
    settingsState.error?.let { NetworkSettingsDialog("Could not change settings", it, settingsModel::clearError) }
    settingsState.message?.let { NetworkSettingsDialog(settingsState.messageTitleRes?.let(context::getString) ?: "Success", it, settingsModel::clearMessage) }
    infoMessage?.let { NetworkSettingsDialog("About", it, { infoMessage = null }) }
    if (license) NetworkSettingsDialog("De1984 license", licenseText ?: "Loading DE1984-LICENSE.txt…", { license = false })
}

@Composable
private fun Capability(title: String, description: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Icon(Icons.Rounded.Check, null, tint = Green, modifier = Modifier.size(20.dp))
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(description, style = MaterialTheme.typography.bodySmall, color = Muted)
        }
    }
}

@Composable
private fun SetupStep(number: String, title: String, body: String, action: String, onClick: () -> Unit, enabled: Boolean = true) {
    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(24.dp)) {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                Text(number, style = MaterialTheme.typography.labelLarge, color = Green)
                Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
            }
            Text(body, style = MaterialTheme.typography.bodyMedium, color = Muted)
            OutlinedButton(onClick = onClick, enabled = enabled, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp), shape = RoundedCornerShape(24.dp)) {
                Text(action, modifier = Modifier.weight(1f))
                Icon(Icons.Rounded.OpenInNew, null, modifier = Modifier.size(16.dp))
            }
        }
    }
}
