package dev.bgcheck.app.screenshots

import android.content.Context
import android.content.pm.ApplicationInfo
import android.hardware.display.DisplayManager
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.window.layout.FoldingFeature
import androidx.window.testing.layout.FoldingFeature
import androidx.window.testing.layout.TestWindowLayoutInfo
import androidx.window.testing.layout.WindowLayoutInfoPublisherRule
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import dev.bgcheck.app.data.AccessState
import dev.bgcheck.app.data.UiState
import dev.bgcheck.app.ui.BackgroundCheckApp
import dev.bgcheck.app.ui.BackgroundCheckTheme
import dev.bgcheck.network.data.multiuser.HiddenApiHelper
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import java.util.Locale
import java.util.TimeZone

/** Fixture inventory has one personal profile. Let the production icon loader use Android's fallback. */
@Implements(HiddenApiHelper::class, isInAndroidSdk = false)
class ScreenshotUsers {
    @Implementation
    fun getUsers(context: Context) = listOf(HiddenApiHelper.UserProfile(0, "Personal", false, false, 0))

    @Implementation
    fun getApplicationInfoAsUser(context: Context, packageName: String, flags: Int, userId: Int): ApplicationInfo? = null
}

@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], shadows = [ScreenshotApplication::class, ScreenshotDependencies::class, ScreenshotFirewall::class, ScreenshotUsers::class])
class ScreenshotTest(private val display: Display) {
    enum class Display(val suffix: String, val qualifiers: String) {
        PHONE("phone", "w511dp-h1136dp-port-notnight-382dpi"),
        PHONE_DARK("phone-dark", "w511dp-h1136dp-port-night-382dpi"),
        COVER("cover", "w443dp-h961dp-port-notnight-390dpi"),
        UNFOLDED("unfolded", "w852dp-h883dp-port-notnight-390dpi"),
    }

    @get:Rule val compose = createEmptyComposeRule()
    @get:Rule val window = WindowLayoutInfoPublisherRule()
    private var scenario: ActivityScenario<ComponentActivity>? = null
    private val savedZone = TimeZone.getDefault()
    private val savedLocale = Locale.getDefault()

    @Before fun configureDisplay() {
        RuntimeEnvironment.setQualifiers("en-rUS-${display.qualifiers}")
        // At 390 dpi Robolectric rounds 443 dp down to 1079 px. Match the physical cover panel.
        if (display == Display.COVER) {
            val manager = RuntimeEnvironment.getApplication().getSystemService(DisplayManager::class.java)
            val panel = shadowOf(manager.getDisplay(android.view.Display.DEFAULT_DISPLAY))
            panel.setWidth(1080)
            panel.setRealWidth(1080)
        }
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
        Locale.setDefault(Locale.US)
        SystemClock.setCurrentTimeMillis(ScreenshotFixtures.sampledAt)
    }

    @After fun close() {
        scenario?.close()
        TimeZone.setDefault(savedZone)
        Locale.setDefault(savedLocale)
    }

    private fun show(page: String, initial: UiState = ScreenshotFixtures.ready, scanFailed: Boolean = false) {
        scenario = ActivityScenario.launch(ComponentActivity::class.java).onActivity { activity ->
            activity.enableEdgeToEdge()
            activity.installModels(initial.access, scanFailed)
            if (display == Display.UNFOLDED) {
                val hinge = FoldingFeature(activity, state = FoldingFeature.State.FLAT, orientation = FoldingFeature.Orientation.VERTICAL)
                window.overrideWindowLayoutInfo(TestWindowLayoutInfo(listOf(hinge)))
            }
            var state by mutableStateOf(initial)
            activity.setContent {
                BackgroundCheckTheme {
                    BackgroundCheckApp(state = state, onRefresh = {}, onConnect = {},
                        onSelect = { state = state.copy(selected = it, policy = ScreenshotFixtures.policy) },
                        onDismissDetail = { state = state.copy(selected = null) },
                        onAction = {}, onUndo = {}, onOpenAppSettings = {}, onOpenShizuku = {}, onOpenWirelessSettings = {},
                        onClearMessage = {}, onRefreshResources = {}, onRefreshEnergy = {}, onSetMonitorPaused = {},
                        onSetMonitorInterval = {}, onMonitorVisible = { state = state.copy(monitoring = it) }, onForceStop = {})
                }
            }
        }
        if (page != "overview") compose.onNodeWithTag("nav-$page").performClick()
        compose.waitForIdle()
    }

    private fun capture(name: String, root: SemanticsNodeInteraction = compose.onRoot()) {
        root.captureRoboImage("${name}_${display.suffix}.png", RoborazziOptions(
            recordOptions = RoborazziOptions.RecordOptions(resizeScale = 0.5),
            compareOptions = RoborazziOptions.CompareOptions(changeThreshold = 0f),
        ))
    }

    @Test fun overview() {
        show("overview")
        compose.onNodeWithText("System overview").assertIsDisplayed()
        if (display == Display.UNFOLDED) compose.onNodeWithTag("overview-list-secondary").assertIsDisplayed()
        capture("overview")
    }

    @Test fun apps() {
        show("apps")
        compose.onNodeWithText("Firefox").assertIsDisplayed()
        capture("apps")
    }

    @Test fun appsEmpty() {
        show("apps", ScreenshotFixtures.ready.copy(apps = emptyList()))
        compose.onNodeWithText("No matching apps").assertIsDisplayed()
        capture("apps-empty")
    }

    @Test fun detail() {
        show("apps")
        compose.onNodeWithTag("app-row-${ScreenshotFixtures.browser.key}").performClick()
        val close = hasContentDescription("Close app details")
        compose.onNode(close).assertIsDisplayed()
        if (display == Display.UNFOLDED) compose.onNodeWithTag("app-detail-pane").assertIsDisplayed()
        capture("app-detail", compose.onNode(isRoot() and hasAnyDescendant(close)))
    }

    @Test fun network() {
        show("network")
        compose.onNodeWithText("Firefox").assertIsDisplayed()
        capture("network")
    }

    @Test fun scanFailure() {
        show("network", scanFailed = true)
        compose.onNodeWithText("Couldn't read apps").assertIsDisplayed()
        capture("network-scan-error")
    }

    @Test fun monitor() {
        show("monitor")
        compose.onNodeWithText("CPU · all cores").assertIsDisplayed()
        capture("monitor")
    }

    @Test fun battery() {
        show("monitor")
        compose.onNodeWithText("Battery use").performClick()
        compose.onNodeWithText("Battery flow").assertIsDisplayed()
        capture("monitor-battery")
    }

    private fun settings(access: AccessState, title: String, name: String) {
        show("access", ScreenshotFixtures.ready.copy(access = access))
        compose.onNodeWithText(title).assertIsDisplayed()
        capture(name)
    }

    @Test fun settingsReady() = settings(AccessState.READY, "You’re connected", "settings-ready")
    @Test fun settingsMissing() = settings(AccessState.NOT_RUNNING, "Start Shizuku", "settings-missing")
    @Test fun settingsPermission() = settings(AccessState.NEEDS_PERMISSION, "Allow Background Check", "settings-permission")

    companion object {
        @JvmStatic @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun displays() = Display.entries.map { arrayOf<Any>(it) }
    }
}
