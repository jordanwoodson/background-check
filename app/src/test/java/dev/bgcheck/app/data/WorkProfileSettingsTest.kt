package dev.bgcheck.app.data

import dev.bgcheck.network.data.multiuser.HiddenApiHelper
import dev.bgcheck.network.utils.WorkProfileSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkProfileSettingsTest {
    private val personalUser = HiddenApiHelper.UserProfile(0, "Personal", isWorkProfile = false, isCloneProfile = false, serialNumber = 0)
    private val workUser = HiddenApiHelper.UserProfile(10, "Work", isWorkProfile = true, isCloneProfile = false, serialNumber = 11)
    private val cloneUser = HiddenApiHelper.UserProfile(11, "Clone", isWorkProfile = false, isCloneProfile = true, serialNumber = 12)

    @Test fun presenceDetectsSecondaryProfilesOnly() {
        assertFalse(WorkProfileSettings.isPresent(listOf(personalUser), ownUserId = 0))
        assertFalse(WorkProfileSettings.isPresent(emptyList(), ownUserId = 0))
        assertFalse(WorkProfileSettings.isPresent(listOf(workUser), ownUserId = 10))
        assertTrue(WorkProfileSettings.isPresent(listOf(personalUser, workUser), ownUserId = 0))
        assertTrue(WorkProfileSettings.isPresent(listOf(personalUser, cloneUser), ownUserId = 0))
    }

    @Test fun effectiveStateIsOffWhenAbsentAndToggleableWhenPresent() {
        assertFalse(WorkProfileSettings.isEffective(present = false, preferenceEnabled = true))
        assertFalse(WorkProfileSettings.isEffective(present = false, preferenceEnabled = false))
        assertTrue(WorkProfileSettings.isEffective(present = true, preferenceEnabled = true))
        assertFalse(WorkProfileSettings.isEffective(present = true, preferenceEnabled = false))
    }

    @Test fun filterUsersLimitsToOwnProfileWhenOffOrAbsent() {
        val both = listOf(personalUser, workUser)
        assertEquals(both, WorkProfileSettings.filterUsers(both, preferenceEnabled = true, ownUserId = 0))
        assertEquals(listOf(personalUser), WorkProfileSettings.filterUsers(both, preferenceEnabled = false, ownUserId = 0))
        assertEquals(listOf(personalUser), WorkProfileSettings.filterUsers(listOf(personalUser), preferenceEnabled = true, ownUserId = 0))
    }

    @Test fun uiStateShowWorkProfilesHonorsBothPresenceAndToggle() {
        val personal = AndroidProfile(0, "Personal", serialNumber = 0)
        val work = AndroidProfile(10, "Work", isWork = true, serialNumber = 11)
        val personalApp = AppEntry("dev.fixture.app", "App", 10421, false, profile = personal)
        val workApp = personalApp.copy(uid = 1010421, profile = work)

        assertFalse(UiState(profiles = listOf(personal), apps = listOf(personalApp), workProfilePresent = false, workProfileSupportEnabled = true).showWorkProfiles)
        assertTrue(UiState(profiles = listOf(personal, work), apps = listOf(personalApp, workApp), workProfilePresent = true, workProfileSupportEnabled = true).showWorkProfiles)
        assertFalse(UiState(profiles = listOf(personal, work), apps = listOf(personalApp, workApp), workProfilePresent = true, workProfileSupportEnabled = false).showWorkProfiles)
        assertTrue(UiState(profiles = listOf(personal), workProfilePresent = true, workProfileSupportEnabled = true).showWorkProfiles)
        assertFalse(UiState(profiles = listOf(personal), workProfilePresent = true, workProfileSupportEnabled = false).showWorkProfiles)
    }
}
