package dev.bgcheck.app

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.bgcheck.app.data.*
import dev.bgcheck.app.ui.BackgroundCheckApp
import dev.bgcheck.app.ui.BackgroundCheckTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Folded and unfolded layouts, using injected sample data. Run it in each posture: on the
 * Pixel 11 Pro Fold's cover display it expects one pane with sheets, and on the unfolded
 * inner display two panes that meet at the fold in the middle of the window.
 */
@RunWith(AndroidJUnit4::class)
class FoldPanesUiTest {
    @get:Rule val compose = createComposeRule()

    private val signal = AppEntry("org.thoughtcrime.securesms", "Signal", 10421, false, processState = ProcessState.SERVICE)
    private val firefox = AppEntry("org.mozilla.firefox", "Firefox", 10422, false, processState = ProcessState.FOREGROUND)
    private val configuration = InstrumentationRegistry.getInstrumentation().targetContext.resources.configuration
    private val expectTwoPanes = configuration.screenWidthDp >= 840 && configuration.screenHeightDp >= 600 && configuration.fontScale <= 1.3f

    private fun show() {
        val state = mutableStateOf(UiState(access = AccessState.READY, loading = false, apps = listOf(signal, firefox),
            resources = ResourceSnapshot(processesKnown = true, cpuPercent = 12.0, capturedAt = 1L,
                processes = listOf(ProcessResource(2431, 742, firefox.uid, "u0_a422", "org.mozilla.firefox", "org.mozilla.firefox", "R", 24.8, 286_720, 2_516_582)))))
        compose.setContent {
            BackgroundCheckTheme {
                BackgroundCheckApp(
                    state = state.value, onRefresh = {}, onConnect = {},
                    onSelect = { state.value = state.value.copy(selected = it) },
                    onDismissDetail = { state.value = state.value.copy(selected = null) },
                    onAction = {}, onUndo = {}, onOpenAppSettings = {}, onOpenShizuku = {}, onOpenWirelessSettings = {},
                    onClearMessage = {}, onRefreshResources = {}, onRefreshEnergy = {}, onSetMonitorPaused = {},
                    onSetMonitorInterval = {}, onMonitorVisible = {}, onForceStop = {},
                )
            }
        }
    }

    private fun bounds(tag: String) = compose.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot
    private fun fold() = compose.onRoot().fetchSemanticsNode().boundsInRoot.width / 2

    @Test fun appDetailsOpenBesideTheListUnfoldedAndAsASheetFolded() {
        show()
        compose.onNodeWithTag("nav-apps").performClick()
        compose.onNodeWithText("Signal").performClick()
        compose.onNodeWithContentDescription("Close app details").assertExists()
        if (!expectTwoPanes) {
            compose.onNodeWithTag("app-detail-pane").assertDoesNotExist()
            return
        }
        // The list keeps its place left of the fold; details begin at the fold.
        assertEquals(fold(), bounds("app-detail-pane").left, 1f)
        assertTrue(bounds("apps-list").right <= fold() + 1f)
        compose.onNodeWithTag("app-row-${signal.key}").assertIsSelected()
        // Another row replaces the open details without closing them first.
        compose.onNodeWithTag("app-row-${firefox.key}").assertIsDisplayed().performClick()
        compose.onNode(hasText("org.mozilla.firefox") and hasAnyAncestor(hasTestTag("app-detail-pane"))).assertExists()
        compose.onNodeWithTag("app-row-${firefox.key}").assertIsSelected()
        // Changing page closes the details that were open beside the navigation.
        compose.onNodeWithTag("nav-monitor").performClick()
        compose.onNodeWithTag("app-detail-pane").assertDoesNotExist()
    }

    @Test fun unfoldedScreensSplitAtTheFold() {
        assumeTrue(expectTwoPanes)
        show()
        for (page in listOf("overview", "monitor", "access")) {
            compose.onNodeWithTag("nav-$page").performClick()
            compose.waitForIdle()
            assertTrue("$page list crosses the fold", bounds("$page-list").right <= fold() + 1f)
            assertEquals("$page second pane starts at the fold", fold(), bounds("$page-list-secondary").left, 1f)
        }
    }

    @Test fun foldedScreensUseOneListAndTheDock() {
        assumeTrue(!expectTwoPanes && configuration.screenWidthDp < 600)
        show()
        for (page in listOf("overview", "monitor", "access")) {
            compose.onNodeWithTag("nav-$page").performClick()
            compose.onNodeWithTag("$page-list-secondary").assertDoesNotExist()
            // The dock sits below the page's list.
            assertTrue(bounds("nav-$page").top >= bounds("$page-list").bottom - 1f)
        }
    }

    @Test fun unfoldedProcessDetailsReplaceTheProcessListNotTheDeviceReadings() {
        assumeTrue(expectTwoPanes)
        show()
        compose.onNodeWithTag("nav-monitor").performClick()
        compose.onNodeWithTag("process-row-2431").performClick()
        assertEquals(fold(), bounds("process-detail").left, 1f)
        compose.onNodeWithText("CPU · all cores").assertIsDisplayed()
        compose.onNodeWithTag("monitor-list-secondary").assertDoesNotExist()
        compose.onNodeWithContentDescription("Close Process details").performClick()
        compose.onNodeWithTag("monitor-list-secondary").assertIsDisplayed()
    }
}
