package dev.bgcheck.app.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker

/*
 * Layouts for the Pixel 11 Pro Fold, at its default display size:
 *
 *   Folded    cover panel 1080 × 2342 px, about 443 × 961 dp. One pane with the
 *             navigation dock at the bottom; details open as bottom sheets.
 *   Unfolded  inner panel 2076 × 2152 px, about 852 × 883 dp, with the fold down
 *             the middle. A navigation rail and two panes that meet at the fold,
 *             so nothing is drawn across the crease.
 *   Tabletop  unfolded, rotated and half open. The same two panes stacked above
 *             and below the hinge, with the dock on the lower half.
 *
 * Sizes are measured from the window and the reported fold, never hard-coded,
 * so other display sizes, split-screen and other foldables get the same rules.
 */

internal enum class NavigationStyle { DOCK, RAIL }
internal enum class PaneSplit { NONE, SIDE_BY_SIDE, STACKED }

/** A fold or hinge crossing the app window, in window dp. */
internal data class Hinge(
    val left: Float, val top: Float, val right: Float, val bottom: Float,
    val vertical: Boolean,
    /** True when the fold divides the window into two separate viewing areas, such as a half-open hinge. */
    val separating: Boolean,
)

internal data class FoldSpec(
    val navigation: NavigationStyle = NavigationStyle.DOCK,
    val split: PaneSplit = PaneSplit.NONE,
    /** Space ahead of the primary pane along the split axis: the rail's width, or the header's height when stacked. */
    val leadingDp: Float = 0f,
    /** Extent of the primary pane along the split axis. The secondary pane takes what remains. */
    val primaryDp: Float = 0f,
    /** Thickness of the hinge, kept clear between the panes. */
    val gapDp: Float = 0f,
) {
    val twoPane get() = split != PaneSplit.NONE
    val sideBySide get() = split == PaneSplit.SIDE_BY_SIDE
    val stacked get() = split == PaneSplit.STACKED
}

internal const val RAIL_WIDTH_DP = 80f
internal const val TABLETOP_HEADER_DP = 60f
/** The dock's bar plus the margin above and below it. */
internal const val DOCK_HEIGHT_DP = 92f
internal const val LARGE_TEXT_SCALE = 1.3f
private const val RAIL_MIN_WIDTH_DP = 600f
private const val CENTER_SPLIT_MIN_WIDTH_DP = 840f
private const val CENTER_SPLIT_MIN_HEIGHT_DP = 600f
private const val MIN_PANE_WIDTH_DP = 300f
private const val MIN_PANE_HEIGHT_DP = 220f

/**
 * Chooses the layout for a window. Insets are the system bars and display cutout;
 * [insetStart] and [insetEnd] follow the layout direction.
 */
internal fun foldSpec(
    widthDp: Float, heightDp: Float, fontScale: Float, hinge: Hinge?,
    insetStart: Float = 0f, insetTop: Float = 0f, insetEnd: Float = 0f, insetBottom: Float = 0f,
    rtl: Boolean = false,
): FoldSpec {
    val single = FoldSpec(if (widthDp >= RAIL_MIN_WIDTH_DP) NavigationStyle.RAIL else NavigationStyle.DOCK)
    // Two narrow panes of large text read worse than one wide one.
    if (fontScale > LARGE_TEXT_SCALE) return single
    if (hinge != null && !hinge.vertical && hinge.separating) {
        val upper = hinge.top - insetTop - TABLETOP_HEADER_DP
        val lower = heightDp - hinge.bottom - insetBottom - DOCK_HEIGHT_DP
        return if (upper >= MIN_PANE_HEIGHT_DP && lower >= MIN_PANE_HEIGHT_DP) {
            FoldSpec(NavigationStyle.DOCK, PaneSplit.STACKED, TABLETOP_HEADER_DP, upper, hinge.bottom - hinge.top)
        } else single
    }
    if (hinge != null && hinge.vertical) {
        val beforeHinge = if (rtl) widthDp - hinge.right else hinge.left
        val afterHinge = if (rtl) hinge.left else widthDp - hinge.right
        val primary = beforeHinge - insetStart - RAIL_WIDTH_DP
        val secondary = afterHinge - insetEnd
        return if (primary >= MIN_PANE_WIDTH_DP && secondary >= MIN_PANE_WIDTH_DP) {
            FoldSpec(NavigationStyle.RAIL, PaneSplit.SIDE_BY_SIDE, RAIL_WIDTH_DP, primary, hinge.right - hinge.left)
        } else single
    }
    // Unfolded flat in landscape the crease runs across both panes; split at the centre instead.
    // The cover display on its side is just as wide but too short for the rail and two useful panes.
    if (widthDp >= CENTER_SPLIT_MIN_WIDTH_DP && heightDp >= CENTER_SPLIT_MIN_HEIGHT_DP) {
        val primary = widthDp / 2 - insetStart - RAIL_WIDTH_DP
        val secondary = widthDp / 2 - insetEnd
        if (primary >= MIN_PANE_WIDTH_DP && secondary >= MIN_PANE_WIDTH_DP) {
            return FoldSpec(NavigationStyle.RAIL, PaneSplit.SIDE_BY_SIDE, RAIL_WIDTH_DP, primary, 0f)
        }
    }
    return single
}

