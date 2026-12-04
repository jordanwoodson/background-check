package dev.bgcheck.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.lazy.LazyListScope
import dev.bgcheck.app.R
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.bgcheck.app.data.AccessState
import dev.bgcheck.app.data.AppDetailFocus
import dev.bgcheck.app.data.AppEntry
import dev.bgcheck.app.data.AppPosture
import dev.bgcheck.app.data.AppsCheckupFilter
import dev.bgcheck.app.data.CheckupSummary
import dev.bgcheck.app.data.PackageType
import dev.bgcheck.app.data.PostureTone
import dev.bgcheck.app.data.matchesPackage
import dev.bgcheck.app.data.AppSort
import dev.bgcheck.app.data.BatteryInfo
import dev.bgcheck.app.data.BatteryPowerState
import dev.bgcheck.app.data.ChangeRecord
import dev.bgcheck.app.data.ChangeTimeline
import dev.bgcheck.app.data.summary
import dev.bgcheck.app.data.ControlAction
import dev.bgcheck.app.data.HistorySort
import dev.bgcheck.app.data.ListSorting
import dev.bgcheck.app.data.ProcessState
import dev.bgcheck.app.data.SortDirection
import dev.bgcheck.app.data.UiState
import dev.bgcheck.app.data.PackageProtection
import androidx.compose.material.icons.rounded.ChevronRight
import dev.bgcheck.network.domain.model.PackageCriticality
import dev.bgcheck.network.utils.CompactListPreferences
import dev.bgcheck.network.utils.NetworkList
import java.util.Locale
import dev.bgcheck.app.ui.network.NetworkRequest
import dev.bgcheck.app.ui.network.NetworkDestination
import dev.bgcheck.app.ui.network.NetworkScreen
import dev.bgcheck.app.ui.network.networkRequestSaver

private enum class Page(val label: String, val icon: ImageVector) {
    OVERVIEW("Overview", Icons.Rounded.Insights),
    APPS("Apps", Icons.Rounded.Apps),
    NETWORK("Network", Icons.Rounded.Shield),
    MONITOR("Monitor", Icons.Rounded.Memory),
    ACCESS("Settings", Icons.Rounded.Tune),
}

internal fun largeFontNavigationColumns(labelWidths: List<Int>, availableWidth: Int, horizontalPadding: Int): Int =
    if (labelWidths.all { it <= availableWidth / 3 - horizontalPadding * 2 }) 3 else 2

