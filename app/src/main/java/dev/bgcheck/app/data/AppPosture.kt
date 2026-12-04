package dev.bgcheck.app.data

import dev.bgcheck.network.domain.model.FirewallRule
import dev.bgcheck.network.domain.model.InternetAdvice
import dev.bgcheck.network.domain.model.InternetRecommendation
import dev.bgcheck.network.domain.model.PackageCriticality

enum class PostureTone { GOOD, INFO, WARN, BLOCKED, MUTED }

enum class ActivityPosture(val label: String, val tone: PostureTone) {
    DOZE_EXEMPT("Doze-exempt", PostureTone.WARN),
    RESTRICTED("Restricted", PostureTone.GOOD),
    ALLOWED("Allowed", PostureTone.INFO),
    OPTIMIZED("Optimized", PostureTone.INFO),
    UNKNOWN("Access needed", PostureTone.MUTED),
}

enum class NetworkPosture(val label: String, val tone: PostureTone) {
    OFFLINE("Offline", PostureTone.BLOCKED),
    WIFI_ONLY("Wi-Fi only", PostureTone.WARN),
    MOBILE_ONLY("Mobile only", PostureTone.WARN),
    PARTIAL("Partial block", PostureTone.WARN),
    ONLINE("Online", PostureTone.GOOD),
    NO_INTERNET("No internet", PostureTone.MUTED),
    FIREWALL_OFF("Firewall off", PostureTone.MUTED),
    SAVED_OFFLINE("Rule: Offline", PostureTone.MUTED),
    SAVED_PARTIAL("Rule: Partial", PostureTone.MUTED),
}

enum class PackagePosture(val label: String, val tone: PostureTone) {
    INSTALLED("Installed", PostureTone.INFO),
    DISABLED("Disabled", PostureTone.WARN),
    REMOVED("Removed", PostureTone.MUTED),
}

data class AppPosture(
    val activity: ActivityPosture,
    val network: NetworkPosture,
    val pkg: PackagePosture,
    val activityDetail: String,
    val networkDetail: String,
    val packageDetail: String,
) {
    companion object {
        fun resolve(
            app: AppEntry,
            policy: PolicyState?,
            rule: FirewallRule?,
            firewallActive: Boolean,
            defaultBlockAll: Boolean = false,
            hasInternetPermission: Boolean? = null,
            accessReady: Boolean = true,
        ): AppPosture {
            val pkgPosture = when {
                !app.installed -> PackagePosture.REMOVED
                !app.enabled -> PackagePosture.DISABLED
                else -> PackagePosture.INSTALLED
            }
            val pkgDetail = when (pkgPosture) {
                PackagePosture.REMOVED -> "Retained by Android; not installed"
                PackagePosture.DISABLED -> if (app.system) "System package disabled" else "Disabled"
                PackagePosture.INSTALLED -> if (app.system) "System · ${app.processState.label}" else "User · ${app.processState.label}"
            }

            val dozeExempt = policy?.dozeExempt ?: app.dozeExempt
            val bgMode = policy?.backgroundMode
            val activityPosture = when {
                !app.installed || !accessReady -> ActivityPosture.UNKNOWN
                bgMode in setOf("ignore", "deny") -> ActivityPosture.RESTRICTED
                dozeExempt == true -> ActivityPosture.DOZE_EXEMPT
                bgMode == "allow" -> ActivityPosture.ALLOWED
                dozeExempt == false -> ActivityPosture.OPTIMIZED
                else -> ActivityPosture.UNKNOWN
            }
            val activityDetail = when {
                !app.installed -> "Not installed"
                !accessReady -> "Connect Shizuku to read"
                bgMode in setOf("ignore", "deny") && dozeExempt == true -> "Background restricted · Doze-exempt"
                bgMode in setOf("ignore", "deny") -> "Background restricted · Doze optimized"
                dozeExempt == true -> "Bypasses Doze idle limits"
                bgMode == "allow" -> "Background allowed · Doze optimized"
                dozeExempt == false -> "Doze optimized"
                else -> "Open details to read rules"
            }

            val networkPosture = resolveNetwork(
                installed = app.installed,
                rule = rule,
                firewallActive = firewallActive,
                defaultBlockAll = defaultBlockAll,
                hasInternetPermission = hasInternetPermission,
            )
            val networkDetail = when (networkPosture) {
                NetworkPosture.NO_INTERNET -> if (!app.installed) "Not installed" else "No INTERNET permission"
                NetworkPosture.OFFLINE -> "All networks blocked by firewall"
                NetworkPosture.WIFI_ONLY -> "Mobile blocked · Wi-Fi allowed"
                NetworkPosture.MOBILE_ONLY -> "Wi-Fi blocked · Mobile allowed"
                NetworkPosture.PARTIAL -> "Partial firewall block"
                NetworkPosture.ONLINE -> "Allowed by active firewall"
                NetworkPosture.FIREWALL_OFF -> "Firewall off · traffic unrestricted"
                NetworkPosture.SAVED_OFFLINE -> "Saved block rule · firewall is off"
                NetworkPosture.SAVED_PARTIAL -> "Saved partial rule · firewall is off"
            }

            return AppPosture(activityPosture, networkPosture, pkgPosture, activityDetail, networkDetail, pkgDetail)
        }

        fun resolveNetwork(
            installed: Boolean,
            rule: FirewallRule?,
            firewallActive: Boolean,
            defaultBlockAll: Boolean = false,
            hasInternetPermission: Boolean? = null,
        ): NetworkPosture {
            if (!installed || hasInternetPermission == false) return NetworkPosture.NO_INTERNET
            val effectiveWifiBlocked = rule?.takeIf { it.enabled }?.wifiBlocked ?: defaultBlockAll
            val effectiveMobileBlocked = rule?.takeIf { it.enabled }?.mobileBlocked ?: defaultBlockAll
            val effectiveRoamingBlocked = rule?.takeIf { it.enabled }?.blockWhenRoaming ?: defaultBlockAll
            val effectiveLanBlocked = rule?.takeIf { it.enabled }?.lanBlocked ?: false
            val fullyBlocked = effectiveWifiBlocked && effectiveMobileBlocked
            val anyBlocked = effectiveWifiBlocked || effectiveMobileBlocked || effectiveRoamingBlocked || effectiveLanBlocked

            if (!firewallActive) {
                return when {
                    rule == null || !rule.enabled -> NetworkPosture.FIREWALL_OFF
                    fullyBlocked -> NetworkPosture.SAVED_OFFLINE
                    anyBlocked -> NetworkPosture.SAVED_PARTIAL
                    else -> NetworkPosture.FIREWALL_OFF
                }
            }
            return when {
                fullyBlocked -> NetworkPosture.OFFLINE
                effectiveMobileBlocked && !effectiveWifiBlocked -> NetworkPosture.WIFI_ONLY
                effectiveWifiBlocked && !effectiveMobileBlocked -> NetworkPosture.MOBILE_ONLY
                anyBlocked -> NetworkPosture.PARTIAL
                else -> NetworkPosture.ONLINE
            }
        }
    }
}

