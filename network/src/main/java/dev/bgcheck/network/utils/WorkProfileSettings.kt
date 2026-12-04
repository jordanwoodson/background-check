package dev.bgcheck.network.utils

import android.content.Context
import dev.bgcheck.network.data.multiuser.HiddenApiHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Controls whether work-profile and other secondary-profile support is active.
 *
 * Effective support is always off when no secondary profile is present on the device.
 * When a secondary profile is present, the stored preference (defaulting to on) decides.
 */
object WorkProfileSettings {
    private val _revision = MutableStateFlow(0L)
    val revision: StateFlow<Long> = _revision.asStateFlow()

    fun isPreferenceEnabled(context: Context): Boolean =
        context.getSharedPreferences(Constants.Settings.PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(Constants.Settings.KEY_WORK_PROFILE_SUPPORT, Constants.Settings.DEFAULT_WORK_PROFILE_SUPPORT)

    fun setPreferenceEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(Constants.Settings.PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(Constants.Settings.KEY_WORK_PROFILE_SUPPORT, enabled)
            .apply()
        _revision.value += 1
    }

    fun notifyChanged() {
        _revision.value += 1
    }

    fun isPresent(
        profiles: List<HiddenApiHelper.UserProfile>,
        ownUserId: Int = Constants.Firewall.ownUserId(),
    ): Boolean = profiles.any { it.userId != ownUserId }

    fun isEffective(present: Boolean, preferenceEnabled: Boolean): Boolean = present && preferenceEnabled

    fun filterUsers(
        profiles: List<HiddenApiHelper.UserProfile>,
        preferenceEnabled: Boolean,
        ownUserId: Int = Constants.Firewall.ownUserId(),
    ): List<HiddenApiHelper.UserProfile> {
        if (isEffective(isPresent(profiles, ownUserId), preferenceEnabled)) return profiles
        return profiles.filter { it.userId == ownUserId }.ifEmpty { profiles.take(1) }
    }
}