@Composable
fun BackgroundCheckApp(
    state: UiState,
    onRefresh: () -> Unit,
    onConnect: () -> Unit,
    onSelect: (AppEntry) -> Unit,
    onSelectWithFocus: (AppEntry, AppDetailFocus) -> Unit = { app, _ -> onSelect(app) },
    onDismissDetail: () -> Unit,
    onAction: (ControlAction) -> Unit,
    onUndo: (ChangeRecord) -> Unit,
    onOpenAppSettings: (AppEntry) -> Unit,
    onOpenShizuku: () -> Unit,
    onOpenWirelessSettings: () -> Unit,
    onClearMessage: () -> Unit,
    onRefreshResources: () -> Unit,
    onRefreshEnergy: () -> Unit,
    onSetMonitorPaused: (Boolean) -> Unit,
    onSetMonitorInterval: (Long) -> Unit,
    onMonitorVisible: (Boolean) -> Unit,
    onForceStop: () -> Unit,
    onOpenNetwork: (AppEntry?) -> Unit = {},
    onTogglePin: (AppEntry) -> Unit = {},
    onUndoNetwork: (String) -> Unit = {},
    onExportChanges: () -> Unit = {},
    onStartComparison: () -> Unit = {},
    onCompareBattery: () -> Unit = {},
    onClearComparison: () -> Unit = {},
    networkRequest: NetworkRequest? = null,
    onNetworkRequestHandled: () -> Unit = {},
    onStartFirewall: () -> Unit = {},
    onEnableVpn: () -> Unit = {},
    onNetworkVisible: (Boolean) -> Unit = {},
) {
    var page by rememberEnumPreference("overview.page", Page.OVERVIEW)
    var localNetworkRequest by rememberSaveable(stateSaver = networkRequestSaver) { mutableStateOf<NetworkRequest?>(null) }
    var pendingCheckupFilter by rememberSaveable { mutableStateOf<AppsCheckupFilter?>(null) }
    var pendingPackageType by rememberSaveable { mutableStateOf<PackageType?>(null) }
    fun openNetwork(app: AppEntry?) {
        onOpenNetwork(app)
        onDismissDetail()
        localNetworkRequest = NetworkRequest(NetworkDestination.OPEN, app?.packageName, app?.userId ?: android.os.Process.myUid() / 100000)
        page = Page.NETWORK
    }
    fun openAppsCheckup(filter: AppsCheckupFilter, type: PackageType) {
        onDismissDetail()
        pendingCheckupFilter = filter
        pendingPackageType = type
        page = Page.APPS
    }
    LaunchedEffect(networkRequest) { if (networkRequest != null) { onDismissDetail(); page = Page.NETWORK } }
    DisposableEffect(page == Page.NETWORK) {
        onNetworkVisible(page == Page.NETWORK)
        onDispose { onNetworkVisible(false) }
    }
    val pageState = rememberSaveableStateHolder()
    val detailState = rememberSaveableStateHolder()
    val snackbar = remember { SnackbarHostState() }
    DisposableEffect(page == Page.MONITOR) {
        onMonitorVisible(page == Page.MONITOR)
        onDispose { onMonitorVisible(false) }
    }
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it, withDismissAction = true)
            onClearMessage()
        }
    }
    val spec = rememberFoldSpec()
    val rail = spec.navigation == NavigationStyle.RAIL
    // Beside the fold, details stay open next to the navigation, so changing page closes them.
    fun navigate(item: Page) {
        if (spec.twoPane) onDismissDetail()
        page = item
    }
    CompositionLocalProvider(LocalFoldSpec provides spec, LocalSecondaryCovered provides (spec.twoPane && state.selected != null)) {
    Scaffold(
        containerColor = Ink,
        contentWindowInsets = paneWindowInsets,
        // Beside the fold, messages appear under the pane where changes are made.
        snackbarHost = { SnackbarHost(snackbar, if (spec.sideBySide) Modifier.padding(start = (spec.leadingDp + spec.primaryDp + spec.gapDp).dp) else Modifier) },
        bottomBar = {
            if (!rail && LocalDensity.current.fontScale > LARGE_TEXT_SCALE) {
                val density = LocalDensity.current
                val labelStyle = MaterialTheme.typography.labelMedium
                val textMeasurer = rememberTextMeasurer()
                BoxWithConstraints(Modifier.navigationBarsPadding().padding(horizontal = 12.dp, vertical = 6.dp).clip(RoundedCornerShape(24.dp)).background(Panel)) {
                    val labelWidths = Page.entries.map { textMeasurer.measure(it.label, style = labelStyle, softWrap = false).size.width }
                    val columns = largeFontNavigationColumns(labelWidths, constraints.maxWidth, with(density) { 8.dp.roundToPx() })
                    Column {
                        Page.entries.chunked(columns).forEach { row ->
                            Row(Modifier.fillMaxWidth()) {
                                row.forEach { item ->
                                    val selected = page == item
                                    val color = if (selected) Purple else Muted
                                    Box(
                                        Modifier.weight(1f).heightIn(min = 56.dp).testTag("nav-${item.name.lowercase()}")
                                            .clip(RoundedCornerShape(24.dp))
                                            .background(if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                                            .selectable(selected, role = Role.Tab, onClick = { navigate(item) })
                                            .padding(horizontal = 8.dp, vertical = 10.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (columns == 3) {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Icon(item.icon, null, Modifier.size(20.dp), tint = color)
                                                Spacer(Modifier.height(4.dp))
                                                Text(item.label, style = labelStyle, color = color)
                                            }
                                        } else {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                                                Icon(item.icon, null, Modifier.size(20.dp), tint = color)
                                                Spacer(Modifier.width(8.dp))
                                                Text(item.label, style = labelStyle, color = color)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else if (!rail) {
                NavigationBar(modifier = Modifier.navigationBarsPadding().padding(horizontal = 12.dp, vertical = 6.dp).clip(RoundedCornerShape(28.dp)), containerColor = Panel, tonalElevation = 0.dp, windowInsets = WindowInsets(0, 0, 0, 0)) {
                    Page.entries.forEach { item ->
                        NavigationBarItem(
                            modifier = Modifier.testTag("nav-${item.name.lowercase()}"),
                            selected = page == item,
                            onClick = { navigate(item) },
                            icon = { Icon(item.icon, contentDescription = null, modifier = Modifier.size(23.dp)) },
                            label = { Text(item.label) },
                            colors = NavigationBarItemDefaults.colors(selectedIconColor = Purple, selectedTextColor = Purple, indicatorColor = MaterialTheme.colorScheme.primaryContainer, unselectedIconColor = Muted, unselectedTextColor = Muted),
                        )
                    }
                }
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
        Row(Modifier.fillMaxSize()) {
            if (spec.sideBySide) {
                FoldRail(page, state, ::navigate, onRefresh)
            } else if (rail) {
                // Rail labels stop growing at 130% text so they stay inside the rail; page content keeps the full size.
                val density = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(density.density, density.fontScale.coerceAtMost(LARGE_TEXT_SCALE))) {
                    NavigationRail(modifier = Modifier.verticalScroll(rememberScrollState()), containerColor = Panel, windowInsets = WindowInsets(0, 0, 0, 0)) {
                        Page.entries.forEach { item ->
                            NavigationRailItem(modifier = Modifier.testTag("nav-${item.name.lowercase()}"), selected = page == item, onClick = { navigate(item) },
                                icon = { Icon(item.icon, null) }, label = { Text(item.label, maxLines = 1, softWrap = false) })
                        }
                    }
                }
            }
            Column(Modifier.weight(1f).fillMaxSize()) {
                // The fold rail carries the brand mark and Refresh, leaving both panes their full height.
                if (!spec.sideBySide) AppHeader(state, onRefresh, if (spec.stacked) Modifier.height(TABLETOP_HEADER_DP.dp) else Modifier)
                AnimatedContent(
                    targetState = page, modifier = Modifier.weight(1f), label = "Page transition",
                    transitionSpec = { (fadeIn(tween(200, 40)) + slideInVertically(tween(220)) { it / 40 }) togetherWith fadeOut(tween(100)) },
                ) { currentPage ->
                    pageState.SaveableStateProvider(currentPage.name) {
                        when (currentPage) {
                            Page.OVERVIEW -> OverviewScreen(state, onAccess = { page = Page.ACCESS }, onApps = { page = Page.APPS },
                                onOpenCheckup = ::openAppsCheckup, onSelect = onSelect, onUndo = onUndo,
                                onOpenNetwork = { openNetwork(null) }, onUndoNetwork = onUndoNetwork, onExportChanges = onExportChanges)
                            Page.APPS -> AppsScreen(state, onSelect, onAccess = { page = Page.ACCESS }, onRefresh = onRefresh, snackbar = snackbar,
                                pendingCheckup = pendingCheckupFilter, pendingType = pendingPackageType,
                                onPendingHandled = { pendingCheckupFilter = null; pendingPackageType = null })
                            Page.NETWORK -> NetworkScreen(state, snackbar, networkRequest ?: localNetworkRequest,
                                onRequestHandled = { localNetworkRequest = null; onNetworkRequestHandled() },
                                onStartFirewall = onStartFirewall, onEnableVpn = onEnableVpn,
                                onOpenAppSettings = onOpenAppSettings, onAppDetails = onSelectWithFocus,
                                onDismissAppDetail = onDismissDetail)
                            Page.MONITOR -> MonitorScreen(state, onRefreshResources, onRefreshEnergy, onSetMonitorPaused, onSetMonitorInterval, onSelect, onAccess = { page = Page.ACCESS },
                                onStartComparison = onStartComparison, onCompareBattery = onCompareBattery, onClearComparison = onClearComparison)
                            Page.ACCESS -> AccessScreen(state, onConnect, onOpenShizuku, onOpenWirelessSettings,
                                onOpenFirewallSettings = {
                                    localNetworkRequest = NetworkRequest(NetworkDestination.SETTINGS)
                                    page = Page.NETWORK
                                })
                        }
                    }
                }
            }
        }
    state.selected?.let { app ->
        detailState.SaveableStateProvider("${app.key}:${app.profile.serialNumber}") {
            AppDetailSheet(state, app, onDismissDetail, onAction, onOpenAppSettings,
                onConnect = { onDismissDetail(); page = Page.ACCESS }, onForceStop = onForceStop,
                onRetry = { onClearMessage(); onRefresh() }, onSelectPackage = onSelect,
                onGoToNetwork = { openNetwork(null) },
                onFirewallSettings = {
                    onDismissDetail()
                    localNetworkRequest = NetworkRequest(NetworkDestination.SETTINGS)
                    page = Page.NETWORK
                },
                onAppSettingsTab = { onDismissDetail(); page = Page.ACCESS },
                onTogglePin = onTogglePin)
        }
    }
        }
    }
    }
}

@Composable
private fun AppHeader(state: UiState, onRefresh: () -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Image(painterResource(R.drawable.brand_mark), null, Modifier.size(34.dp))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text("Background Check", style = MaterialTheme.typography.titleMedium)
            if (LocalDensity.current.fontScale <= 1.3f) {
                Text("Battery · apps · privacy", style = MaterialTheme.typography.labelSmall, color = Muted)
            }
        }
        RefreshButton(state, onRefresh)
    }
}

@Composable
private fun RefreshButton(state: UiState, onRefresh: () -> Unit) {
    if (state.loading || state.refreshing) {
        Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(Modifier.size(20.dp).semantics { contentDescription = "Refreshing app and battery information" }, strokeWidth = 2.dp)
        }
    } else {
        IconButton(onClick = onRefresh, enabled = !state.busy) { Icon(Icons.Rounded.Refresh, "Refresh app and battery information", tint = Muted) }
    }
}

/**
 * The unfolded counterpart of the bottom dock: the same rounded panel, turned on its side
 * along the left edge. Destinations sit mid-height, where a thumb rests when the open
 * phone is held in two hands.
 */
@Composable
private fun FoldRail(page: Page, state: UiState, onNavigate: (Page) -> Unit, onRefresh: () -> Unit) {
    BoxWithConstraints(Modifier.width(RAIL_WIDTH_DP.dp).fillMaxHeight().padding(horizontal = 6.dp, vertical = 6.dp).clip(RoundedCornerShape(28.dp)).background(Panel)) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = maxHeight).padding(vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceBetween) {
            Image(painterResource(R.drawable.brand_mark), "Background Check", Modifier.size(34.dp))
            Column(Modifier.selectableGroup().padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Page.entries.forEach { item ->
                    NavigationRailItem(modifier = Modifier.testTag("nav-${item.name.lowercase()}"), selected = page == item, onClick = { onNavigate(item) },
                        icon = { Icon(item.icon, null, Modifier.size(23.dp)) }, label = { Text(item.label, maxLines = 1, softWrap = false) },
                        colors = NavigationRailItemDefaults.colors(selectedIconColor = Purple, selectedTextColor = Purple, indicatorColor = MaterialTheme.colorScheme.primaryContainer, unselectedIconColor = Muted, unselectedTextColor = Muted))
                }
            }
            RefreshButton(state, onRefresh)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OverviewScreen(state: UiState, onAccess: () -> Unit, onApps: () -> Unit,
    onOpenCheckup: (AppsCheckupFilter, PackageType) -> Unit,
    onSelect: (AppEntry) -> Unit, onUndo: (ChangeRecord) -> Unit,
    onOpenNetwork: () -> Unit, onUndoNetwork: (String) -> Unit, onExportChanges: () -> Unit) {
    var profileId by rememberIntPreference("overview.profile", ALL_PROFILES)
    val showProfiles = state.showWorkProfiles
    val profiles = state.visibleProfiles()
    androidx.compose.runtime.LaunchedEffect(profileId, profiles, state.loading) {
        if (!state.loading && profileId != ALL_PROFILES && profiles.none { it.userId == profileId }) profileId = ALL_PROFILES
    }
    val effectiveProfileId = if (showProfiles) profileId else android.os.Process.myUid() / 100000
    val scopedApps = state.apps.filter { effectiveProfileId == ALL_PROFILES || it.userId == effectiveProfileId }
    val energyByUid = remember(state.energy) { state.energy?.uids.orEmpty().associateBy { it.uid } }
    val checkup = remember(scopedApps, state.firewallRules, state.protection.active, state.defaultBlockAll, state.energy) {
        CheckupSummary.build(scopedApps, state.firewallRules, state.protection.active, state.defaultBlockAll, state.energy)
    }
    var showAllChanges by rememberSaveable { mutableStateOf(false) }
    var activeSort by rememberEnumPreference("overview.activeSort", AppSort.NAME)
    var activeDirection by rememberEnumPreference("overview.activeDirection", SortDirection.ASCENDING)
    var historySort by rememberEnumPreference("overview.historySort", HistorySort.TIME)
    var historyDirection by rememberEnumPreference("overview.historyDirection", SortDirection.DESCENDING)
    var historyQuery by rememberSaveable { mutableStateOf("") }
    val known = state.access == AccessState.READY && scopedApps.any { it.processState != ProcessState.UNKNOWN }
    val foreground = scopedApps.count { it.processState == ProcessState.FOREGROUND }
    val services = scopedApps.count { it.processState == ProcessState.SERVICE }
    val background = scopedApps.count { it.processState == ProcessState.BACKGROUND }
    val cached = scopedApps.count { it.processState == ProcessState.CACHED }
    val activeApps = remember(scopedApps, activeSort, activeDirection, energyByUid) {
        ListSorting.apps(scopedApps.filter { it.processState in setOf(ProcessState.FOREGROUND, ProcessState.SERVICE, ProcessState.BACKGROUND) }, activeSort, activeDirection, energyByUid).take(4)
    }
    val changes = remember(state.changes, state.networkChanges, effectiveProfileId, historyQuery, historySort, historyDirection) {
        ChangeTimeline.entries(state.changes, state.networkChanges, effectiveProfileId, historyQuery, historySort, historyDirection)
    }
    val pinnedApps = scopedApps.filter { app -> state.pins.any { it.matches(app) } }
    val intro: LazyListScope.() -> Unit = {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Eyebrow("device overview", modifier = Modifier.align(Alignment.CenterVertically))
                    Surface(onClick = onAccess, color = Color.Transparent, modifier = Modifier.heightIn(min = 48.dp).align(Alignment.CenterVertically)) {
                        Box(contentAlignment = Alignment.Center) {
                            StatusPill(accessStatusLabel(state.access), state.access == AccessState.READY)
                        }
                    }
                }
                Text("System overview", style = MaterialTheme.typography.headlineLarge, modifier = Modifier.semantics { heading() })
            }
        }
        item { ProtectionCard(state.access, state.protection, onOpenNetwork, showProfiles = showProfiles) }
        item { BatteryCard(state.battery) }
        if (showProfiles) item { ProfileFilters("overview", profiles, profileId) { profileId = it } }
    }
    val checkupSection: LazyListScope.() -> Unit = {
        if (checkup.hasActionableItems) {
            item { SectionHeading("Checkup", "Review apps worth tightening up") }
            if (state.access == AccessState.READY && checkup.dozeExemptUserApps.isNotEmpty()) {
                item {
                    CheckupQueueCard(
                        title = "Doze-exempt user apps",
                        detail = "${checkup.dozeExemptUserApps.size} ${if (checkup.dozeExemptUserApps.size == 1) "app bypasses" else "apps bypass"} idle battery optimization",
                        accent = Orange,
                        tag = "checkup-doze-exempt",
                        onClick = { onOpenCheckup(AppsCheckupFilter.DOZE_EXEMPT, PackageType.USER) },
                    )
                }
            }
            if (checkup.debloatCandidates.isNotEmpty()) {
                item {
                    CheckupQueueCard(
                        title = "Debloat candidates",
                        detail = "${checkup.debloatCandidates.size} installed ${if (checkup.debloatCandidates.size == 1) "package" else "packages"} rated Recommended by Cana",
                        accent = Cyan,
                        tag = "checkup-debloat",
                        onClick = { onOpenCheckup(AppsCheckupFilter.DEBLOAT_RECOMMENDED, PackageType.ALL) },
                    )
                }
            }
            if (checkup.networkBlockCandidates.isNotEmpty()) {
                item {
                    CheckupQueueCard(
                        title = "Consider blocking internet",
                        detail = "${checkup.networkBlockCandidates.size} ${if (checkup.networkBlockCandidates.size == 1) "app" else "apps"} advised to block with no block rule yet",
                        accent = Purple,
                        tag = "checkup-network-block",
                        onClick = { onOpenCheckup(AppsCheckupFilter.CONSIDER_BLOCKING, PackageType.ALL) },
                    )
                }
            }
            if (checkup.topBatteryApps.isNotEmpty()) {
                item { SectionHeading("Top battery users", "Android cumulative UID estimates") }
                items(checkup.topBatteryApps, key = { "top-battery-${it.app.key}" }) { culprit ->
                    val posture = AppPosture.resolve(culprit.app, null, state.firewallRules[culprit.app.key], state.protection.active, state.defaultBlockAll, accessReady = state.access == AccessState.READY)
                    AppRow(culprit.app, sort = AppSort.BATTERY, compact = true, posture = posture, energy = culprit.energy,
                        current = state.isShowing(culprit.app), showProfile = showProfiles, onClick = { onSelect(culprit.app) })
                }
            }
        }
    }
    val pinned: LazyListScope.() -> Unit = {
        if (pinnedApps.isNotEmpty()) {
            item { SectionHeading("Pinned apps") }
            items(pinnedApps, key = { "pinned-${it.key}" }) { app ->
                val posture = AppPosture.resolve(app, null, state.firewallRules[app.key], state.protection.active, state.defaultBlockAll, accessReady = state.access == AccessState.READY)
                AppRow(app, posture = posture, energy = energyByUid[app.uid], current = state.isShowing(app), showProfile = showProfiles, onClick = { onSelect(app) })
            }
        }
    }
    val snapshot: LazyListScope.() -> Unit = {
        if (state.access in setOf(AccessState.NOT_RUNNING, AccessState.NEEDS_PERMISSION, AccessState.ERROR)) {
            item { AccessPrompt(state.access, onAccess) }
        }
        if (state.access == AccessState.READY) item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionHeading("Process snapshot", if (known) "As of ${timeLabel(state.capturedAt)}" else if (state.loading || state.refreshing) "Reading processes…" else "Reading unavailable")
                if (LocalDensity.current.fontScale > 1.3f) {
                    ProcessMetric("Foreground", if (known) foreground else null, "Visible or supporting UI", Modifier.fillMaxWidth(), Green)
                    ProcessMetric("Services", if (known) services else null, "Service process present", Modifier.fillMaxWidth(), Cyan)
                    ProcessMetric("Background", if (known) background else null, "Observed in memory", Modifier.fillMaxWidth(), Orange)
                    ProcessMetric("Cached", if (known) cached else null, "Kept for quick reopening", Modifier.fillMaxWidth(), Purple)
                } else {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ProcessMetric("Foreground", if (known) foreground else null, "Visible or supporting UI", Modifier.weight(1f), Green)
                    ProcessMetric("Services", if (known) services else null, "Service process present", Modifier.weight(1f), Cyan)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ProcessMetric("Background", if (known) background else null, "Observed in memory", Modifier.weight(1f), Orange)
                    ProcessMetric("Cached", if (known) cached else null, "Kept for quick reopening", Modifier.weight(1f), Purple)
                }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Info, null, tint = Muted, modifier = Modifier.size(16.dp).padding(top = 1.dp))
                    Text("A process in memory does not mean an app is draining your battery. This is a snapshot, not energy use.", style = MaterialTheme.typography.bodySmall, color = Muted)
                }
            }
        }
        if (state.warnings.isNotEmpty()) {
            item { InfoCard("Some readings are unavailable", state.warnings.joinToString("\n"), Icons.Rounded.WarningAmber, accent = Orange) }
        }
    }
    val activity: LazyListScope.() -> Unit = {
        if (known && activeApps.isNotEmpty()) {
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Active apps", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                    TextButton(onClick = onApps) { Text("All apps"); Spacer(Modifier.width(4.dp)); Icon(Icons.Rounded.ArrowForward, null, Modifier.size(16.dp)) }
                }
            }
            item {
                SortControls("active-apps", AppSort.entries, activeSort, activeDirection,
                    onSort = { activeSort = it }, onDirection = { activeDirection = it })
            }
            items(activeApps, key = { "active-${it.key}" }) { app ->
                val posture = AppPosture.resolve(app, null, state.firewallRules[app.key], state.protection.active, state.defaultBlockAll, accessReady = state.access == AccessState.READY)
                AppRow(app, sort = activeSort, posture = posture, energy = energyByUid[app.uid], modifier = Modifier.animateItem(), current = state.isShowing(app), showProfile = showProfiles, onClick = { onSelect(app) })
            }
        }
        item { SectionHeading("Your changes", "${changes.size} recorded") }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(historyQuery, onValueChange = { historyQuery = it }, label = { Text("Search changes") },
                    modifier = Modifier.fillMaxWidth(), singleLine = true,
                    supportingText = { Text(if (showProfiles) "App, profile, action or setting" else "App, action or setting") })
                TextButton(onClick = onExportChanges, enabled = state.changes.isNotEmpty() || state.networkChanges.isNotEmpty()) { Text("Export all changes") }
            }
        }
        if (changes.isEmpty()) {
            item { InfoCard(if (state.changes.isEmpty() && state.networkChanges.isEmpty()) "No changes recorded" else "No matching changes",
                if (state.changes.isEmpty() && state.networkChanges.isEmpty()) "Changes you make here will appear here, with a way to restore the previous setting."
                else if (showProfiles) "Try another search or profile filter." else "Try another search.", Icons.Rounded.History) }
        } else {
            item {
                SortControls("history", HistorySort.entries, historySort, historyDirection,
                    onSort = { historySort = it }, onDirection = { historyDirection = it })
            }
            items(if (showAllChanges) changes else changes.take(5), key = { "history-${it.id}" }) { entry ->
                entry.policy?.let { record ->
                    val profile = profiles.firstOrNull { it.userId == record.userId }
                    val sameProfile = profile?.available == true && (record.userSerial == null || profile.serialNumber == null || record.userSerial == profile.serialNumber)
                    HistoryCard(record, state.access == AccessState.READY && !state.busy && sameProfile, onUndo, connected = state.access == AccessState.READY, showProfile = showProfiles)
                }
                entry.network?.let { NetworkHistoryCard(it, state.busy, onUndoNetwork, showProfile = showProfiles) }
            }
            if (changes.size > 5) {
                item {
                    TextButton(onClick = { showAllChanges = !showAllChanges }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                        Text(if (showAllChanges) "Show fewer changes" else "Show all ${changes.size} changes")
                    }
                }
            }
        }
    }
    val footer: LazyListScope.() -> Unit = {
        item { Text("Local data · no analytics", style = MaterialTheme.typography.bodySmall, color = Muted, modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) }
    }
    val listState = rememberLazyListState()
    val activityState = rememberLazyListState()
    // Unfolded: device status stays on the left of the fold; apps and change history scroll on the right.
    if (LocalFoldSpec.current.twoPane) Panes(
        primary = {
            LazyColumn(state = listState, modifier = Modifier.testTag("overview-list"), contentPadding = panePadding(Pane.PRIMARY, bottom = 22.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                intro(); snapshot(); footer()
            }
        },
        secondary = {
            LazyColumn(state = activityState, modifier = Modifier.testTag("overview-list-secondary"), contentPadding = panePadding(Pane.SECONDARY, bottom = 22.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                checkupSection(); pinned(); activity()
            }
        },
    ) else LazyColumn(state = listState, modifier = Modifier.testTag("overview-list"), contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 22.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        intro(); checkupSection(); pinned(); snapshot(); activity(); footer()
    }
}

@Composable
private fun CheckupQueueCard(title: String, detail: String, accent: Color, tag: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().testTag(tag),
        color = Panel,
        shape = RoundedCornerShape(24.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Outline),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(16.dp).heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(accent))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = Foreground)
                Text(detail, style = MaterialTheme.typography.bodySmall, color = Muted)
            }
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = Muted, modifier = Modifier.size(20.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BatteryCard(battery: BatteryInfo) {
    Card(shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = Panel, contentColor = Foreground), border = androidx.compose.foundation.BorderStroke(1.dp, Outline)) {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Eyebrow("battery · whole device")
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(battery.percent?.let { "$it%" } ?: "—", style = MaterialTheme.typography.displayMedium, color = Green)
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Icon(if (battery.powerState == BatteryPowerState.CHARGING) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryFull, null, tint = Green)
                    Text(battery.powerState.label, style = MaterialTheme.typography.labelLarge, color = Cyan)
                }
            }
            battery.percent?.let {
                LinearProgressIndicator(progress = { (it / 100f).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth().height(4.dp), color = Green, trackColor = Outline)
            }
            ResourceValue("Temperature", battery.temperatureC?.let { String.format(Locale.getDefault(), "%.1f °C", it) } ?: "Unavailable")
            ResourceValue("Battery saver", if (battery.percent == null) "Unavailable" else if (battery.saver) "On" else "Off")
        }
    }
}

