package dev.bgcheck.app.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pixel 11 Pro Fold at its default 390 dpi: cover 1080 × 2342 px, inner 2076 × 2152 px, fold at x = 1038 px. */
class FoldLayoutTest {
    private val scale = 390f / 160f
    private fun dp(px: Int) = px / scale
    private val coverWidth = dp(1080)
    private val coverHeight = dp(2342)
    private val innerWidth = dp(2076)
    private val innerHeight = dp(2152)
    private fun flatFold() = Hinge(dp(1038), 0f, dp(1038), innerHeight, vertical = true, separating = false)

    @Test fun foldedCoverUsesOnePaneWithTheDock() {
        val spec = foldSpec(coverWidth, coverHeight, fontScale = 1f, hinge = null, insetTop = 52f, insetBottom = 24f)
        assertEquals(FoldSpec(NavigationStyle.DOCK), spec)
        assertFalse(spec.twoPane)
    }

    @Test fun unfoldedPanesMeetExactlyAtTheFold() {
        val spec = foldSpec(innerWidth, innerHeight, fontScale = 1f, hinge = flatFold(), insetTop = 52f, insetBottom = 24f)
        assertEquals(NavigationStyle.RAIL, spec.navigation)
        assertEquals(PaneSplit.SIDE_BY_SIDE, spec.split)
        assertEquals(0f, spec.gapDp, 0f)
        // The rail and the primary pane end where the fold begins; the secondary pane gets the other half.
        assertEquals(dp(1038), spec.leadingDp + spec.primaryDp, 0.01f)
        assertEquals(dp(1038) - RAIL_WIDTH_DP, spec.primaryDp, 0.01f)
    }

    @Test fun halfOpenBookKeepsContentOutOfTheHinge() {
        val hinge = Hinge(dp(1030), 0f, dp(1046), innerHeight, vertical = true, separating = true)
        val spec = foldSpec(innerWidth, innerHeight, 1f, hinge)
        assertEquals(PaneSplit.SIDE_BY_SIDE, spec.split)
        assertEquals(dp(1030), spec.leadingDp + spec.primaryDp, 0.01f)
        assertEquals(dp(16), spec.gapDp, 0.01f)
    }

    @Test fun rightToLeftMirrorsThePanesAroundTheFold() {
        val offCentre = Hinge(dp(900), 0f, dp(900), innerHeight, vertical = true, separating = false)
        val spec = foldSpec(innerWidth, innerHeight, 1f, offCentre, rtl = true)
        assertEquals(dp(2076 - 900) - RAIL_WIDTH_DP, spec.primaryDp, 0.01f)
    }

    @Test fun unfoldedLandscapeSplitsAtTheCentreAcrossAFlatFold() {
        val fold = Hinge(0f, dp(1038), innerHeight, dp(1038), vertical = false, separating = false)
        val spec = foldSpec(innerHeight, innerWidth, 1f, fold)
        assertEquals(PaneSplit.SIDE_BY_SIDE, spec.split)
        assertEquals(innerHeight / 2 - RAIL_WIDTH_DP, spec.primaryDp, 0.01f)
    }

    @Test fun tabletopStacksThePanesAboveAndBelowTheHinge() {
        val hinge = Hinge(0f, dp(1038), innerHeight, dp(1038), vertical = false, separating = true)
        val spec = foldSpec(innerHeight, innerWidth, 1f, hinge, insetTop = 52f, insetBottom = 24f)
        assertEquals(NavigationStyle.DOCK, spec.navigation)
        assertEquals(PaneSplit.STACKED, spec.split)
        // Status bar, header and the upper pane end at the hinge.
        assertEquals(dp(1038), 52f + spec.leadingDp + spec.primaryDp, 0.01f)
    }

    @Test fun largeTextKeepsOneReadablePaneOnBothDisplays() {
        assertEquals(FoldSpec(NavigationStyle.RAIL), foldSpec(innerWidth, innerHeight, 1.5f, flatFold()))
        assertEquals(FoldSpec(NavigationStyle.DOCK), foldSpec(coverWidth, coverHeight, 2f, null))
        assertTrue(foldSpec(innerWidth, innerHeight, 1.3f, flatFold()).twoPane)
    }

    @Test fun aFoldTooCloseToAnEdgeDoesNotSqueezeAPane() {
        val nearEdge = Hinge(300f, 0f, 300f, innerHeight, vertical = true, separating = false)
        assertFalse(foldSpec(innerWidth, innerHeight, 1f, nearEdge).twoPane)
    }

    @Test fun rotatedCoverAndSplitScreenWindowsStayOnOnePane() {
        assertEquals(FoldSpec(NavigationStyle.RAIL), foldSpec(coverHeight, coverWidth, 1f, null))
        assertEquals(FoldSpec(NavigationStyle.DOCK), foldSpec(innerWidth / 2, innerHeight, 1f, null))
    }
}