internal val LocalFoldSpec = compositionLocalOf { FoldSpec() }

/** True while app details cover the secondary pane, so a page leaves its own secondary content out. */
internal val LocalSecondaryCovered = compositionLocalOf { false }

/** The insets the app's panes stay inside. The keyboard is left out so it never moves the fold split. */
internal val paneWindowInsets: WindowInsets
    @Composable get() = WindowInsets.systemBars.union(WindowInsets.displayCutout)

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
internal fun rememberFoldSpec(): FoldSpec {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val density = LocalDensity.current
    val direction = LocalLayoutDirection.current
    val window = LocalWindowInfo.current.containerSize
    val fold by produceState<FoldingFeature?>(null, activity) {
        if (activity != null) WindowInfoTracker.getOrCreate(activity).windowLayoutInfo(activity).collect { info ->
            value = info.displayFeatures.filterIsInstance<FoldingFeature>().firstOrNull()
        }
    }
    val insets = paneWindowInsets
    fun dp(px: Int) = px / density.density
    val hinge = fold?.let { feature ->
        Hinge(dp(feature.bounds.left), dp(feature.bounds.top), dp(feature.bounds.right), dp(feature.bounds.bottom),
            vertical = feature.orientation == FoldingFeature.Orientation.VERTICAL, separating = feature.isSeparating)
    }
    val rtl = direction == LayoutDirection.Rtl
    val left = dp(insets.getLeft(density, direction))
    val right = dp(insets.getRight(density, direction))
    return foldSpec(
        dp(window.width), dp(window.height), density.fontScale, hinge,
        insetStart = if (rtl) right else left, insetTop = dp(insets.getTop(density)),
        insetEnd = if (rtl) left else right, insetBottom = dp(insets.getBottom(density)), rtl = rtl,
    )
}

internal enum class Pane { SINGLE, PRIMARY, SECONDARY }

/** Screen-edge margins stay at 20 dp; the two panes keep 12 dp each side of the fold. */
@Composable
internal fun panePadding(pane: Pane, top: Dp = 10.dp, bottom: Dp = 24.dp): PaddingValues {
    val sideBySide = LocalFoldSpec.current.sideBySide
    return when {
        sideBySide && pane == Pane.PRIMARY -> PaddingValues(start = 16.dp, end = 12.dp, top = top, bottom = bottom)
        sideBySide && pane == Pane.SECONDARY -> PaddingValues(start = 12.dp, end = 20.dp, top = top, bottom = bottom)
        else -> PaddingValues(start = 20.dp, end = 20.dp, top = top, bottom = bottom)
    }
}

/** Places a page's two panes either side of the fold. Call only when [FoldSpec.twoPane] is true. */
@Composable
internal fun Panes(modifier: Modifier = Modifier, primary: @Composable () -> Unit, secondary: @Composable () -> Unit) {
    val spec = LocalFoldSpec.current
    val covered = LocalSecondaryCovered.current
    if (spec.stacked) Column(modifier.fillMaxSize()) {
        Box(Modifier.fillMaxWidth().height(spec.primaryDp.dp)) { primary() }
        Spacer(Modifier.height(spec.gapDp.dp))
        Box(Modifier.fillMaxWidth().weight(1f)) { if (!covered) secondary() }
    } else Row(modifier.fillMaxSize()) {
        Box(Modifier.width(spec.primaryDp.dp).fillMaxHeight()) { primary() }
        Spacer(Modifier.width(spec.gapDp.dp))
        Box(Modifier.weight(1f).fillMaxHeight()) { if (!covered) secondary() }
    }
}

/** Covers the secondary pane from the app root, which sits outside the rail or header that [Panes] sits inside. */
@Composable
internal fun SecondaryPaneOverlay(content: @Composable BoxScope.() -> Unit) {
    val spec = LocalFoldSpec.current
    val before = (spec.leadingDp + spec.primaryDp + spec.gapDp).dp
    if (spec.stacked) Column(Modifier.fillMaxSize()) {
        Spacer(Modifier.height(before))
        Box(Modifier.fillMaxWidth().weight(1f), content = content)
    } else if (spec.sideBySide) Row(Modifier.fillMaxSize()) {
        Spacer(Modifier.width(before))
        Box(Modifier.weight(1f).fillMaxHeight(), content = content)
    }
}

/** An opaque detail surface filling the secondary pane; taps do not reach the page beneath it. */
@Composable
internal fun DetailPaneSurface(tag: String, content: @Composable () -> Unit) {
    Surface(Modifier.fillMaxSize().testTag(tag), color = Ink, contentColor = Foreground, content = content)
}

/** Shown in the secondary pane until something is chosen from the list beside it. */
@Composable
internal fun PanePlaceholder(icon: ImageVector, title: String, message: String, content: @Composable () -> Unit = {}) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(panePadding(Pane.SECONDARY, top = 24.dp)),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.fillMaxWidth().padding(vertical = 24.dp), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(icon, null, Modifier.size(36.dp), tint = Comment)
            Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
            Text(message, style = MaterialTheme.typography.bodyMedium, color = Muted,
                textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 24.dp))
        }
        content()
    }
}