@Composable
private fun SectionHeading(title: String, trailing: String? = null) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
        if (trailing != null) Text(trailing, style = MaterialTheme.typography.bodySmall, color = Muted)
    }
}

@Composable
private fun ProcessMetric(title: String, count: Int?, description: String, modifier: Modifier, accent: Color) {
    Card(modifier = modifier, shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = Panel), border = androidx.compose.foundation.BorderStroke(1.dp, Outline)) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                Box(Modifier.size(6.dp).clip(CircleShape).background(accent))
                Text(title, style = MaterialTheme.typography.labelMedium, color = Muted)
            }
            Text(count?.toString() ?: "—", style = MaterialTheme.typography.headlineLarge.copy(fontSize = 37.sp), color = accent)
            Text(description, style = MaterialTheme.typography.bodySmall, color = Muted, minLines = 2)
        }
    }
}

@Composable
private fun AccessPrompt(access: AccessState, onAccess: () -> Unit) {
    Surface(onClick = onAccess, color = Panel, shape = RoundedCornerShape(24.dp)) {
        Column(Modifier.fillMaxWidth().padding(19.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Rounded.Key, null, tint = Green, modifier = Modifier.size(22.dp))
                Text(if (access == AccessState.NEEDS_PERMISSION) "Allow access" else "Connect to Shizuku", style = MaterialTheme.typography.titleMedium)
            }
            Text(if (access == AccessState.NEEDS_PERMISSION) "Shizuku is running. One permission enables process readings and app controls." else "See running apps and manage background settings. You can browse installed apps anytime.", style = MaterialTheme.typography.bodyMedium, color = Muted)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                Text("Set up access", style = MaterialTheme.typography.labelLarge, color = Green)
                Icon(Icons.Rounded.ArrowForward, null, tint = Green, modifier = Modifier.size(17.dp))
            }
        }
    }
}