data class AppVerdict(
    val description: String,
    val removalLabel: String,
    val removalDetail: String,
    val removalTone: PostureTone,
    val internetLabel: String,
    val internetDetail: String,
    val internetTone: PostureTone,
) {
    companion object {
        fun build(
            app: AppEntry,
            criticality: PackageCriticality?,
            internet: InternetRecommendation,
        ): AppVerdict {
            val cana = app.debloatRecommendation
            val (removalLabel, removalTone) = when {
                !app.installed -> when (cana.rating) {
                    DebloatRating.RECOMMENDED -> "Removed · Cana recommended" to PostureTone.INFO
                    DebloatRating.UNSAFE, DebloatRating.EXPERT -> "Removed · ${cana.rating.label} to remove" to PostureTone.WARN
                    else -> "Removed for this user" to PostureTone.MUTED
                }
                criticality == PackageCriticality.ESSENTIAL -> "Protected · Essential system" to PostureTone.WARN
                criticality == PackageCriticality.IMPORTANT && cana.rating != DebloatRating.RECOMMENDED -> "Protected · Important system" to PostureTone.WARN
                cana.rating == DebloatRating.RECOMMENDED -> "Recommended to remove (Cana)" to PostureTone.GOOD
                cana.rating == DebloatRating.ADVANCED -> "Advanced removal · review first" to PostureTone.INFO
                cana.rating == DebloatRating.EXPERT -> "Caution · Expert removal" to PostureTone.WARN
                cana.rating == DebloatRating.UNSAFE -> "Keep · Unsafe to remove" to PostureTone.WARN
                !app.system -> "User app · safe to remove" to PostureTone.INFO
                criticality == PackageCriticality.BLOATWARE -> "Optional bloatware" to PostureTone.GOOD
                criticality == PackageCriticality.OPTIONAL -> "Optional system app" to PostureTone.INFO
                else -> "System app · not rated by Cana" to PostureTone.MUTED
            }
            val removalDetail = buildString {
                if (criticality != null) {
                    append("Uninstall gate: ${criticality.name.lowercase().replaceFirstChar { it.titlecase() }}.")
                }
                if (cana.rating != DebloatRating.NOT_RATED) {
                    if (isNotEmpty()) append(" ")
                    append(cana.rating.explanation)
                } else if (isEmpty()) {
                    append(cana.rating.explanation)
                }
            }
            val internetTone = when (internet.advice) {
                InternetAdvice.BLOCK_OPTIONAL -> PostureTone.GOOD
                InternetAdvice.KEEP_ALLOWED -> PostureTone.WARN
                InternetAdvice.ALLOW_IF_USED, InternetAdvice.REVIEW -> PostureTone.INFO
                InternetAdvice.NO_DIRECT_ACCESS, InternetAdvice.UNINSTALLED -> PostureTone.MUTED
            }
            return AppVerdict(
                description = app.description.text,
                removalLabel = removalLabel,
                removalDetail = removalDetail,
                removalTone = removalTone,
                internetLabel = internet.advice.label,
                internetDetail = internet.reason,
                internetTone = internetTone,
            )
        }
    }
}

