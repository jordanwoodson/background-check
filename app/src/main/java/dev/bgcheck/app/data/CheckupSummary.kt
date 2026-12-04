package dev.bgcheck.app.data

import dev.bgcheck.network.domain.model.FirewallRule
import dev.bgcheck.network.domain.model.InternetAdvice
import dev.bgcheck.network.domain.model.InternetRecommendations

enum class AppsCheckupFilter(val label: String) {
    ANY("Any focus"),
    DOZE_EXEMPT("Doze-exempt"),
    DEBLOAT_RECOMMENDED("Debloat recommended"),
    CONSIDER_BLOCKING("Consider blocking"),
    FIREWALL_BLOCKED("Firewall blocked"),
}

data class BatteryCulprit(
    val app: AppEntry,
    val energy: UidEnergy,
    val sharedCount: Int,
)

data class CheckupSummary(
    val dozeExemptUserApps: List<AppEntry> = emptyList(),
    val debloatCandidates: List<AppEntry> = emptyList(),
    val networkBlockCandidates: List<AppEntry> = emptyList(),
    val firewallBlockedApps: List<AppEntry> = emptyList(),
    val topBatteryApps: List<BatteryCulprit> = emptyList(),
) {
    val hasActionableItems: Boolean
        get() = dozeExemptUserApps.isNotEmpty() ||
            debloatCandidates.isNotEmpty() ||
            networkBlockCandidates.isNotEmpty() ||
            topBatteryApps.isNotEmpty()

    companion object {
        fun build(
            apps: List<AppEntry>,
            firewallRules: Map<String, FirewallRule>,
            firewallActive: Boolean,
            defaultBlockAll: Boolean,
            energy: EnergySnapshot?,
        ): CheckupSummary {
            val installed = apps.filter { it.installed }
            val appsByUid = installed.groupBy { it.uid }
            val dozeExemptUser = installed.filter { !it.system && it.dozeExempt == true }
            val debloat = installed.filter { it.debloatRecommendation.rating == DebloatRating.RECOMMENDED }
            val blocked = installed.filter { app ->
                val rule = firewallRules[app.key]
                isRuleBlocked(rule, defaultBlockAll)
            }
            val blockCandidates = installed.filter { app ->
                val shared = (appsByUid[app.uid]?.size ?: 0) > 1
                val advice = InternetRecommendations.forPackage(
                    packageName = app.packageName,
                    system = app.system,
                    installed = true,
                    uid = app.uid,
                    sharedUid = shared,
                    enabled = app.enabled,
                ).advice
                advice == InternetAdvice.BLOCK_OPTIONAL && !isRuleBlocked(firewallRules[app.key], defaultBlockAll)
            }
            val topBattery = energy?.uids.orEmpty()
                .filter { (it.estimatedMah ?: 0.0) > 0.0 }
                .sortedByDescending { it.estimatedMah ?: 0.0 }
                .mapNotNull { uidEnergy ->
                    val group = appsByUid[uidEnergy.uid].orEmpty()
                    val representative = group.firstOrNull { !it.system } ?: group.firstOrNull() ?: return@mapNotNull null
                    BatteryCulprit(representative, uidEnergy, group.size)
                }
                .take(3)

            return CheckupSummary(
                dozeExemptUserApps = dozeExemptUser,
                debloatCandidates = debloat,
                networkBlockCandidates = blockCandidates,
                firewallBlockedApps = blocked,
                topBatteryApps = topBattery,
            )
        }

        fun matchesCheckupFilter(
            app: AppEntry,
            filter: AppsCheckupFilter,
            firewallRules: Map<String, FirewallRule>,
            defaultBlockAll: Boolean,
            sharedUid: Boolean,
        ): Boolean = when (filter) {
            AppsCheckupFilter.ANY -> true
            AppsCheckupFilter.DOZE_EXEMPT -> app.installed && app.dozeExempt == true
            AppsCheckupFilter.DEBLOAT_RECOMMENDED -> app.installed && app.debloatRecommendation.rating == DebloatRating.RECOMMENDED
            AppsCheckupFilter.CONSIDER_BLOCKING -> app.installed && InternetRecommendations.forPackage(
                packageName = app.packageName,
                system = app.system,
                installed = true,
                uid = app.uid,
                sharedUid = sharedUid,
                enabled = app.enabled,
            ).advice == InternetAdvice.BLOCK_OPTIONAL && !isRuleBlocked(firewallRules[app.key], defaultBlockAll)
            AppsCheckupFilter.FIREWALL_BLOCKED -> app.installed && isRuleBlocked(firewallRules[app.key], defaultBlockAll)
        }

        fun changesDuringComparison(
            session: BatteryComparisonSession?,
            policies: List<ChangeRecord>,
            network: List<dev.bgcheck.network.domain.model.NetworkChangeRecord>,
            profileId: Int,
        ): List<TimelineEntry> {
            val start = session?.baseline?.energy?.capturedAt ?: return emptyList()
            val end = session.later?.energy?.capturedAt ?: Long.MAX_VALUE
            return ChangeTimeline.entries(policies, network, profileId, "", HistorySort.TIME, SortDirection.DESCENDING)
                .filter { it.timestamp in start..end }
        }

        private fun isRuleBlocked(rule: FirewallRule?, defaultBlockAll: Boolean): Boolean =
            rule?.takeIf { it.enabled }?.let { it.wifiBlocked || it.mobileBlocked || it.blockWhenRoaming || it.lanBlocked }
                ?: defaultBlockAll
    }
}
