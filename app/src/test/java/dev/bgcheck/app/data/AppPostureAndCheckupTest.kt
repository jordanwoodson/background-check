package dev.bgcheck.app.data

import dev.bgcheck.network.domain.model.FirewallRule
import dev.bgcheck.network.domain.model.InternetAdvice
import dev.bgcheck.network.domain.model.InternetRecommendation
import dev.bgcheck.network.domain.model.NetworkChangeKind
import dev.bgcheck.network.domain.model.NetworkChangeRecord
import dev.bgcheck.network.domain.model.NetworkChangeValue
import dev.bgcheck.network.domain.model.PackageCriticality
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppPostureAndCheckupTest {
    private val profile = AndroidProfile(0, "Personal", isWork = false, serialNumber = 0L, available = true)
    private val userApp = AppEntry("com.example.noisy", "Noisy App", 10421, system = false, dozeExempt = true, profile = profile)
    private val systemApp = AppEntry("com.android.carrierdefaultapp", "Carrier Default", 10110, system = true, dozeExempt = true, profile = profile)

    @Test fun postureNeverClaimsOfflineWhenFirewallIsOff() {
        val rule = FirewallRule("com.example.noisy", 0, 10421, "Noisy App", wifiBlocked = true, mobileBlocked = true)
        val whenOff = AppPosture.resolve(userApp, null, rule, firewallActive = false, accessReady = true)
        assertEquals(NetworkPosture.SAVED_OFFLINE, whenOff.network)
        assertTrue(whenOff.networkDetail.contains("firewall is off", ignoreCase = true))

        val whenOn = AppPosture.resolve(userApp, null, rule, firewallActive = true, accessReady = true)
        assertEquals(NetworkPosture.OFFLINE, whenOn.network)
    }

    @Test fun postureDistinguishesWifiOnlyMobileOnlyAndNoInternet() {
        val wifiOnlyRule = FirewallRule("com.example.noisy", 0, 10421, "Noisy App", wifiBlocked = false, mobileBlocked = true)
        assertEquals(
            NetworkPosture.WIFI_ONLY,
            AppPosture.resolve(userApp, null, wifiOnlyRule, firewallActive = true).network,
        )
        val mobileOnlyRule = FirewallRule("com.example.noisy", 0, 10421, "Noisy App", wifiBlocked = true, mobileBlocked = false)
        assertEquals(
            NetworkPosture.MOBILE_ONLY,
            AppPosture.resolve(userApp, null, mobileOnlyRule, firewallActive = true).network,
        )
        assertEquals(
            NetworkPosture.NO_INTERNET,
            AppPosture.resolve(userApp, null, null, firewallActive = true, hasInternetPermission = false).network,
        )
    }

    @Test fun quietPresetCombinesBackgroundAndDozeUnlessSystemExempt() {
        val exemptPolicy = PolicyState(
            packageName = userApp.packageName, backgroundMode = "allow", legacyMode = null,
            dozeExempt = true, systemExempt = false, userExempt = true, uidOverride = false,
            userId = 0, uid = userApp.uid, userSerial = 0L,
        )
        val quiet = PresetPlan.plan(
            preset = ContainmentPreset.QUIET, app = userApp, policy = exemptPolicy,
            canChangeBackground = true, canChangeDoze = true, canChangeNetwork = true,
            networkBlocked = false, firewallActive = true,
        )
        assertEquals(ControlAction.QUIET_BACKGROUND_AND_DOZE, quiet.policyAction)
        assertNull(quiet.blockAllNetwork)
        assertEquals(2, quiet.changes.size)
        assertTrue(quiet.available)
        assertFalse(quiet.alreadyMatched)

        val sysExemptPolicy = exemptPolicy.copy(systemExempt = true)
        val quietSystem = PresetPlan.plan(
            preset = ContainmentPreset.QUIET, app = userApp, policy = sysExemptPolicy,
            canChangeBackground = true, canChangeDoze = true, canChangeNetwork = true,
            networkBlocked = false, firewallActive = true,
        )
        assertEquals(ControlAction.RESTRICT_BACKGROUND, quietSystem.policyAction)
        assertTrue(quietSystem.skippedNotes.any { it.contains("Built-in Android Doze", ignoreCase = true) })
    }

    @Test fun offlineAndNormalPresetsReflectCurrentMatchAndCapabilities() {
        val restrictedPolicy = PolicyState(
            packageName = userApp.packageName, backgroundMode = "ignore", legacyMode = null,
            dozeExempt = false, systemExempt = false, userExempt = false, uidOverride = false,
            userId = 0, uid = userApp.uid, userSerial = 0L,
        )
        val alreadyOffline = PresetPlan.plan(
            preset = ContainmentPreset.OFFLINE, app = userApp, policy = restrictedPolicy,
            canChangeBackground = true, canChangeDoze = true, canChangeNetwork = true,
            networkBlocked = true, firewallActive = true,
        )
        assertTrue(alreadyOffline.alreadyMatched)
        assertFalse(alreadyOffline.available)

        val restoreNormal = PresetPlan.plan(
            preset = ContainmentPreset.NORMAL, app = userApp, policy = restrictedPolicy,
            canChangeBackground = true, canChangeDoze = true, canChangeNetwork = true,
            networkBlocked = true, firewallActive = true,
        )
        assertEquals(ControlAction.ALLOW_BACKGROUND, restoreNormal.policyAction)
        assertEquals(false, restoreNormal.blockAllNetwork)
        assertTrue(restoreNormal.available)
    }

    @Test fun verdictRespectsEssentialProtectionGate() {
        val internet = InternetRecommendation(InternetAdvice.KEEP_ALLOWED, "Core service", "Keep allowed")
        val verdict = AppVerdict.build(systemApp, PackageCriticality.ESSENTIAL, internet)
        assertTrue(verdict.removalLabel.contains("Essential"))
        assertEquals(PostureTone.WARN, verdict.removalTone)
        assertEquals(InternetAdvice.KEEP_ALLOWED.label, verdict.internetLabel)
    }

    @Test fun checkupSurfacesDozeExemptUserAppsAndTopBatteryUsers() {
        val energy = EnergySnapshot(
            uids = listOf(
                UidEnergy(userApp.uid, estimatedMah = 42.5, wakelockMs = 15_000),
                UidEnergy(systemApp.uid, estimatedMah = 12.0, wakelockMs = 2_000),
            ),
        )
        val checkup = CheckupSummary.build(
            apps = listOf(userApp, systemApp),
            firewallRules = emptyMap(),
            firewallActive = false,
            defaultBlockAll = false,
            energy = energy,
        )
        assertEquals(listOf(userApp), checkup.dozeExemptUserApps)
        assertEquals(listOf(userApp.uid, systemApp.uid), checkup.topBatteryApps.map { it.app.uid })
    }

    @Test fun changesDuringComparisonFiltersToBaselineWindow() {
        val baseline = BatteryComparisonSample(
            energy = EnergySnapshot(capturedAt = 1_000L),
            identities = emptyList(),
            elapsedRealtimeMs = 10_000L,
            bootCount = 1,
        )
        val later = baseline.copy(energy = EnergySnapshot(capturedAt = 5_000L), elapsedRealtimeMs = 14_000L)
        val session = BatteryComparisonSession(baseline, later)
        val policyBefore = PolicyState(userApp.packageName, "allow", null, true, false, true, false, userId = 0, uid = userApp.uid, userSerial = 0L)
        val policyAfter = policyBefore.copy(backgroundMode = "ignore", dozeExempt = false, userExempt = false)
        val changes = listOf(
            ChangeRecord("before", userApp.packageName, userApp.label, "Old change", 500L, policyBefore, policyAfter),
            ChangeRecord("during", userApp.packageName, userApp.label, "Quiet applied", 2_500L, policyBefore, policyAfter),
            ChangeRecord("after", userApp.packageName, userApp.label, "Later change", 6_000L, policyBefore, policyAfter),
        )
        val blockedRule = FirewallRule(userApp.packageName, 0, userApp.uid, userApp.label, wifiBlocked = true, mobileBlocked = true)
        val netChanges = listOf(
            NetworkChangeRecord(
                id = "net1", packageName = userApp.packageName, label = userApp.label,
                userId = 0, uid = userApp.uid, userSerial = 0L, firstInstallTime = 100L,
                profileName = "Personal", timestamp = 3_000L, kind = NetworkChangeKind.FIREWALL_RULE,
                before = NetworkChangeValue(firewallRule = null),
                after = NetworkChangeValue(firewallRule = blockedRule),
                description = "Blocked all networks",
            ),
        )
        val inWindow = CheckupSummary.changesDuringComparison(session, changes, netChanges, -1)
        assertEquals(listOf("network-net1", "during"), inWindow.map { it.id })
    }

    @Test fun policyEngineQuietCompoundActionUpdatesBothAndVerifies() = runBlocking {
        var bgMode = "allow"
        var userExempt = true
        val engine = PolicyEngine({ cmd ->
            when {
                cmd.take(3) == listOf("pm", "list", "packages") -> "package:${userApp.packageName} uid:${userApp.uid}"
                cmd.take(3) == listOf("cmd", "appops", "get") -> "RUN_ANY_IN_BACKGROUND: $bgMode"
                cmd.take(3) == listOf("cmd", "appops", "set") -> {
                    bgMode = cmd.last()
                    ""
                }
                cmd == listOf("cmd", "deviceidle", "whitelist") -> buildString {
                    append("system-excidle,android,1000\n")
                    if (userExempt) append("user,${userApp.packageName},${userApp.uid}\n")
                }
                cmd.take(3) == listOf("cmd", "deviceidle", "whitelist") -> {
                    val arg = cmd.last()
                    if (arg.startsWith("-")) userExempt = false
                    if (arg.startsWith("+")) userExempt = true
                    ""
                }
                cmd.take(2) == listOf("am", "get-standby-bucket") -> "10"
                else -> ""
            }
        }, userId = 0)

        val before = engine.read(userApp)
        assertEquals("allow", before.backgroundMode)
        assertEquals(true, before.dozeExempt)

        val after = engine.apply(userApp, before, ControlAction.QUIET_BACKGROUND_AND_DOZE)
        assertEquals("ignore", after.backgroundMode)
        assertEquals(false, after.dozeExempt)
        assertEquals(false, after.userExempt)

        val restored = engine.restore(userApp, before, after)
        assertEquals("allow", restored.backgroundMode)
        assertEquals(true, restored.dozeExempt)
    }
}
