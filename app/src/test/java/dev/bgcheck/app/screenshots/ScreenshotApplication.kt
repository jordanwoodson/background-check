package dev.bgcheck.app.screenshots

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import dev.bgcheck.app.BackgroundViewModel
import dev.bgcheck.app.data.AccessState
import dev.bgcheck.network.De1984Application
import dev.bgcheck.network.De1984Dependencies
import dev.bgcheck.network.data.common.RootStatus
import dev.bgcheck.network.data.common.ShizukuStatus
import dev.bgcheck.network.data.firewall.FirewallManager
import dev.bgcheck.network.domain.firewall.FirewallBackendType
import dev.bgcheck.network.domain.firewall.FirewallHealth
import dev.bgcheck.network.presentation.viewmodel.*
import dev.bgcheck.network.ui.permissions.PermissionSetupUiState
import dev.bgcheck.network.ui.permissions.PermissionSetupViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.robolectric.shadow.api.Shadow
import org.robolectric.shadows.ShadowApplication
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import org.mockito.Mockito.RETURNS_DEEP_STUBS
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when` as whenever

/** Leave service startup, privilege probes and database reconciliation out of the rendering process. */
@Implements(De1984Application::class, isInAndroidSdk = false)
class ScreenshotApplication : ShadowApplication() {
    private lateinit var graph: De1984Dependencies

    @Implementation fun onCreate() {
        graph = mock(De1984Dependencies::class.java, RETURNS_DEEP_STUBS)
    }

    @Implementation fun getDependencies(): De1984Dependencies = graph
}

/** The permissions UI also looks up the graph through the process singleton. */
@Implements(De1984Dependencies.Companion::class, isInAndroidSdk = false)
class ScreenshotDependencies {
    @Implementation fun getInstance(context: Context) = (context.applicationContext as De1984Application).dependencies
}

/** Use the observable backend without starting the manager's service and privilege monitors. */
@Implements(FirewallManager::class, isInAndroidSdk = false)
class ScreenshotFirewall {
    private val backend = MutableStateFlow<FirewallBackendType?>(ScreenshotFixtures.backend)
    @Implementation fun getActiveBackendType(): StateFlow<FirewallBackendType?> = backend
}

/** Install into the activity store before composition, so every screen observes the same snapshot. */
internal fun ComponentActivity.installModels(access: AccessState, scanFailed: Boolean) {
    val deps = (application as De1984Application).dependencies
    val root = MutableStateFlow(RootStatus.NOT_ROOTED)
    val shizuku = MutableStateFlow(when (access) {
        AccessState.READY -> ShizukuStatus.RUNNING_WITH_PERMISSION
        AccessState.NEEDS_PERMISSION -> ShizukuStatus.RUNNING_NO_PERMISSION
        else -> ShizukuStatus.NOT_INSTALLED
    })
    val backend = MutableStateFlow<FirewallBackendType?>(ScreenshotFixtures.backend)
    whenever(deps.rootManager.rootStatus).thenReturn(root)
    whenever(deps.shizukuManager.shizukuStatus).thenReturn(shizuku)
    val manager = Shadow.newInstanceOf(FirewallManager::class.java)
    whenever(deps.firewallManager).thenReturn(manager)
    whenever(deps.superuserBannerState.showBanner).thenReturn(MutableStateFlow(false))

    val packages = mock(PackagesViewModel::class.java)
    val rootManager = deps.rootManager
    val shizukuManager = deps.shizukuManager
    whenever(packages.rootManager).thenReturn(rootManager)
    whenever(packages.shizukuManager).thenReturn(shizukuManager)
    whenever(packages.uiState).thenReturn(MutableStateFlow(PackagesUiState(isLoadingData = false)))
    whenever(packages.showRootBanner).thenReturn(MutableStateFlow(false))
    val settings = mock(SettingsViewModel::class.java)
    whenever(settings.uiState).thenReturn(MutableStateFlow(SettingsUiState(appVersion = "", buildNumber = "")))
    whenever(settings.rootStatus).thenReturn(root)
    whenever(settings.shizukuStatus).thenReturn(shizuku)
    whenever(settings.activeBackendType).thenReturn(backend)
    val permissions = mock(PermissionSetupViewModel::class.java)
    whenever(permissions.uiState).thenReturn(MutableStateFlow(PermissionSetupUiState(isLoading = false,
        hasBasicPermissions = true, hasVpnPermission = true, hasAdvancedPermissions = access == AccessState.READY)))

    val firewall = mock(FirewallViewModel::class.java)
    val rows = if (scanFailed) emptyList() else ScreenshotFixtures.networkPackages
    whenever(firewall.uiState).thenReturn(MutableStateFlow(FirewallUiState(packages = rows, isLoadingData = false,
        hasCompletedPackageScan = !scanFailed, isFirewallEnabled = true, scanFailed = scanFailed)))
    whenever(firewall.firewallHealth).thenReturn(MutableStateFlow(FirewallHealth.Healthy))
    rows.forEach { whenever(firewall.enforcedPackage(it.id)).thenReturn(it) }

    val models = listOf(packages, settings, firewall, permissions, mock(BackgroundViewModel::class.java))
    val factory = object : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T = requireNotNull(modelClass.cast(models.single(modelClass::isInstance)))
    }
    val provider = ViewModelProvider(this, factory)
    models.forEach { provider[it.javaClass] }
}