@Composable
private fun HistoryCard(record: ChangeRecord, canUndo: Boolean, onUndo: (ChangeRecord) -> Unit, connected: Boolean, showProfile: Boolean = true) {
    val affectsAllProfiles = showProfile && (record.before.userExempt != record.after.userExempt || record.before.dozeExempt != record.after.dozeExempt)
    var confirmUndo by remember(record.id) { mutableStateOf(false) }
    Card(modifier = Modifier.testTag("history-record-${record.id}"), colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(24.dp)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AppIcon(record.packageName, 34.dp, userId = record.userId, userSerial = record.userSerial)
                Column(Modifier.weight(1f)) {
                    Text(record.label, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    if (showProfile) Text("${record.profileName} · User ${record.userId}", style = MaterialTheme.typography.labelSmall, color = Cyan)
                    Text(dateTimeLabel(record.timestamp), style = MaterialTheme.typography.bodySmall, color = Muted)
                }
                if (record.undone) {
                    Text("Restored", style = MaterialTheme.typography.labelMedium, color = Muted)
                } else {
                    TextButton(onClick = { if (affectsAllProfiles) confirmUndo = true else onUndo(record) }, enabled = canUndo) { Text(if (record.recovery) "Restore" else "Undo") }
                }
            }
            Text(record.description, style = MaterialTheme.typography.bodyMedium, color = Muted)
            Text("Before: ${record.before.summary()}", style = MaterialTheme.typography.bodySmall, color = Muted)
            Text("After: ${record.after.summary()}", style = MaterialTheme.typography.bodySmall, color = Cyan)
            if (affectsAllProfiles) Text("Doze exemption · applies across all Android profiles", style = MaterialTheme.typography.bodySmall, color = Orange)
            if (record.recovery && !record.undone) Text(
                if (connected) "This change could not be verified. Restore the previous policy; conflicting changes will be left untouched." else "Connect to restore the previous policy. Conflicting changes will be left untouched.",
                style = MaterialTheme.typography.bodySmall, color = Orange,
            )
        }
    }
    if (confirmUndo) AlertDialog(
        onDismissRequest = { confirmUndo = false },
        title = { Text("Restore Doze setting across profiles?") },
        text = { Text("Restore the previous Doze exemption for ${record.label}. This affects every copy of this app, including personal and work profiles. The original change was made from ${record.profileName} (User ${record.userId}).") },
        confirmButton = { TextButton(onClick = { confirmUndo = false; onUndo(record) }, enabled = canUndo) { Text("Restore across profiles") } },
        dismissButton = { TextButton(onClick = { confirmUndo = false }) { Text("Cancel") } },
        containerColor = Panel,
    )
}