enum class ContainmentPreset(val label: String, val summary: String) {
    QUIET("Quiet", "Restrict background work and keep Doze optimized."),
    OFFLINE("Offline", "Block all network access and restrict background work."),
    NORMAL("Normal", "Allow background work and restore network access."),
}

data class PresetPlan(
    val preset: ContainmentPreset,
    val policyAction: ControlAction?,
    val blockAllNetwork: Boolean?,
    val changes: List<String>,
    val skippedNotes: List<String>,
    val alreadyMatched: Boolean,
    val available: Boolean,
) {
    companion object {
        fun plan(
            preset: ContainmentPreset,
            app: AppEntry,
            policy: PolicyState?,
            canChangeBackground: Boolean,
            canChangeDoze: Boolean,
            canChangeNetwork: Boolean,
            networkBlocked: Boolean?,
            firewallActive: Boolean,
        ): PresetPlan {
            val changes = mutableListOf<String>()
            val notes = mutableListOf<String>()
            var policyAction: ControlAction? = null
            var blockAllNetwork: Boolean? = null

            val bgRestricted = policy?.backgroundMode in setOf("ignore", "deny") &&
                (app.targetSdk >= 26 || policy?.legacyMode in setOf("ignore", "deny"))
            val bgAllowed = policy?.backgroundMode == "allow" &&
                (app.targetSdk >= 26 || policy?.legacyMode == "allow")
            val dozeExempt = policy?.dozeExempt == true
            val canOptimizeDoze = canChangeDoze && policy?.systemExempt == false

            when (preset) {
                ContainmentPreset.QUIET -> {
                    val needsRestrict = !bgRestricted
                    val needsOptimize = dozeExempt && canOptimizeDoze
                    if (needsRestrict && !canChangeBackground) {
                        notes += "Background rule cannot be changed here."
                    }
                    if (dozeExempt && !canOptimizeDoze) {
                        notes += if (policy?.systemExempt == true) "Built-in Android Doze exemption stays in place."
                        else "Doze optimization cannot be changed here."
                    }
                    when {
                        needsRestrict && canChangeBackground && needsOptimize -> {
                            policyAction = ControlAction.QUIET_BACKGROUND_AND_DOZE
                            changes += "Restrict background work"
                            changes += "Remove Doze exemption"
                        }
                        needsRestrict && canChangeBackground -> {
                            policyAction = ControlAction.RESTRICT_BACKGROUND
                            changes += "Restrict background work"
                        }
                        needsOptimize -> {
                            policyAction = ControlAction.OPTIMIZE_DOZE
                            changes += "Remove Doze exemption"
                        }
                    }
                    val matched = bgRestricted && (!dozeExempt || !canOptimizeDoze)
                    return PresetPlan(preset, policyAction, null, changes, notes, matched, changes.isNotEmpty())
                }

                ContainmentPreset.OFFLINE -> {
                    if (networkBlocked != true) {
                        if (canChangeNetwork) {
                            blockAllNetwork = true
                            changes += if (firewallActive) "Block all network access" else "Save block-all firewall rule (applies when firewall is on)"
                        } else {
                            notes += "Network access cannot be blocked for this package."
                        }
                    }
                    val needsRestrict = !bgRestricted
                    val needsOptimize = dozeExempt && canOptimizeDoze
                    if (needsRestrict && canChangeBackground && needsOptimize) {
                        policyAction = ControlAction.QUIET_BACKGROUND_AND_DOZE
                        changes += "Restrict background work"
                        changes += "Remove Doze exemption"
                    } else if (needsRestrict && canChangeBackground) {
                        policyAction = ControlAction.RESTRICT_BACKGROUND
                        changes += "Restrict background work"
                    } else if (needsOptimize) {
                        policyAction = ControlAction.OPTIMIZE_DOZE
                        changes += "Remove Doze exemption"
                    } else if (needsRestrict && !canChangeBackground) {
                        notes += "Background rule cannot be changed here; only network rule will apply."
                    }
                    val matched = (networkBlocked == true || !canChangeNetwork) && (bgRestricted || !canChangeBackground) && (!dozeExempt || !canOptimizeDoze) && (canChangeNetwork || canChangeBackground)
                    return PresetPlan(preset, policyAction, blockAllNetwork, changes, notes, matched, changes.isNotEmpty())
                }

                ContainmentPreset.NORMAL -> {
                    if (networkBlocked == true) {
                        if (canChangeNetwork) {
                            blockAllNetwork = false
                            changes += "Allow network access"
                        } else {
                            notes += "Network rule cannot be changed here."
                        }
                    }
                    if (!bgAllowed) {
                        if (canChangeBackground) {
                            policyAction = ControlAction.ALLOW_BACKGROUND
                            changes += "Allow background work"
                        } else {
                            notes += "Background rule cannot be changed here."
                        }
                    }
                    val matched = (networkBlocked != true || !canChangeNetwork) && (bgAllowed || !canChangeBackground) && (canChangeNetwork || canChangeBackground)
                    return PresetPlan(preset, policyAction, blockAllNetwork, changes, notes, matched, changes.isNotEmpty())
                }
            }
        }
    }
}
