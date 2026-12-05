package dev.bgcheck.app.screenshots

import android.Manifest
import dev.bgcheck.app.data.*
import dev.bgcheck.network.data.firewall.FirewallManager.FirewallState
import dev.bgcheck.network.domain.firewall.FirewallBackendType
import dev.bgcheck.network.domain.firewall.FirewallHealth
import dev.bgcheck.network.domain.model.FirewallRule
import dev.bgcheck.network.domain.model.NetworkPackage
import dev.bgcheck.network.domain.model.PackageType

internal object ScreenshotFixtures {
    const val sampledAt = 1_735_732_800_000L // noon UTC
    val profile = AndroidProfile(0, serialNumber = 0)
    val backend = FirewallBackendType.VPN

    private fun app(pkg: String, label: String, uid: Int, process: ProcessState, exempt: Boolean = false) =
        AppEntry(pkg, label, uid, system = false, processState = process, standbyBucket = 10,
            dozeExempt = exempt, profile = profile, firstInstallTime = sampledAt)

    val browser = app("org.mozilla.firefox", "Firefox", 10421, ProcessState.FOREGROUND)
    private val music = app("com.spotify.music", "Spotify", 10422, ProcessState.SERVICE, exempt = true)
    private val signal = app("org.thoughtcrime.securesms", "Signal", 10423, ProcessState.CACHED)
    val apps = listOf(browser, signal, music)

    val policy = PolicyState(browser.packageName, "ignore", "default", false, userExempt = false,
        standbyBucket = 10, uid = browser.uid, userSerial = 0, capturedAt = sampledAt)
    private val rule = FirewallRule(browser.packageName, uid = browser.uid, userSerial = 0, appName = browser.label,
        mobileBlocked = true, hasInternetPermission = true, createdAt = sampledAt, updatedAt = sampledAt)

    val networkPackages = apps.map { app ->
        NetworkPackage(app.packageName, uid = app.uid, userSerial = 0, name = app.label, icon = "", isEnabled = true,
            type = PackageType.USER, hasExplicitRule = app == browser, mobileBlocked = app == browser,
            roamingBlocked = app == browser, isNetworkBlocked = app == browser, permissionsKnown = true,
            networkPermissions = listOf(Manifest.permission.INTERNET))
    }

    val ready = UiState(
        access = AccessState.READY, loading = false, capturedAt = sampledAt,
        apps = apps, profiles = listOf(profile), firewallRules = mapOf(browser.key to rule),
        protection = ProtectionSummary.from(FirewallState.Running(backend), FirewallHealth.Healthy, listOf(profile), 0, false),
        battery = BatteryInfo(percent = 73, temperatureC = 31.4f, voltageMv = 4020,
            currentMa = -284.0, powerMw = -1141.7, capturedAt = sampledAt, powerState = BatteryPowerState.DISCHARGING),
        resources = ResourceSnapshot(
            processesKnown = true, cpuPercent = 18.6, cpuCoreCount = 8, capturedAt = sampledAt,
            memory = SystemMemory(8_192_000, 3_604_480, 2_097_152, 1_802_240),
            processes = listOf(
                ProcessResource(2431, 742, browser.uid, "u0_a421", browser.packageName, browser.packageName, "R", 24.8, 286_720, 2_516_582),
                ProcessResource(3128, 742, music.uid, "u0_a422", music.packageName, music.packageName, "S", 7.2, 164_864, 1_642_496),
            ),
        ),
        resourceHistory = listOf(12.4, 14.7, 10.8, 21.3, 28.1, 19.4, 16.8, 18.6).mapIndexed { i, cpu ->
            ResourceHistoryPoint(sampledAt - (7 - i) * 5_000L, cpu, 4_320_000L + i * 38_000L)
        },
        energy = EnergySnapshot(capturedAt = sampledAt, estimatedTotalMah = 864.3, batteryRealtimeMs = 23_040_000,
            components = listOf(PowerComponent("scrn", 312.6), PowerComponent("cpu", 184.2)),
            uids = listOf(UidEnergy(music.uid, 142.6), UidEnergy(browser.uid, 80.2))),
    )
}