private enum class ProcessFilter(val label: String) { ALL("Any process"), ACTIVE("Active"), CACHED("Cached"), NOT_OBSERVED("Not observed") }

@Composable
private fun AppsScreen(state: UiState, onSelect: (AppEntry) -> Unit, onAccess: () -> Unit, onRefresh: () -> Unit, snackbar: SnackbarHostState,
    pendingCheckup: AppsCheckupFilter? = null, pendingType: PackageType? = null, onPendingHandled: () -> Unit = {}) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val listState = rememberLazyListState()
    LaunchedEffect(listState.isScrollInProgress) { if (listState.isScrollInProgress) focusManager.clearFocus() }
    var profileId by rememberIntPreference("apps.profile", ALL_PROFILES)
    val showProfiles = state.showWorkProfiles
    val profiles = state.visibleProfiles()
    androidx.compose.runtime.LaunchedEffect(profileId, profiles, state.loading) {
        if (!state.loading && profileId != ALL_PROFILES && profiles.none { it.userId == profileId }) profileId = ALL_PROFILES
    }
    val effectiveProfileId = if (showProfiles) profileId else android.os.Process.myUid() / 100000
    var query by rememberSaveable { mutableStateOf("") }
    var type by rememberEnumPreference("apps.type", PackageType.USER)
    var packageState by rememberAppsStateFilter()
    var protectionFilter by rememberEnumPreference("apps.protection", AppsProtectionFilter.ANY)
    var checkupFilter by rememberEnumPreference("apps.checkup", AppsCheckupFilter.ANY)
    val protection by produceState<Map<String, PackageCriticality>?>(null) { value = PackageProtection.load(context) }
    var compact by rememberSaveable { mutableStateOf(CompactListPreferences.isCompact(context, NetworkList.PACKAGES)) }
    var process by rememberEnumPreference("apps.process", ProcessFilter.ALL)
    var sort by rememberEnumPreference("apps.sort", AppSort.NAME)
    var direction by rememberEnumPreference("apps.direction", SortDirection.ASCENDING)
    LaunchedEffect(pendingCheckup, pendingType) {
        if (pendingCheckup != null || pendingType != null) {
            pendingCheckup?.let { checkupFilter = it }
            pendingType?.let { type = it }
            query = ""
            packageState = AppsStateFilter.ANY
            protectionFilter = AppsProtectionFilter.ANY
            process = ProcessFilter.ALL
            onPendingHandled()
        }
    }
    val effectiveProcess = if (state.access == AccessState.READY && type != PackageType.UNINSTALLED) process else ProcessFilter.ALL
    val energyByUid = remember(state.energy) { state.energy?.uids.orEmpty().associateBy { it.uid } }
    val uidCounts = remember(state.apps) { state.apps.groupingBy { it.uid }.eachCount() }
    val apps = remember(state.apps, state.uninstalledApps, effectiveProfileId, query, type, effectiveProcess, sort, direction, packageState, protectionFilter, protection, checkupFilter, state.firewallRules, state.defaultBlockAll, energyByUid, uidCounts) {
        ListSorting.apps((state.apps + state.uninstalledApps).filter { app ->
            (effectiveProfileId == ALL_PROFILES || app.userId == effectiveProfileId) && matchesPackage(app, type, query) &&
                matchesAppsState(app, type, packageState) && matchesAppsProtection(protection?.get(app.packageName), protectionFilter) &&
                CheckupSummary.matchesCheckupFilter(app, checkupFilter, state.firewallRules, state.defaultBlockAll, (uidCounts[app.uid] ?: 0) > 1) &&
                when (effectiveProcess) {
                    ProcessFilter.ALL -> true
                    ProcessFilter.ACTIVE -> app.processState in setOf(ProcessState.FOREGROUND, ProcessState.SERVICE, ProcessState.BACKGROUND)
                    ProcessFilter.CACHED -> app.processState == ProcessState.CACHED
                    ProcessFilter.NOT_OBSERVED -> app.processState == ProcessState.NOT_RUNNING
                }
        }, sort, direction, energyByUid)
    }
    val actions = rememberAppsPackageActions(state, apps, type, protection.orEmpty(), protection != null, snackbar, onRefresh)
    val twoPane = LocalFoldSpec.current.twoPane
    val list: @Composable () -> Unit = {
    LazyColumn(state = listState, modifier = Modifier.testTag("apps-list"), contentPadding = panePadding(if (twoPane) Pane.PRIMARY else Pane.SINGLE), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(7.dp), modifier = Modifier.padding(bottom = 10.dp)) {
                Text("Your apps", style = MaterialTheme.typography.headlineLarge, modifier = Modifier.semantics { heading() })
            }
        }
        item {
            if (actions.selectionMode) {
                val actionButtons: @Composable () -> Unit = {
                    TextButton(onClick = actions.startBatch, enabled = actions.selection.isNotEmpty(),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("apps-batch-action")) { Text(appsBatchAction(type)) }
                    IconButton(onClick = actions.exitSelection, modifier = Modifier.testTag("apps-close-selection")) { Icon(Icons.Rounded.Close, "Close selection") }
                }
                if (LocalDensity.current.fontScale > 1.3f) Column(Modifier.fillMaxWidth().testTag("apps-selection-bar")) {
                    Text("${actions.selection.size} selected", style = MaterialTheme.typography.titleMedium)
                    Row(verticalAlignment = Alignment.CenterVertically) { actionButtons() }
                } else Row(Modifier.fillMaxWidth().testTag("apps-selection-bar"), verticalAlignment = Alignment.CenterVertically) {
                    Text("${actions.selection.size} selected", modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    actionButtons()
                }
            } else OutlinedTextField(
                value = query, onValueChange = { query = it }, modifier = Modifier.fillMaxWidth().testTag("apps-search"), singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                label = { Text("Search apps") },
                placeholder = { Text("Name, package or purpose") },
                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                trailingIcon = if (query.isNotEmpty()) ({ IconButton(onClick = { query = "" }) { Icon(Icons.Rounded.Close, "Clear search") } }) else null,
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(unfocusedContainerColor = Panel, focusedContainerColor = Panel, unfocusedBorderColor = Comment, focusedBorderColor = Purple),
            )
        }
        actions.privilegeMessage?.let { message -> item { AppsPrivilegeCard(message, onAccess) } }
        item {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).testTag("apps-checkup-chips"), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AppsCheckupFilter.entries.forEach { item ->
                    FilterChip(
                        selected = checkupFilter == item,
                        onClick = {
                            checkupFilter = item
                            if (item != AppsCheckupFilter.ANY && type == PackageType.UNINSTALLED) type = PackageType.ALL
                        },
                        label = { Text(item.label) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("apps-checkup-${item.name.lowercase()}"),
                        colors = appFilterColors(),
                    )
                }
            }
        }
        item {
            val summary = buildList {
                add(type.label)
                if (checkupFilter != AppsCheckupFilter.ANY) add(checkupFilter.label)
                add(effectiveProcess.label)
                if (type != PackageType.UNINSTALLED) add(packageState.label)
                add("Protection: ${protectionFilter.label}")
                if (showProfiles && profileId != ALL_PROFILES) add(profiles.firstOrNull { it.userId == profileId }?.name ?: "User $profileId")
                if (compact) add("Compact")
            }.joinToString(" · ")
            Disclosure("Filters", summary, modifier = Modifier.testTag("apps-filters")) {
                SortControls("apps", AppSort.entries, sort, direction, onSort = { sort = it }, onDirection = { direction = it })
                if (showProfiles) {
                    Text("Profile", style = MaterialTheme.typography.labelMedium, color = Muted)
                    ProfileFilters("apps", profiles, profileId) { profileId = it }
                }
                Text("Type", style = MaterialTheme.typography.labelMedium, color = Muted)
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PackageType.entries.forEach { item ->
                        FilterChip(selected = type == item, onClick = { type = item }, label = { Text(item.label) },
                            modifier = Modifier.heightIn(min = 48.dp), colors = appFilterColors())
                    }
                }
                if (type != PackageType.UNINSTALLED) {
                    Text("State", style = MaterialTheme.typography.labelMedium, color = Muted)
                    AppsFilterChips("apps-state-filter", AppsStateFilter.entries, packageState, { it.label }) { packageState = it }
                }
                Text("Protection level", style = MaterialTheme.typography.labelMedium, color = Muted)
                AppsFilterChips("apps-protection-filter", AppsProtectionFilter.entries, protectionFilter, { it.label }) { protectionFilter = it }
                Text("Protection level controls which packages can be uninstalled.", style = MaterialTheme.typography.bodySmall, color = Muted)
                AppsFilterChips("apps-density", listOf(false, true), compact, { if (it) "Compact" else "Comfortable" }) {
                    compact = it
                    CompactListPreferences.save(context, NetworkList.PACKAGES, it)
                }
                TextButton(onClick = actions.export, enabled = apps.isNotEmpty(),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("apps-export-list")) { Text("Export list") }
                if (type == PackageType.UNINSTALLED) {
                    Text(if (showProfiles) "Not installed for the shown profile. Only packages Android still has a record of are shown; this is not a complete uninstall history." else "Not installed. Only packages Android still has a record of are shown; this is not a complete uninstall history.", style = MaterialTheme.typography.bodySmall, color = Muted)
                } else if (state.access == AccessState.READY) {
                    Text("Process state", style = MaterialTheme.typography.labelMedium, color = Muted)
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ProcessFilter.entries.forEach { item ->
                            FilterChip(selected = process == item, onClick = { process = item }, label = { Text(item.label) },
                                modifier = Modifier.heightIn(min = 48.dp), colors = appFilterColors())
                        }
                    }
                } else if (state.access !in setOf(AccessState.CHECKING, AccessState.CONNECTING)) {
                    Surface(onClick = onAccess, color = PanelRaised, shape = RoundedCornerShape(24.dp)) {
                        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Rounded.Key, null, tint = Green, modifier = Modifier.size(19.dp))
                            Text("Connect to see process and battery settings", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f), color = Foreground)
                            Icon(Icons.Rounded.ArrowForward, null, tint = Muted, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
        if (showProfiles && actions.profileWarnings.isNotEmpty()) item {
            InfoCard("Profile access", actions.profileWarnings.joinToString("\n"), Icons.Rounded.WarningAmber, accent = Orange)
        }
        item {
            val scope = when {
                type == PackageType.UNINSTALLED -> "Retained by Android"
                type == PackageType.ALL -> "Installed and retained packages"
                state.capturedAt != null && state.access == AccessState.READY -> "Snapshot ${timeLabel(state.capturedAt)}"
                else -> if (showProfiles) "Installed in the selected profiles" else "Installed apps"
            }
            Text("${apps.size} ${if (apps.size == 1) "app" else "apps"} · $scope", style = MaterialTheme.typography.bodySmall, color = Muted, modifier = Modifier.padding(vertical = 6.dp))
        }
        if (state.loading && state.apps.isEmpty() || protection == null && protectionFilter != AppsProtectionFilter.ANY) {
            item { InfoCard("Finding your apps", "Reading apps and package protection levels on this device.", Icons.Rounded.Apps) }
        } else if (apps.isEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    InfoCard(if (actions.scanFailed) "Couldn't read apps" else if (type == PackageType.UNINSTALLED && state.uninstalledApps.isEmpty()) "No retained apps" else "No matching apps",
                        if (actions.scanFailed) "The app scan failed. Check profile access and try again."
                        else "Try another app name or reset your search and filters.", Icons.Rounded.Search)
                    if (actions.scanFailed) TextButton(onClick = actions.retry, modifier = Modifier.heightIn(min = 48.dp)) { Text("Retry") }
                    TextButton(onClick = { query = ""; type = PackageType.ALL; process = ProcessFilter.ALL; profileId = ALL_PROFILES;
                        packageState = AppsStateFilter.ANY; protectionFilter = AppsProtectionFilter.ANY; checkupFilter = AppsCheckupFilter.ANY; focusManager.clearFocus() },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("apps-reset-filters")) { Text("Reset filters") }
                }
            }
        } else {
            items(apps, key = { "${it.key}:${it.profile.serialNumber}" }) { app ->
                val level = protection?.get(app.packageName)
                val posture = AppPosture.resolve(app, null, state.firewallRules[app.key], state.protection.active, state.defaultBlockAll, accessReady = state.access == AccessState.READY)
                AppRow(app, sort = sort, modifier = Modifier.animateItem(), compact = compact,
                    protectionLabel = level?.name?.lowercase()?.replaceFirstChar { it.titlecase() },
                    posture = posture, energy = energyByUid[app.uid],
                    selectionMode = actions.selectionMode, selected = actions.selection.any { it == AppsSelection.from(app) },
                    selectionRefusal = actions.selectionRefusal(app), current = twoPane && state.isShowing(app),
                    showProfile = showProfiles,
                    onLongClick = { focusManager.clearFocus(); actions.select(app) },
                    onClick = { focusManager.clearFocus(); if (actions.selectionMode) actions.select(app) else onSelect(app) })
            }
        }
    }
    }
    // Unfolded: the inventory keeps its place on the left while the chosen app opens on the right.
    if (twoPane) Panes(primary = list, secondary = {
        val pinnedApps = state.apps.filter { app -> (effectiveProfileId == ALL_PROFILES || app.userId == effectiveProfileId) && state.pins.any { it.matches(app) } }
        PanePlaceholder(Icons.Rounded.Apps, "Choose an app",
            "Background access, battery optimization, network rules and package details open here, beside the list.") {
            if (pinnedApps.isNotEmpty()) {
                SectionHeading("Pinned apps")
                pinnedApps.forEach { app -> AppRow(app, compact = true, showProfile = showProfiles, onClick = { onSelect(app) }) }
            }
        }
    }) else list()
}

/** Whether [app] is the one whose details are open. */
internal fun UiState.isShowing(app: AppEntry): Boolean =
    selected?.let { it.key == app.key && it.profile.serialNumber == app.profile.serialNumber } == true

@Composable
internal fun appFilterColors() = FilterChipDefaults.filterChipColors(selectedContainerColor = MaterialTheme.colorScheme.primaryContainer, selectedLabelColor = Purple, containerColor = Ink, labelColor = Muted)
